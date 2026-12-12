package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.client.session.SessionScoped;
import net.slopmonium.questcompanion.client.stack.StackCatalog;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import org.slf4j.Logger;

import java.util.List;

/** Builds the EMI-backed pieces and exposes them only through their interfaces. */
public final class EmiIntegration {

    private final EmiStackCatalog stacks;
    private final EmiRecipeSource recipeSource;
    private final EmiPaintings paintings;
    private final EmiRecipeFill filler;
    private final List<SessionScoped> sessionState;

    public EmiIntegration(Logger log) {
        HandleRegistry<EmiStack> stackHandles = new HandleRegistry<>('s');
        HandleRegistry<EmiRecipe> recipeHandles = new HandleRegistry<>('r');
        HandleRegistry<EmiRecipeCategory> categoryHandles = new HandleRegistry<>('c');
        this.stacks = new EmiStackCatalog(stackHandles);
        this.recipeSource = new EmiRecipeSource(stacks, new RecipeCardMapper(stacks, recipeHandles, categoryHandles), log);
        this.paintings = new EmiPaintings(stacks, recipeHandles, categoryHandles);
        this.filler = new EmiRecipeFill(recipeHandles, log);
        this.sessionState = List.of(stackHandles, recipeHandles, categoryHandles);
    }

    public StackCatalog stackCatalog() {
        return stacks;
    }

    public RecipeSource recipeSource() {
        return recipeSource;
    }

    public RecipeFiller recipeFiller() {
        return filler;
    }

    public PaintingProvider paintings() {
        return paintings;
    }

    public List<SessionScoped> sessionState() {
        return sessionState;
    }
}
