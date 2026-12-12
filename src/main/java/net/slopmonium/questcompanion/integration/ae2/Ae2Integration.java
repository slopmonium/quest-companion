package net.slopmonium.questcompanion.integration.ae2;

import net.slopmonium.questcompanion.client.stack.AutocraftLookup;

/**
 * Optional AE2 support. Only touch this class when AE2 is loaded: it is the boundary that keeps AE2 classes
 * from being loaded otherwise.
 */
public final class Ae2Integration {

    public static final String MOD_ID = "ae2";

    private Ae2Integration() {
    }

    public static AutocraftLookup autocraftLookup() {
        return new Ae2AutocraftLookup();
    }
}
