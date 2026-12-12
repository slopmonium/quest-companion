package net.slopmonium.questcompanion.core.domain;

import java.util.List;

public record ChapterGroupView(String id, RichText title, List<ChapterSummary> chapters) {
}
