package net.slopmonium.questcompanion.core.domain;

/**
 * Fill state of one recipe. {@code target} is the title of the open screen, if any.
 * {@code inputs} gives availability per {@link RecipeCard#inputs()} entry, in the same order.
 */
public record FillCheck(String recipe, FillState state, String target, java.util.List<Availability> inputs) {
}
