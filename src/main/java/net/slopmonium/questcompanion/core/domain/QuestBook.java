package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** Table of contents of the quest book. */
public record QuestBook(RichText title, List<ChapterGroupView> groups) {
}
