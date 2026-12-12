package net.slopmonium.questcompanion.core.domain;

/** A dependency line on the map: {@code from} must be done before {@code to}. */
public record QuestEdge(String from, String to) {
}
