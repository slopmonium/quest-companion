package net.slopmonium.questcompanion.core.live;

/** Where game-side watchers publish {@link LiveEvent}s. Implementations must not block the caller. */
public interface LiveEventSink {

    void publish(LiveEvent event);

    /** Lets watchers skip work when no page is listening. */
    boolean hasListeners();
}
