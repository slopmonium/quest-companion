package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.Widget;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.core.domain.RecipeCard;
import net.slopmonium.questcompanion.core.domain.SlotView;
import net.slopmonium.questcompanion.core.domain.StackRef;

import java.util.ArrayList;
import java.util.List;

/** Converts an EMI recipe into a {@link RecipeCard}: image handle plus clickable slot regions. */
final class RecipeCardMapper {

    static final int PADDING = 4;
    private static final int MAX_OPTIONS_PER_SLOT = 48;
    private static final int MAX_WORKSTATIONS = 8;

    private final EmiStackCatalog stacks;
    private final HandleRegistry<EmiRecipe> recipes;
    private final HandleRegistry<EmiRecipeCategory> categories;

    RecipeCardMapper(EmiStackCatalog stacks, HandleRegistry<EmiRecipe> recipes, HandleRegistry<EmiRecipeCategory> categories) {
        this.stacks = stacks;
        this.recipes = recipes;
        this.categories = categories;
    }

    RecipeCard toCard(EmiRecipe recipe) {
        CapturedLayout layout = CapturedLayout.of(recipe);
        EmiRecipeCategory category = recipe.getCategory();
        return new RecipeCard(
                recipes.handleOf(recipe),
                recipe.getId() == null ? null : recipe.getId().toString(),
                category.getName().getString(),
                categories.handleOf(category),
                layout.width() + PADDING * 2,
                layout.height() + PADDING * 2,
                slots(layout),
                workstations(category));
    }

    private List<SlotView> slots(CapturedLayout layout) {
        List<SlotView> slots = new ArrayList<>();
        for (Widget widget : layout.widgets()) {
            if (widget instanceof SlotWidget slot) {
                EmiIngredient ingredient = slot.getStack();
                List<StackRef> options = options(ingredient);
                if (!options.isEmpty()) {
                    Bounds b = slot.getBounds();
                    String role = slot.getRecipe() != null ? "output" : "input";
                    slots.add(new SlotView(b.x() + PADDING, b.y() + PADDING, b.width(), b.height(), role, options));
                }
            }
        }
        return slots;
    }

    private List<StackRef> options(EmiIngredient ingredient) {
        List<StackRef> options = new ArrayList<>();
        for (EmiStack stack : ingredient.getEmiStacks()) {
            if (stack.isEmpty()) continue;
            options.add(stacks.of(stack, ingredient));
            if (options.size() >= MAX_OPTIONS_PER_SLOT) break;
        }
        return options;
    }

    private List<StackRef> workstations(EmiRecipeCategory category) {
        List<StackRef> result = new ArrayList<>();
        for (EmiIngredient workstation : EmiApi.getRecipeManager().getWorkstations(category)) {
            List<EmiStack> emiStacks = workstation.getEmiStacks();
            if (!emiStacks.isEmpty() && !emiStacks.get(0).isEmpty()) {
                result.add(stacks.of(emiStacks.get(0)));
            }
            if (result.size() >= MAX_WORKSTATIONS) break;
        }
        return result;
    }
}
