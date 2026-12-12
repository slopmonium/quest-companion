package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** One recipe input: any of {@code options} works (a tag or list ingredient has several). */
public record IngredientView(List<StackRef> options) {
}
