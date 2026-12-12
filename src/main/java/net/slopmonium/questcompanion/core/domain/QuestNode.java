package net.slopmonium.questcompanion.core.domain;

/**
 * A quest placed on the chapter map, in quest-book grid units.
 * {@code linkedQuestId} is set when this node is a link to a quest that lives in another chapter.
 */
public record QuestNode(String id, RichText title, String icon, double x, double y, double size, String shape,
                        QuestStatus status, boolean optional, String linkedQuestId, String linkedChapterId) {
}
