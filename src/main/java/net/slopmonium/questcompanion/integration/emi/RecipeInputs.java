package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;

import java.util.List;

/**
 * The single definition of "a recipe's inputs" (non-empty, in recipe order). Recipe cards and availability
 * both use it, so their indices always line up.
 */
final class RecipeInputs {

    private RecipeInputs() {
    }

    static List<EmiIngredient> of(EmiRecipe recipe) {
        return recipe.getInputs().stream().filter(i -> !i.isEmpty()).toList();
    }
}
