package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import net.minecraftforge.event.TickEvent;
import net.slopmonium.questcompanion.core.session.SessionScoped;

import java.util.List;

/**
 * EMI replaces its whole recipe manager when it reloads (/reload, F3+T, datapack changes). This drops what
 * we hold for the old one, so stale recipe objects and their pictures are not kept alive for the session.
 */
public final class EmiReloadWatcher {

    private static final int CHECK_EVERY_TICKS = 20;

    private final List<SessionScoped> staleOnReload;
    private EmiRecipeManager last;
    private int ticks;

    public EmiReloadWatcher(List<SessionScoped> staleOnReload) {
        this.staleOnReload = List.copyOf(staleOnReload);
    }

    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks < CHECK_EVERY_TICKS) return;
        ticks = 0;
        EmiRecipeManager current = EmiApi.getRecipeManager();
        if (last != null && current != last) {
            staleOnReload.forEach(SessionScoped::reset);
        }
        last = current;
    }
}
