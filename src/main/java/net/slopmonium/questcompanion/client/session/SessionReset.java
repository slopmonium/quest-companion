package net.slopmonium.questcompanion.client.session;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;

import java.util.List;

/** Clears per-world state (handles, image cache) when leaving a world. */
public final class SessionReset {

    private final List<SessionScoped> state;

    public SessionReset(List<SessionScoped> state) {
        this.state = List.copyOf(state);
    }

    public void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        state.forEach(SessionScoped::reset);
    }
}
