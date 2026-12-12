package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** One page of recipes for a stack. */
public record RecipePage(StackRef stack, RecipeMode mode, int page, int pageCount, int total, List<RecipeCard> recipes) {
}
