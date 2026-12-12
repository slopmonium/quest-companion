package net.slopmonium.questcompanion.core.domain;

/** Whether a recipe can be filled into the container screen currently open in the game. */
public enum FillState {
    /** Ingredients are available and the open screen accepts this recipe. */
    READY,
    /** The open screen accepts this recipe, but you lack the ingredients. */
    MISSING_ITEMS,
    /** The open screen cannot take this recipe (wrong kind of crafting station). */
    UNSUPPORTED,
    /** No container/crafting screen is open in the game. */
    NO_SCREEN,
    /** The recipe handle is unknown (e.g. you rejoined the world). */
    UNKNOWN
}
