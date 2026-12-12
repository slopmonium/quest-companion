package net.slopmonium.questcompanion.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Draws a {@link Painting} into an off-screen framebuffer and returns it as PNG bytes.
 * Must run on the render thread, between frames. Restores all GL state it touches.
 */
public final class OffscreenPainter {

    private static final int MAX_PIXELS_PER_SIDE = 2048;

    public byte[] render(Painting painting, int requestedScale) {
        RenderSystem.assertOnRenderThread();
        int w = Math.max(1, painting.width());
        int h = Math.max(1, painting.height());
        int scale = Math.max(1, Math.min(requestedScale, MAX_PIXELS_PER_SIDE / Math.max(w, h)));
        int pw = w * scale;
        int ph = h * scale;

        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        TextureTarget target = new TextureTarget(pw, ph, true, Minecraft.ON_OSX);
        Matrix4f previousProjection = RenderSystem.getProjectionMatrix();
        VertexSorting previousSorting = RenderSystem.getVertexSorting();
        PoseStack modelView = RenderSystem.getModelViewStack();
        boolean pushed = false;
        try {
            int bg = painting.background();
            target.setClearColor(((bg >> 16) & 0xFF) / 255f, ((bg >> 8) & 0xFF) / 255f, (bg & 0xFF) / 255f, ((bg >>> 24) & 0xFF) / 255f);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);

            // Same GUI projection vanilla uses, but sized to our painting instead of the window.
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0f, w, h, 0f, 1000f, 21000f), VertexSorting.ORTHOGRAPHIC_Z);
            modelView.pushPose();
            pushed = true;
            modelView.setIdentity();
            modelView.translate(0f, 0f, -11000f);
            RenderSystem.applyModelViewMatrix();
            Lighting.setupFor3DItems();

            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            painting.paint(graphics);
            graphics.flush();

            return readPixels(target, pw, ph);
        } finally {
            if (pushed) {
                modelView.popPose();
                RenderSystem.applyModelViewMatrix();
            }
            RenderSystem.setProjectionMatrix(previousProjection, previousSorting);
            target.destroyBuffers();
            main.bindWrite(true);
        }
    }

    private static byte[] readPixels(TextureTarget target, int width, int height) {
        try (NativeImage image = new NativeImage(width, height, false)) {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            image.flipY();
            return image.asByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
