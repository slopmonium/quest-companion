package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * The widgets EMI would show for one recipe, captured by running {@link EmiRecipe#addWidgets}
 * against our own {@link WidgetHolder}, exactly as EMI's recipe screen does.
 */
record CapturedLayout(int width, int height, List<Widget> widgets) {

    static CapturedLayout of(EmiRecipe recipe) {
        Holder holder = new Holder(recipe.getDisplayWidth(), recipe.getDisplayHeight());
        recipe.addWidgets(holder);
        return new CapturedLayout(holder.width, holder.height, List.copyOf(holder.widgets));
    }

    private static final class Holder implements WidgetHolder {
        private final int width;
        private final int height;
        private final List<Widget> widgets = new ArrayList<>();

        Holder(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public <T extends Widget> T add(T widget) {
            widgets.add(widget);
            return widget;
        }
    }
}
