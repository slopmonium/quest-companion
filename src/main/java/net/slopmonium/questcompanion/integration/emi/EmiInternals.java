package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.slopmonium.questcompanion.core.util.LogThrottle;
import org.slf4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The only class that touches {@link EmiRecipeFiller}, which is public but not part of EMI's official API.
 * Every call is guarded: if a future EMI changes it, these features turn off (logged once) instead of crashing.
 *
 * <p>This is also what makes Fill work with other mods' terminals: EMI looks up the handler each mod registered
 * for the open menu (AE2 crafting/pattern terminals, AE2 Wireless Terminals, Tom's crafting terminal) and,
 * through its JEI bridge, JEI transfer handlers.
 */
final class EmiInternals {

    private final Logger log;
    private final LogThrottle throttle = new LogThrottle(3, 60_000);
    private volatile boolean broken;

    EmiInternals(Logger log) {
        this.log = log;
    }

    /** The handler EMI's own "+" button would use for this recipe on this screen. */
    <T extends AbstractContainerMenu> Optional<EmiRecipeHandler<T>> handlerFor(EmiRecipe recipe, AbstractContainerScreen<T> screen) {
        return guarded(() -> Optional.ofNullable(EmiRecipeFiller.getFirstValidHandler(recipe, screen))
                .filter(h -> h.supportsRecipe(recipe)), Optional.empty());
    }

    <T extends AbstractContainerMenu> boolean canCraft(EmiRecipeHandler<T> handler, EmiRecipe recipe, AbstractContainerScreen<T> screen) {
        return guarded(() -> handler.canCraft(recipe,
                new EmiCraftContext<>(screen, handler.getInventory(screen), EmiCraftContext.Type.FILL_BUTTON)), false);
    }

    /** Exactly what EMI's "+" button does. */
    <T extends AbstractContainerMenu> boolean fill(EmiRecipe recipe, AbstractContainerScreen<T> screen, int amount) {
        return guarded(() -> EmiRecipeFiller.performFill(recipe, screen, EmiCraftContext.Type.FILL_BUTTON,
                EmiCraftContext.Destination.NONE, amount), false);
    }

    /**
     * What the open screen's primary handler can draw ingredients from: player inventory and, for storage
     * terminals, the stored/network contents (Tom's storage, AE2 when "expose network inventory" is on).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    Optional<EmiPlayerInventory> inventoryOf(AbstractContainerScreen<?> screen) {
        return guarded(() -> {
            List<EmiRecipeHandler<?>> handlers = (List) EmiRecipeFiller.getAllHandlers(screen);
            if (handlers.isEmpty()) return Optional.empty();
            return Optional.ofNullable(((EmiRecipeHandler) handlers.get(0)).getInventory(screen));
        }, Optional.empty());
    }

    private <T> T guarded(Supplier<T> call, T fallback) {
        if (broken) return fallback;
        try {
            return call.get();
        } catch (LinkageError e) {
            broken = true;
            log.error("This EMI version changed its recipe-fill internals; Fill and live crafting updates are disabled", e);
            return fallback;
        } catch (RuntimeException e) {
            // Fill checks run on every inventory change; a handler that always throws must not flood the log.
            LogThrottle.Decision d = throttle.check(e.getClass().getName() + "|" + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : ""));
            if (d.log()) {
                log.warn("EMI recipe handler failed{}", d.suppressed() > 0 ? " (" + d.suppressed() + " similar not logged)" : "", e);
            }
            return fallback;
        }
    }
}
