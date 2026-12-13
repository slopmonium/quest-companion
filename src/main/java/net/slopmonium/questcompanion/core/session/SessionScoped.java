package net.slopmonium.questcompanion.core.session;

/** Holds state that is only valid while connected to one world/server; cleared on logout. */
@FunctionalInterface
public interface SessionScoped {

    void reset();
}
