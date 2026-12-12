package net.slopmonium.questcompanion.core.domain;

/** A recipe category present in a recipe list, for the filter chips. */
public record CategoryCount(String id, RichText name, String icon, int count) {
}
