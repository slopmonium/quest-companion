package net.slopmonium.questcompanion.integration.ftbquests;

import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.client.text.RichTexts;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.ChapterGroup;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.slopmonium.questcompanion.core.domain.ChapterGroupView;
import net.slopmonium.questcompanion.core.domain.ChapterSummary;
import net.slopmonium.questcompanion.core.domain.ChapterView;
import net.slopmonium.questcompanion.core.domain.QuestBook;
import net.slopmonium.questcompanion.core.domain.QuestDetail;
import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@link QuestBookSource} over FTB Quests' client-side copy of the quest book.
 * Only shows what the in-game book would show this player (invisible quests stay hidden).
 */
final class FtbQuestBookSource implements QuestBookSource {

    private final ChapterMapper chapters;
    private final QuestDetailMapper details;

    FtbQuestBookSource(ChapterMapper chapters, QuestDetailMapper details) {
        this.chapters = chapters;
        this.details = details;
    }

    @Override
    public boolean isAvailable() {
        return Minecraft.getInstance().player != null && ClientQuestFile.exists() && ClientQuestFile.INSTANCE.selfTeamData != null
                && !ClientQuestFile.INSTANCE.selfTeamData.isLocked();
    }

    @Override
    public Optional<QuestBook> book() {
        if (!isAvailable()) return Optional.empty();
        ClientQuestFile file = ClientQuestFile.INSTANCE;
        TeamData team = file.selfTeamData;
        List<ChapterGroupView> groups = new ArrayList<>();
        for (ChapterGroup group : file.getChapterGroups()) {
            if (!group.isVisible(team)) continue;
            List<ChapterSummary> summaries = group.getChapters().stream()
                    .filter(chapter -> chapter.isVisible(team))
                    .map(chapter -> new ChapterSummary(QuestIds.id(chapter), RichTexts.of(chapter.getTitle()),
                            QuestIds.iconHandle(chapter), team.getRelativeProgress(chapter)))
                    .toList();
            if (!summaries.isEmpty()) {
                groups.add(new ChapterGroupView(QuestIds.id(group), group.isDefaultGroup() ? RichText.EMPTY : RichTexts.of(group.getTitle()), summaries));
            }
        }
        return Optional.of(new QuestBook(RichTexts.of(file.getTitle()), groups));
    }

    @Override
    public Optional<ChapterView> chapter(String chapterId) {
        if (!isAvailable()) return Optional.empty();
        TeamData team = ClientQuestFile.INSTANCE.selfTeamData;
        return QuestIds.parse(chapterId).stream()
                .mapToObj(id -> ClientQuestFile.INSTANCE.getChapter(id))
                .filter(chapter -> chapter != null && chapter.isVisible(team))
                .findFirst()
                .map(chapter -> chapters.map(team, chapter));
    }

    @Override
    public Optional<QuestDetail> quest(String questId) {
        if (!isAvailable()) return Optional.empty();
        TeamData team = ClientQuestFile.INSTANCE.selfTeamData;
        return QuestIds.parse(questId).stream()
                .mapToObj(id -> ClientQuestFile.INSTANCE.getQuest(id))
                .filter(quest -> quest != null && quest.isVisible(team))
                .findFirst()
                .map(quest -> details.map(team, quest));
    }
}
