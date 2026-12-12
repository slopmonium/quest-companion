package net.slopmonium.questcompanion.core.domain;

/** Whether an input is on hand, like EMI's slot highlights when viewing from a crafting screen. */
public enum Availability {
    /** In your inventory, or in the open terminal's storage. */
    HAVE,
    /** Not stored, but the open storage network can auto-craft it (AE2). */
    CRAFTABLE,
    /** Neither. */
    MISSING
}
