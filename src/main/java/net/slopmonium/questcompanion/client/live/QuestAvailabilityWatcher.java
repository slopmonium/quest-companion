package net.slopmonium.questcompanion.client.live;

import net.minecraftforge.event.TickEvent;
import net.slopmonium.questcompanion.core.live.LiveEvent;
import net.slopmonium.questcompanion.core.live.LiveEventSink;
import net.slopmonium.questcompanion.core.port.QuestBookSource;

/** Publishes a {@code world} event when quest data becomes available (joined + synced) or goes away. */
public final class QuestAvailabilityWatcher {

    private static final int CHECK_EVERY_TICKS = 10;

    private final QuestBookSource quests;
    private final LiveEventSink sink;
    private boolean lastAvailable;
    private int ticks;

    /** @param quests the unproxied source: this runs on the game thread already */
    public QuestAvailabilityWatcher(QuestBookSource quests, LiveEventSink sink) {
        this.quests = quests;
        this.sink = sink;
    }

    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks < CHECK_EVERY_TICKS) return;
        ticks = 0;
        boolean available = quests.isAvailable();
        if (available != lastAvailable) {
            lastAvailable = available;
            sink.publish(LiveEvent.world());
        }
    }
}
