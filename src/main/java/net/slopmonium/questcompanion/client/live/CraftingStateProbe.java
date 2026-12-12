package net.slopmonium.questcompanion.client.live;

/** Cheap fingerprints of whatever decides if recipes can be filled right now. Called on the game thread. */
public interface CraftingStateProbe {

    /** Which container screen is open and its slot-sync state. Cheap: called every tick. */
    long screenFingerprint();

    /** What the open screen can draw ingredients from (may scan a storage network). Called less often. */
    long inventoryFingerprint();

    /** Title of the open container screen, or null. */
    String target();
}
