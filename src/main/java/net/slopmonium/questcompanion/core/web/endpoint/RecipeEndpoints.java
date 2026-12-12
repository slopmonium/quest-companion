package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.domain.RecipeMode;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

import java.util.Locale;

/** Routes backed by the recipe viewer: stack header, paged recipes/uses, item search. */
public final class RecipeEndpoints {

    static final int DEFAULT_PAGE_SIZE = 6;
    static final int MAX_PAGE_SIZE = 24;
    static final int MAX_SEARCH_RESULTS = 120;

    private final RecipeSource recipes;

    public RecipeEndpoints(RecipeSource recipes) {
        this.recipes = recipes;
    }

    public Response stack(Request request) {
        return recipes.stack(request.tail()).<Response>map(Response::json).orElseGet(Response::notFound);
    }

    public Response recipes(Request request) {
        RecipeMode mode;
        try {
            mode = RecipeMode.valueOf(request.param("mode", "recipes").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Response.badRequest("bad-mode");
        }
        int page = Math.max(0, request.intParam("page").orElse(0));
        int size = clamp(request.intParam("size").orElse(DEFAULT_PAGE_SIZE), 1, MAX_PAGE_SIZE);
        String category = request.param("category", null);
        return recipes.recipes(request.tail(), mode, category, page, size).<Response>map(Response::json).orElseGet(Response::notFound);
    }

    public Response search(Request request) {
        String query = request.param("q", "").trim();
        if (query.length() < 2) {
            return Response.json(java.util.List.of());
        }
        int limit = clamp(request.intParam("limit").orElse(60), 1, MAX_SEARCH_RESULTS);
        return Response.json(recipes.search(query, limit));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
