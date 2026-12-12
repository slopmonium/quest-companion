package net.slopmonium.questcompanion.core.port;

import java.util.Optional;

/** Turns an opaque image handle (stack, quest icon, recipe ...) into PNG bytes. */
public interface ImageSource {

    /**
     * @param handle an icon or recipe handle handed out by another port
     * @param scale  pixels per GUI pixel (clamped by the implementation)
     */
    Optional<byte[]> png(String handle, int scale);
}
