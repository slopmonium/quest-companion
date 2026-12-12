package net.slopmonium.questcompanion.client.render;

import net.slopmonium.questcompanion.core.port.ImageSource;

import java.util.List;
import java.util.Optional;

/** {@link ImageSource} that asks each provider for a painting, renders it, and caches the PNG. */
public final class PaintingImageSource implements ImageSource {

    private final List<PaintingProvider> providers;
    private final OffscreenPainter painter;
    private final WindowSpacePainter windowPainter;
    private final PngCache cache;

    public PaintingImageSource(List<PaintingProvider> providers, OffscreenPainter painter, WindowSpacePainter windowPainter, PngCache cache) {
        this.providers = List.copyOf(providers);
        this.painter = painter;
        this.windowPainter = windowPainter;
        this.cache = cache;
    }

    @Override
    public Optional<byte[]> png(String handle, int scale) {
        byte[] cached = cache.get(handle, scale);
        if (cached != null) {
            return Optional.of(cached);
        }
        for (PaintingProvider provider : providers) {
            Optional<Painting> painting = provider.painting(handle);
            if (painting.isPresent()) {
                Painting p = painting.get();
                // Window-space pictures come out at the game's GUI scale; the page scales them.
                byte[] png = (p.needsWindowSpace() ? windowPainter.render(p) : Optional.<byte[]>empty())
                        .orElseGet(() -> painter.render(p, scale));
                cache.put(handle, scale, png);
                return Optional.of(png);
            }
        }
        return Optional.empty();
    }
}
