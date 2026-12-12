package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** Table of contents of the quest book. */
public record QuestBook(String title, List<ChapterGroupView> groups) {
}
