package net.slopmonium.questcompanion.core.port;

import net.slopmonium.questcompanion.core.domain.ChapterView;
import net.slopmonium.questcompanion.core.domain.QuestBook;
import net.slopmonium.questcompanion.core.domain.QuestDetail;

import java.util.Optional;

/** Read-only view of the quest book, as the local player sees it. */
public interface QuestBookSource {

    /** False while not in a world, or before quest data has been synced from the server. */
    boolean isAvailable();

    Optional<QuestBook> book();

    Optional<ChapterView> chapter(String chapterId);

    Optional<QuestDetail> quest(String questId);
}
