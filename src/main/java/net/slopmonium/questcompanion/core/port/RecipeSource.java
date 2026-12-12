package net.slopmonium.questcompanion.core.port;

import net.slopmonium.questcompanion.core.domain.RecipeMode;
import net.slopmonium.questcompanion.core.domain.RecipePage;
import net.slopmonium.questcompanion.core.domain.StackInfo;
import net.slopmonium.questcompanion.core.domain.StackRef;

import java.util.List;
import java.util.Optional;

/** Read-only recipe lookup for stacks referenced by {@link StackRef#handle()}. */
public interface RecipeSource {

    Optional<StackInfo> stack(String stackHandle);

    /** @param category a category id from {@link net.slopmonium.questcompanion.core.domain.RecipePage#categories()}, or null for all */
    Optional<RecipePage> recipes(String stackHandle, RecipeMode mode, String category, int page, int pageSize);

    /** Searches the item index by display name. */
    List<StackRef> search(String query, int limit);
}
