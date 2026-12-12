package net.slopmonium.questcompanion.core.domain;

/** Fill state of one recipe. {@code target} is the title of the open screen, if any. */
public record FillCheck(String recipe, FillState state, String target) {
}
