package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.port.ImageSource;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Optional;

/** Serves the pre-made sample images; 16x16 icons are upscaled pixel-perfect to the requested scale. */
final class ResourceImages implements ImageSource {

    @Override
    public Optional<byte[]> png(String handle, int scale) {
        if (!handle.matches("[a-z0-9_]+")) {
            return Optional.empty();
        }
        try (InputStream in = ResourceImages.class.getResourceAsStream("/preview/img/" + handle + ".png")) {
            if (in == null) {
                return Optional.empty();
            }
            BufferedImage image = ImageIO.read(in);
            if (image.getWidth() == 16) {
                image = upscale(image, scale);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return Optional.of(out.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage upscale(BufferedImage src, int scale) {
        BufferedImage out = new BufferedImage(src.getWidth() * scale, src.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, out.getWidth(), out.getHeight(), null);
        g.dispose();
        return out;
    }
}
