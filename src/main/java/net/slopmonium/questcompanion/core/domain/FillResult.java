package net.slopmonium.questcompanion.core.domain;

/** Outcome of asking the game to fill a recipe. */
public record FillResult(String recipe, boolean filled, FillState state, String target) {
}
