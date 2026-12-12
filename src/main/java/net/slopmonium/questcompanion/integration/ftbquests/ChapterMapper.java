package net.slopmonium.questcompanion.integration.ftbquests;

import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.client.text.RichTexts;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Movable;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestLink;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.slopmonium.questcompanion.core.domain.ChapterView;
import net.slopmonium.questcompanion.core.domain.QuestEdge;
import net.slopmonium.questcompanion.core.domain.QuestNode;
import dev.ftb.mods.ftbquests.util.TextUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builds the quest map for one chapter: visible quests, quest links, and dependency lines. */
final class ChapterMapper {

    private final QuestStatusResolver statuses;

    ChapterMapper(QuestStatusResolver statuses) {
        this.statuses = statuses;
    }

    ChapterView map(TeamData team, Chapter chapter) {
        List<QuestNode> nodes = new ArrayList<>();
        Set<Quest> shown = new HashSet<>();
        for (Quest quest : chapter.getQuests()) {
            if (quest.isVisible(team)) {
                shown.add(quest);
                nodes.add(node(team, quest, quest, null));
            }
        }
        for (QuestLink link : chapter.getQuestLinks()) {
            link.getQuest().filter(q -> link.isVisible(team) && q.isVisible(team))
                    .ifPresent(target -> nodes.add(node(team, link, target, link)));
        }
        List<RichText> subtitle = chapter.getRawSubtitle().stream().map(raw -> RichTexts.of(TextUtils.parseRawText(raw))).toList();
        return new ChapterView(QuestIds.id(chapter), RichTexts.of(chapter.getTitle()), subtitle, nodes, edges(shown));
    }

    private QuestNode node(TeamData team, Movable placed, Quest quest, QuestLink link) {
        double size = placed.getWidth() > 0 ? placed.getWidth() : quest.getChapter().getDefaultQuestSize();
        return new QuestNode(
                link == null ? QuestIds.id(quest) : QuestIds.id(link),
                RichTexts.of(quest.getTitle()),
                QuestIds.iconHandle(quest),
                placed.getX(), placed.getY(), size, placed.getShape(),
                statuses.status(team, quest),
                quest.isOptional(),
                link == null ? null : QuestIds.id(quest),
                link == null ? null : QuestIds.id(quest.getChapter()));
    }

    private static List<QuestEdge> edges(Set<Quest> shown) {
        List<QuestEdge> edges = new ArrayList<>();
        for (Quest quest : shown) {
            if (quest.shouldHideDependencyLines()) continue;
            quest.streamDependencies()
                    .filter(dep -> dep instanceof Quest q && shown.contains(q))
                    .forEach(dep -> edges.add(new QuestEdge(QuestIds.id(dep), QuestIds.id(quest))));
        }
        return edges;
    }
}
