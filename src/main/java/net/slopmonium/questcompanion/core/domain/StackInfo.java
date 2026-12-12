package net.slopmonium.questcompanion.core.domain;

/** Header data for the recipe browser. */
public record StackInfo(StackRef stack, int recipeCount, int useCount) {
}
