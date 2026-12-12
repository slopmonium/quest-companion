package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** One page of recipes for a stack. */
/** {@code categories} counts every category in the full (unfiltered) list; {@code category} is the active filter or null. */
public record RecipePage(StackRef stack, RecipeMode mode, String category, int page, int pageCount, int total,
                         List<CategoryCount> categories, List<RecipeCard> recipes) {
}
