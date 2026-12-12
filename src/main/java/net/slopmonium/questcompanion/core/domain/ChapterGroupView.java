package net.slopmonium.questcompanion.core.domain;

import java.util.List;

public record ChapterGroupView(String id, String title, List<ChapterSummary> chapters) {
}
