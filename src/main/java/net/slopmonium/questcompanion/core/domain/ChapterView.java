package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** One chapter's quest map. */
public record ChapterView(String id, RichText title, List<RichText> subtitle, List<QuestNode> quests, List<QuestEdge> edges) {
}
