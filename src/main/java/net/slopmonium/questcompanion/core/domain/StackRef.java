package net.slopmonium.questcompanion.core.domain;

/** A reference to anything EMI can display (item, fluid, ...). {@code handle} is opaque and resolves to an image and to recipes. */
public record StackRef(String handle, RichText name, String kind, long amount, float chance) {
}
