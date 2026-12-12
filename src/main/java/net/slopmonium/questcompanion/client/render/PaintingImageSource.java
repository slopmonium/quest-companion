package net.slopmonium.questcompanion.client.render;

import net.slopmonium.questcompanion.core.port.ImageSource;

import java.util.List;
import java.util.Optional;

/** {@link ImageSource} that asks each provider for a painting, renders it off-screen, and caches the PNG. */
public final class PaintingImageSource implements ImageSource {

    private final List<PaintingProvider> providers;
    private final OffscreenPainter painter;
    private final PngCache cache;

    public PaintingImageSource(List<PaintingProvider> providers, OffscreenPainter painter, PngCache cache) {
        this.providers = List.copyOf(providers);
        this.painter = painter;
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
                byte[] png = painter.render(painting.get(), scale);
                cache.put(handle, scale, png);
                return Optional.of(png);
            }
        }
        return Optional.empty();
    }
}
