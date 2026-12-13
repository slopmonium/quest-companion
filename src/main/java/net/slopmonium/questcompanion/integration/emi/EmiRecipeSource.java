package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.core.domain.CategoryCount;
import net.slopmonium.questcompanion.core.domain.RecipeCard;
import net.slopmonium.questcompanion.core.domain.RecipeMode;
import net.slopmonium.questcompanion.core.domain.RecipePage;
import net.slopmonium.questcompanion.core.domain.StackInfo;
import net.slopmonium.questcompanion.core.domain.StackRef;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import net.minecraft.ChatFormatting;
import net.slopmonium.questcompanion.core.util.LogThrottle;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** {@link RecipeSource} backed by EMI's recipe manager: the same recipes, in the same order, as EMI's screen. */
public final class EmiRecipeSource implements RecipeSource {

    private final EmiStackCatalog stacks;
    private final RecipeCardMapper cards;
    private final Logger log;
    private final LogThrottle throttle = new LogThrottle(5, 60_000);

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
    public Optional<RecipePage> recipes(String handle, RecipeMode mode, String category, int page, int pageSize) {
        return stacks.resolve(handle).map(stack -> {
            List<EmiRecipe> all = sortedLikeEmi(lookup(stack, mode));
            List<CategoryCount> counts = countByCategory(all);
            List<EmiRecipe> shown = category == null ? all
                    : all.stream().filter(r -> r.getCategory().getId().toString().equals(category)).toList();
            String activeCategory = shown.isEmpty() ? null : category;
            if (shown.isEmpty()) shown = all;
            int pageCount = Math.max(1, (shown.size() + pageSize - 1) / pageSize);
            int current = Math.min(page, pageCount - 1);
            List<EmiRecipe> slice = shown.subList(Math.min(shown.size(), current * pageSize), Math.min(shown.size(), (current + 1) * pageSize));
            return new RecipePage(stacks.of(stack), mode, activeCategory, current, pageCount, shown.size(), counts, toCards(slice));
        });
    }

    private List<CategoryCount> countByCategory(List<EmiRecipe> sorted) {
        Map<EmiRecipeCategory, Integer> counts = new LinkedHashMap<>();
        for (EmiRecipe recipe : sorted) counts.merge(recipe.getCategory(), 1, Integer::sum);
        List<CategoryCount> result = new ArrayList<>();
        counts.forEach((category, n) -> result.add(cards.count(category, n)));
        return result;
    }

    @Override
    public List<StackRef> search(String query, int limit) {
        String needle = query.toLowerCase(Locale.ROOT);
        List<StackRef> results = new ArrayList<>();
        for (EmiStack stack : EmiApi.getIndexStacks()) {
            if (plainName(stack).contains(needle)) {
                results.add(stacks.of(stack));
                if (results.size() >= limit) break;
            }
        }
        return results;
    }

    /** Display name without § formatting codes, lower-cased for matching. */
    private static String plainName(EmiStack stack) {
        String name = ChatFormatting.stripFormatting(stack.getName().getString());
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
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
                if (throttle.check(recipe.getCategory().getId() + "|" + e.getClass().getName()).log()) {
                    log.warn("Skipping recipe {} that failed to lay out", recipe.getId(), e);
                }
            }
        }
        return result;
    }
}
