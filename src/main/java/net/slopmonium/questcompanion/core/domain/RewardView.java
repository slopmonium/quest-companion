package net.slopmonium.questcompanion.core.domain;

/** A quest reward. {@code stack} is set for item rewards so they can be opened in the recipe viewer. */
public record RewardView(RichText title, String icon, StackRef stack) {
}
