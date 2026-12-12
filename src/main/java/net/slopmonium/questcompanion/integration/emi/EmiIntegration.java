package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.client.live.CraftingStateProbe;
import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.client.session.SessionScoped;
import net.slopmonium.questcompanion.client.stack.AutocraftLookup;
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
    private final EmiCraftingStateProbe craftingState;
    private final List<SessionScoped> sessionState;

    /** @param autocraft what the open terminal's network can auto-craft ({@link AutocraftLookup#NONE} without AE2) */
    public EmiIntegration(Logger log, AutocraftLookup autocraft) {
        HandleRegistry<EmiStack> stackHandles = new HandleRegistry<>('s');
        HandleRegistry<EmiRecipe> recipeHandles = new HandleRegistry<>('r');
        HandleRegistry<EmiRecipeCategory> categoryHandles = new HandleRegistry<>('c');
        this.stacks = new EmiStackCatalog(stackHandles);
        this.recipeSource = new EmiRecipeSource(stacks, new RecipeCardMapper(stacks, recipeHandles, categoryHandles), log);
        this.paintings = new EmiPaintings(stacks, recipeHandles, categoryHandles);
        EmiInternals internals = new EmiInternals(log);
        this.filler = new EmiRecipeFill(recipeHandles, internals, new IngredientAvailability(autocraft));
        this.craftingState = new EmiCraftingStateProbe(internals);
        this.sessionState = List.of(stackHandles, recipeHandles, categoryHandles);
    }

    public StackCatalog stackCatalog() {
        return stacks;
    }

    public RecipeSource recipeSource() {
        return recipeSource;
    }

    public CraftingStateProbe craftingStateProbe() {
        return craftingState;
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
