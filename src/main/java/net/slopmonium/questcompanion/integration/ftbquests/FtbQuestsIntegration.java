package net.slopmonium.questcompanion.integration.ftbquests;

import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.slopmonium.questcompanion.client.stack.StackCatalog;
import net.slopmonium.questcompanion.core.port.QuestBookSource;

/** Builds the FTB Quests-backed pieces. Depends on recipes only through {@link StackCatalog}. */
public final class FtbQuestsIntegration {

    private final QuestBookSource questBook;
    private final PaintingProvider paintings = new QuestIconPaintings();

    public FtbQuestsIntegration(StackCatalog stacks) {
        QuestStatusResolver statuses = new QuestStatusResolver();
        this.questBook = new FtbQuestBookSource(
                new ChapterMapper(statuses),
                new QuestDetailMapper(statuses, new QuestTextFlattener(), new TaskViewMapper(stacks)));
    }

    public QuestBookSource questBook() {
        return questBook;
    }

    public PaintingProvider paintings() {
        return paintings;
    }
}
