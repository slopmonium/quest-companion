package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.client.live.CraftingStateProbe;
import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.slopmonium.questcompanion.core.session.HandleRegistry;
import net.slopmonium.questcompanion.core.session.SessionScoped;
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
    private final List<SessionScoped> recipeState;

    /** @param autocraft what the open terminal's network can auto-craft ({@link AutocraftLookup#NONE} without AE2) */
    public EmiIntegration(Logger log, AutocraftLookup autocraft) {
        // Caps keep a long session bounded; they are far above what one browsing session touches at a time.
        HandleRegistry<EmiStack> stackHandles = new HandleRegistry<>('s', 20_000);
        HandleRegistry<EmiRecipe> recipeHandles = new HandleRegistry<>('r', 5_000);
        HandleRegistry<EmiRecipeCategory> categoryHandles = new HandleRegistry<>('c', 2_000);
        this.stacks = new EmiStackCatalog(stackHandles);
        this.recipeSource = new EmiRecipeSource(stacks, new RecipeCardMapper(stacks, recipeHandles, categoryHandles), log);
        this.paintings = new EmiPaintings(stacks, recipeHandles, categoryHandles);
        EmiInternals internals = new EmiInternals(log);
        this.filler = new EmiRecipeFill(recipeHandles, internals, new IngredientAvailability(autocraft));
        this.craftingState = new EmiCraftingStateProbe(internals);
        this.sessionState = List.of(stackHandles, recipeHandles, categoryHandles);
        this.recipeState = List.of(recipeHandles, categoryHandles);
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

    /** Everything to clear when leaving a world. */
    public List<SessionScoped> sessionState() {
        return sessionState;
    }

    /** What refers to EMI's current recipe set, and must be dropped when EMI reloads recipes. */
    public List<SessionScoped> recipeState() {
        return recipeState;
    }
}
