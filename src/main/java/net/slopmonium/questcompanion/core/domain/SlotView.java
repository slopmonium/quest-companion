package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/**
 * A slot inside a recipe image. {@code role} is "input" or "output". {@code inputIndex} points into
 * {@link RecipeCard#inputs()} for input slots (-1 if it matches none), so availability can tint the slot.
 */
public record SlotView(int x, int y, int width, int height, String role, List<StackRef> options, int inputIndex) {
}
