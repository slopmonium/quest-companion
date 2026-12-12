package net.slopmonium.questcompanion.core.domain;

/** A chapter entry in the table of contents. {@code progress} is 0-100. */
public record ChapterSummary(String id, String title, String icon, int progress) {
}
