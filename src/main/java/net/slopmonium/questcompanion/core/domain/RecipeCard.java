package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/**
 * A recipe as EMI lays it out. The image at {@code handle} is drawn at {@code width}x{@code height}
 * GUI pixels and {@code slots} gives clickable regions in the same coordinate space.
 * {@code workstations} are the machines/blocks that run this recipe category.
 * {@code inputs}/{@code outputs} list the recipe's stacks even when its picture has no clickable EMI slots
 * (e.g. GregTech's LDLib-drawn recipes and multiblock previews).
 */
public record RecipeCard(String handle, String id, RichText category, String categoryIcon, int width, int height,
                         List<SlotView> slots, List<StackRef> workstations,
                         List<IngredientView> inputs, List<StackRef> outputs) {
}
