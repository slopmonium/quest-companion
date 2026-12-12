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
import net.slopmonium.questcompanion.client.text.RichTexts;
import net.slopmonium.questcompanion.core.domain.CategoryCount;
import net.slopmonium.questcompanion.core.domain.IngredientView;
import net.slopmonium.questcompanion.core.domain.RecipeCard;
import net.slopmonium.questcompanion.core.domain.SlotView;
import net.slopmonium.questcompanion.core.domain.StackRef;

import java.util.ArrayList;
import java.util.List;

/** Converts an EMI recipe into a {@link RecipeCard}: image handle, clickable slots, and ingredient lists. */
final class RecipeCardMapper {

    static final int PADDING = 4;
    private static final int MAX_OPTIONS_PER_SLOT = 48;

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
        List<EmiIngredient> inputs = RecipeInputs.of(recipe);
        return new RecipeCard(
                recipes.handleOf(recipe),
                recipe.getId() == null ? null : recipe.getId().toString(),
                RichTexts.of(category.getName()),
                categories.handleOf(category),
                layout.width() + PADDING * 2,
                layout.height() + PADDING * 2,
                slots(layout, inputs),
                workstations(category),
                inputs.stream().map(i -> new IngredientView(options(i))).toList(),
                recipe.getOutputs().stream().filter(o -> !o.isEmpty()).map(stacks::of).toList());
    }

    CategoryCount count(EmiRecipeCategory category, int count) {
        return new CategoryCount(category.getId().toString(), RichTexts.of(category.getName()), categories.handleOf(category), count);
    }

    private List<SlotView> slots(CapturedLayout layout, List<EmiIngredient> inputs) {
        List<SlotView> slots = new ArrayList<>();
        boolean[] claimed = new boolean[inputs.size()];
        for (Widget widget : layout.widgets()) {
            if (widget instanceof SlotWidget slot) {
                EmiIngredient ingredient = slot.getStack();
                List<StackRef> options = options(ingredient);
                if (!options.isEmpty()) {
                    Bounds b = slot.getBounds();
                    boolean output = slot.getRecipe() != null;
                    int inputIndex = output ? -1 : matchInput(ingredient, inputs, claimed);
                    slots.add(new SlotView(b.x() + PADDING, b.y() + PADDING, b.width(), b.height(),
                            output ? "output" : "input", options, inputIndex));
                }
            }
        }
        return slots;
    }

    /** Pairs a slot with the recipe input it shows; repeated inputs (9 nuggets) are handed out in order. */
    private static int matchInput(EmiIngredient slot, List<EmiIngredient> inputs, boolean[] claimed) {
        int fallback = -1;
        for (int i = 0; i < inputs.size(); i++) {
            if (EmiIngredient.areEqual(slot, inputs.get(i))) {
                if (!claimed[i]) {
                    claimed[i] = true;
                    return i;
                }
                if (fallback < 0) fallback = i;
            }
        }
        return fallback;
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

    /** Every machine that runs this category (GregTech lists one per voltage tier). */
    private List<StackRef> workstations(EmiRecipeCategory category) {
        List<StackRef> result = new ArrayList<>();
        for (EmiIngredient workstation : EmiApi.getRecipeManager().getWorkstations(category)) {
            List<EmiStack> emiStacks = workstation.getEmiStacks();
            if (!emiStacks.isEmpty() && !emiStacks.get(0).isEmpty()) {
                result.add(stacks.of(emiStacks.get(0)));
            }
        }
        return result;
    }
}
