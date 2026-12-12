package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.Widget;
import net.slopmonium.questcompanion.client.render.Painting;
import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Optional;

/** Pictures of EMI things: stack icons, category icons, and whole recipes drawn the way EMI draws them. */
final class EmiPaintings implements PaintingProvider {

    private static final int RECIPE_BACKGROUND = 0xFFC6C6C6; // vanilla GUI panel grey
    private static final int OFF_SCREEN = -10_000;          // mouse position that hovers nothing

    private final EmiStackCatalog stacks;
    private final HandleRegistry<EmiRecipe> recipes;
    private final HandleRegistry<EmiRecipeCategory> categories;

    EmiPaintings(EmiStackCatalog stacks, HandleRegistry<EmiRecipe> recipes, HandleRegistry<EmiRecipeCategory> categories) {
        this.stacks = stacks;
        this.recipes = recipes;
        this.categories = categories;
    }

    @Override
    public Optional<Painting> painting(String handle) {
        if (stacks.owns(handle)) {
            return stacks.resolve(handle).map(stack -> icon((g) -> stack.render(g, 0, 0, 0f, EmiIngredient.RENDER_ICON)));
        }
        if (categories.owns(handle)) {
            return categories.resolve(handle).map(category -> icon((g) -> category.render(g, 0, 0, 0f)));
        }
        if (recipes.owns(handle)) {
            return recipes.resolve(handle).map(EmiPaintings::recipe);
        }
        return Optional.empty();
    }

    private static Painting icon(java.util.function.Consumer<GuiGraphics> draw) {
        return new Painting() {
            @Override public int width() { return 16; }
            @Override public int height() { return 16; }
            @Override public void paint(GuiGraphics graphics) { draw.accept(graphics); }
        };
    }

    private static Painting recipe(EmiRecipe recipe) {
        CapturedLayout layout = CapturedLayout.of(recipe);
        int pad = RecipeCardMapper.PADDING;
        return new Painting() {
            @Override public int width() { return layout.width() + pad * 2; }
            @Override public int height() { return layout.height() + pad * 2; }
            @Override public int background() { return RECIPE_BACKGROUND; }
            @Override public boolean needsWindowSpace() { return true; }

            @Override
            public void paint(GuiGraphics graphics) {
                graphics.pose().pushPose();
                graphics.pose().translate(pad, pad, 0);
                for (Widget widget : layout.widgets()) {
                    try {
                        widget.render(graphics, OFF_SCREEN, OFF_SCREEN, 0f);
                    } catch (RuntimeException ignored) {
                        // One misbehaving widget (e.g. one that expects EMI's own screen) must not blank the image.
                    }
                }
                graphics.pose().popPose();
            }
        };
    }
}
