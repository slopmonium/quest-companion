package net.slopmonium.questcompanion.client.live;

import net.minecraftforge.event.TickEvent;
import net.slopmonium.questcompanion.core.live.LiveEvent;
import net.slopmonium.questcompanion.core.live.LiveEventSink;

/**
 * Publishes a {@code crafting} event as soon as the open screen or what it can craft with changes.
 * Screen changes are checked every tick; the (possibly large) storage contents every few ticks.
 * Does nothing while no page is connected.
 */
public final class CraftingStateWatcher {

    static final int INVENTORY_EVERY_TICKS = 4;

    private final CraftingStateProbe probe;
    private final LiveEventSink sink;
    private long lastScreen;
    private long lastInventory;
    private int ticks;

    public CraftingStateWatcher(CraftingStateProbe probe, LiveEventSink sink) {
        this.probe = probe;
        this.sink = sink;
    }

    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !sink.hasListeners()) return;
        long screen = probe.screenFingerprint();
        boolean changed = screen != lastScreen;
        lastScreen = screen;
        if (changed || ++ticks >= INVENTORY_EVERY_TICKS) {
            ticks = 0;
            long inventory = probe.inventoryFingerprint();
            changed |= inventory != lastInventory;
            lastInventory = inventory;
        }
        if (changed) {
            sink.publish(LiveEvent.crafting(probe.target()));
        }
    }
}
