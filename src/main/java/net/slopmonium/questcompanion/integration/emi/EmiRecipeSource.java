package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.core.domain.RecipeCard;
import net.slopmonium.questcompanion.core.domain.RecipeMode;
import net.slopmonium.questcompanion.core.domain.RecipePage;
import net.slopmonium.questcompanion.core.domain.StackInfo;
import net.slopmonium.questcompanion.core.domain.StackRef;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** {@link RecipeSource} backed by EMI's recipe manager: the same recipes, in the same order, as EMI's screen. */
public final class EmiRecipeSource implements RecipeSource {

    private final EmiStackCatalog stacks;
    private final RecipeCardMapper cards;
    private final Logger log;

    EmiRecipeSource(EmiStackCatalog stacks, RecipeCardMapper cards, Logger log) {
        this.stacks = stacks;
        this.cards = cards;
        this.log = log;
    }

    @Override
    public Optional<StackInfo> stack(String handle) {
        return stacks.resolve(handle).map(stack -> {
            EmiRecipeManager manager = EmiApi.getRecipeManager();
            return new StackInfo(stacks.of(stack), manager.getRecipesByOutput(stack).size(), manager.getRecipesByInput(stack).size());
        });
    }

    @Override
    public Optional<RecipePage> recipes(String handle, RecipeMode mode, int page, int pageSize) {
        return stacks.resolve(handle).map(stack -> {
            List<EmiRecipe> all = sortedLikeEmi(lookup(stack, mode));
            int pageCount = Math.max(1, (all.size() + pageSize - 1) / pageSize);
            int current = Math.min(page, pageCount - 1);
            List<EmiRecipe> slice = all.subList(Math.min(all.size(), current * pageSize), Math.min(all.size(), (current + 1) * pageSize));
            return new RecipePage(stacks.of(stack), mode, current, pageCount, all.size(), toCards(slice));
        });
    }

    @Override
    public List<StackRef> search(String query, int limit) {
        String needle = query.toLowerCase(Locale.ROOT);
        List<StackRef> results = new ArrayList<>();
        for (EmiStack stack : EmiApi.getIndexStacks()) {
            if (stack.getName().getString().toLowerCase(Locale.ROOT).contains(needle)) {
                results.add(stacks.of(stack));
                if (results.size() >= limit) break;
            }
        }
        return results;
    }

    private static List<EmiRecipe> lookup(EmiStack stack, RecipeMode mode) {
        EmiRecipeManager manager = EmiApi.getRecipeManager();
        return mode == RecipeMode.USES ? manager.getRecipesByInput(stack) : manager.getRecipesByOutput(stack);
    }

    /** Groups recipes by category in EMI's category order (stable within a category). */
    private static List<EmiRecipe> sortedLikeEmi(List<EmiRecipe> recipes) {
        Map<EmiRecipeCategory, Integer> order = new HashMap<>();
        List<EmiRecipeCategory> categories = EmiApi.getRecipeManager().getCategories();
        for (int i = 0; i < categories.size(); i++) {
            order.put(categories.get(i), i);
        }
        List<EmiRecipe> sorted = new ArrayList<>(recipes);
        sorted.sort(Comparator.comparingInt(r -> order.getOrDefault(r.getCategory(), Integer.MAX_VALUE)));
        return sorted;
    }

    private List<RecipeCard> toCards(List<EmiRecipe> recipes) {
        List<RecipeCard> result = new ArrayList<>(recipes.size());
        for (EmiRecipe recipe : recipes) {
            try {
                result.add(cards.toCard(recipe));
            } catch (RuntimeException e) {
                // A broken recipe plugin should cost one card, not the whole page.
                log.warn("Skipping recipe {} that failed to lay out", recipe.getId(), e);
            }
        }
        return result;
    }
}
