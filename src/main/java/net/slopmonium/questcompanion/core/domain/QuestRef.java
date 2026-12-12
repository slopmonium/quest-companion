package net.slopmonium.questcompanion.core.domain;

/** A lightweight pointer to a quest, e.g. a dependency. */
public record QuestRef(String id, String chapterId, String title, String icon, QuestStatus status) {
}
