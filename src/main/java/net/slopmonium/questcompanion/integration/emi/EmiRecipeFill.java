package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.domain.FillResult;
import net.slopmonium.questcompanion.core.domain.FillState;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.slf4j.Logger;

/**
 * Fills recipes into the open container screen exactly like EMI's "+" button, by calling the same
 * code that button calls. Item movement therefore goes through EMI's normal handlers and packets.
 *
 * <p>{@link EmiRecipeFiller} is not part of EMI's official API: this is the only class that touches it,
 * and if a future EMI version changes it, filling turns off (UNSUPPORTED) instead of crashing.
 */
final class EmiRecipeFill implements RecipeFiller {

    private final HandleRegistry<EmiRecipe> recipes;
    private final Logger log;
    private boolean broken;

    EmiRecipeFill(HandleRegistry<EmiRecipe> recipes, Logger log) {
        this.recipes = recipes;
        this.log = log;
    }

    @Override
    public FillCheck check(String recipeHandle) {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        FillState state = recipes.resolve(recipeHandle).map(recipe -> stateOf(recipe, screen)).orElse(FillState.UNKNOWN);
        return new FillCheck(recipeHandle, state, titleOf(screen));
    }

    @Override
    public FillResult fill(String recipeHandle, boolean asMany) {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        EmiRecipe recipe = recipes.resolve(recipeHandle).orElse(null);
        if (recipe == null) {
            return new FillResult(recipeHandle, false, FillState.UNKNOWN, titleOf(screen));
        }
        FillState state = stateOf(recipe, screen);
        boolean filled = state == FillState.READY && guarded(() ->
                EmiRecipeFiller.performFill(recipe, screen, EmiCraftContext.Type.FILL_BUTTON, EmiCraftContext.Destination.NONE,
                        asMany ? Integer.MAX_VALUE : 1), false);
        return new FillResult(recipeHandle, filled, filled ? FillState.READY : stateOf(recipe, screen), titleOf(screen));
    }

    private FillState stateOf(EmiRecipe recipe, AbstractContainerScreen<?> screen) {
        if (screen == null) {
            return FillState.NO_SCREEN;
        }
        return guarded(() -> stateFor(recipe, screen), FillState.UNSUPPORTED);
    }

    private static <T extends AbstractContainerMenu> FillState stateFor(EmiRecipe recipe, AbstractContainerScreen<T> screen) {
        EmiRecipeHandler<T> handler = EmiRecipeFiller.getFirstValidHandler(recipe, screen);
        if (handler == null || !handler.supportsRecipe(recipe)) {
            return FillState.UNSUPPORTED;
        }
        EmiCraftContext<T> context = new EmiCraftContext<>(screen, handler.getInventory(screen), EmiCraftContext.Type.FILL_BUTTON);
        return handler.canCraft(recipe, context) ? FillState.READY : FillState.MISSING_ITEMS;
    }

    private <T> T guarded(java.util.function.Supplier<T> call, T fallback) {
        if (broken) {
            return fallback;
        }
        try {
            return call.get();
        } catch (LinkageError e) {
            broken = true;
            log.error("This EMI version changed its recipe-fill internals; pushing recipes is disabled", e);
            return fallback;
        } catch (RuntimeException e) {
            log.warn("EMI recipe fill failed", e);
            return fallback;
        }
    }

    private static String titleOf(AbstractContainerScreen<?> screen) {
        return screen == null ? null : screen.getTitle().getString();
    }
}
