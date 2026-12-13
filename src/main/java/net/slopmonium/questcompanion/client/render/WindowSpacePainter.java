package net.slopmonium.questcompanion.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.util.Optional;

/**
 * Draws a {@link Painting} into the game's own framebuffer, with the exact GUI projection and scale the game
 * uses, then reads that corner back as a PNG. Widgets that compute scissor rectangles or 3D viewports from the
 * window (LDLib, GregTech's multiblock previews) therefore line up.
 *
 * <p>Runs between frames on the render thread. The next frame clears and redraws the whole framebuffer
 * before it reaches the screen, so nothing is ever shown.
 */
public final class WindowSpacePainter {

    /** @return empty if the painting doesn't fit in the window at the current GUI scale */
    public Optional<byte[]> render(Painting painting) {
        RenderSystem.assertOnRenderThread();
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        RenderTarget main = mc.getMainRenderTarget();
        double guiScale = window.getGuiScale();
        int pw = (int) Math.ceil(painting.width() * guiScale);
        int ph = (int) Math.ceil(painting.height() * guiScale);
        if (pw <= 0 || ph <= 0 || pw > main.width || ph > main.height) {
            return Optional.empty();
        }

        Matrix4f previousProjection = RenderSystem.getProjectionMatrix();
        VertexSorting previousSorting = RenderSystem.getVertexSorting();
        PoseStack modelView = RenderSystem.getModelViewStack();
        boolean pushed = false;
        try {
            main.bindWrite(true);
            RenderSystem.clearColor(0f, 0f, 0f, 0f);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

            // Identical to vanilla's GUI setup in GameRenderer#render.
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0f, (float) (main.width / guiScale),
                    (float) (main.height / guiScale), 0f, 1000f, 21000f), VertexSorting.ORTHOGRAPHIC_Z);
            modelView.pushPose();
            pushed = true;
            modelView.setIdentity();
            modelView.translate(0f, 0f, -11000f);
            RenderSystem.applyModelViewMatrix();
            Lighting.setupFor3DItems();

            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            if (painting.background() != 0) {
                graphics.fill(0, 0, painting.width(), painting.height(), painting.background());
            }
            painting.paint(graphics);
            graphics.flush();

            main.bindWrite(true); // widgets with their own framebuffers may have rebound
            return Optional.of(readTopLeft(main, pw, ph));
        } finally {
            if (pushed) {
                modelView.popPose();
                RenderSystem.applyModelViewMatrix();
            }
            RenderSystem.setProjectionMatrix(previousProjection, previousSorting);
            RenderSystem.disableScissor();
        }
    }

    /** Reads the top-left {@code w}x{@code h} pixels (GL rows start at the bottom). */
    private static byte[] readTopLeft(RenderTarget target, int w, int h) {
        // Freed explicitly below: direct buffers left to the GC can exhaust direct memory over a long session.
        ByteBuffer pixels = MemoryUtil.memAlloc(w * h * 4);
        try (NativeImage image = new NativeImage(w, h, false)) {
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, target.height - h, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            for (int row = 0; row < h; row++) {
                for (int x = 0; x < w; x++) {
                    int i = (row * w + x) * 4;
                    int r = pixels.get(i) & 0xFF, g = pixels.get(i + 1) & 0xFF, b = pixels.get(i + 2) & 0xFF;
                    // NativeImage stores ABGR; force opaque, the main framebuffer's alpha is meaningless.
                    image.setPixelRGBA(x, h - 1 - row, 0xFF000000 | (b << 16) | (g << 8) | r);
                }
            }
            return image.asByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }
}
