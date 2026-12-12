package net.slopmonium.questcompanion.client.render;

import java.util.Optional;

/** Resolves the image handles one integration hands out into {@link Painting}s. */
@FunctionalInterface
public interface PaintingProvider {

    /** @return empty if this provider does not own the handle or it no longer resolves */
    Optional<Painting> painting(String handle);
}
