package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.domain.FillResult;
import net.slopmonium.questcompanion.core.domain.FillState;
import net.slopmonium.questcompanion.core.port.RecipeFiller;

import java.util.List;

/**
 * Fills recipes into the open container screen exactly like EMI's "+" button, so item movement goes through
 * whichever handler the terminal's mod registered with EMI (and that mod's own packets).
 */
final class EmiRecipeFill implements RecipeFiller {

    private final HandleRegistry<EmiRecipe> recipes;
    private final EmiInternals emi;
    private final IngredientAvailability availability;

    EmiRecipeFill(HandleRegistry<EmiRecipe> recipes, EmiInternals emi, IngredientAvailability availability) {
        this.recipes = recipes;
        this.emi = emi;
        this.availability = availability;
    }

    @Override
    public FillCheck check(String recipeHandle) {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        EmiRecipe recipe = recipes.resolve(recipeHandle).orElse(null);
        if (recipe == null) {
            return new FillCheck(recipeHandle, FillState.UNKNOWN, titleOf(screen), List.of());
        }
        return new FillCheck(recipeHandle, stateOf(recipe, screen), titleOf(screen), availability.of(recipe));
    }

    @Override
    public FillResult fill(String recipeHandle, boolean asMany) {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        EmiRecipe recipe = recipes.resolve(recipeHandle).orElse(null);
        if (recipe == null) {
            return new FillResult(recipeHandle, false, FillState.UNKNOWN, titleOf(screen));
        }
        boolean filled = stateOf(recipe, screen) == FillState.READY && emi.fill(recipe, screen, asMany ? Integer.MAX_VALUE : 1);
        return new FillResult(recipeHandle, filled, filled ? FillState.READY : stateOf(recipe, screen), titleOf(screen));
    }

    static String titleOf(AbstractContainerScreen<?> screen) {
        return screen == null ? null : ChatFormatting.stripFormatting(screen.getTitle().getString());
    }

    private FillState stateOf(EmiRecipe recipe, AbstractContainerScreen<?> screen) {
        return screen == null ? FillState.NO_SCREEN : stateFor(recipe, screen);
    }

    private <T extends AbstractContainerMenu> FillState stateFor(EmiRecipe recipe, AbstractContainerScreen<T> screen) {
        return emi.handlerFor(recipe, screen)
                .map(handler -> emi.canCraft(handler, recipe, screen) ? FillState.READY : FillState.MISSING_ITEMS)
                .orElse(FillState.UNSUPPORTED);
    }
}
