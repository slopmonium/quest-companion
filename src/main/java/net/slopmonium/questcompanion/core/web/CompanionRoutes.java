package net.slopmonium.questcompanion.core.web;

import net.slopmonium.questcompanion.core.port.ImageSource;
import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import net.slopmonium.questcompanion.core.web.endpoint.FillEndpoints;
import net.slopmonium.questcompanion.core.web.endpoint.ImageEndpoint;
import net.slopmonium.questcompanion.core.web.endpoint.QuestEndpoints;
import net.slopmonium.questcompanion.core.web.endpoint.RecipeEndpoints;
import net.slopmonium.questcompanion.core.web.endpoint.StaticAssetEndpoint;
import net.slopmonium.questcompanion.core.web.endpoint.StatusEndpoint;

import java.util.function.IntSupplier;

/** The URL map. The only place that knows which path goes to which endpoint. */
public final class CompanionRoutes {

    public static final String ASSET_ROOT = "/questcompanion-web/";

    private CompanionRoutes() {
    }

    public static CompanionWebServer install(CompanionWebServer server, QuestBookSource quests, RecipeSource recipes,
                                             RecipeFiller filler, ImageSource images, IntSupplier livePort) {
        QuestEndpoints questEndpoints = new QuestEndpoints(quests);
        RecipeEndpoints recipeEndpoints = new RecipeEndpoints(recipes);
        FillEndpoints fillEndpoints = new FillEndpoints(filler);
        return server
                .route("/api/status", new StatusEndpoint(quests, livePort))
                .route("/api/book", questEndpoints::book)
                .route("/api/chapter/", questEndpoints::chapter)
                .route("/api/quest/", questEndpoints::quest)
                .route("/api/stack/", recipeEndpoints::stack)
                .route("/api/recipes/", recipeEndpoints::recipes)
                .route("/api/search", recipeEndpoints::search)
                .route("/api/fill-check", fillEndpoints::check)
                .action("/api/fill/", fillEndpoints::fill)
                .route("/img/", new ImageEndpoint(images))
                .route("/", new StaticAssetEndpoint(ASSET_ROOT));
    }
}
