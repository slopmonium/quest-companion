package net.slopmonium.questcompanion.integration.ftbquests;

import net.slopmonium.questcompanion.client.text.RichTexts;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.slopmonium.questcompanion.core.domain.QuestDetail;
import net.slopmonium.questcompanion.core.domain.QuestRef;
import net.slopmonium.questcompanion.core.domain.QuestStatus;

import java.util.List;

/** Builds the side-panel detail for one quest, honouring "hide details until startable". */
final class QuestDetailMapper {

    private final QuestStatusResolver statuses;
    private final QuestTextFlattener text;
    private final TaskViewMapper tasks;

    QuestDetailMapper(QuestStatusResolver statuses, QuestTextFlattener text, TaskViewMapper tasks) {
        this.statuses = statuses;
        this.text = text;
        this.tasks = tasks;
    }

    QuestDetail map(TeamData team, Quest quest) {
        QuestStatus status = statuses.status(team, quest);
        boolean hidden = status == QuestStatus.LOCKED && quest.hideDetailsUntilStartable();
        return new QuestDetail(
                QuestIds.id(quest),
                QuestIds.id(quest.getChapter()),
                RichTexts.of(quest.getTitle()),
                RichTexts.of(quest.getSubtitle()),
                hidden ? List.of() : text.lines(quest.getDescription()),
                status,
                hidden,
                hidden ? List.of() : quest.getTasks().stream().map(t -> tasks.task(team, t)).toList(),
                hidden ? List.of() : quest.getRewards().stream().map(tasks::reward).toList(),
                dependencies(team, quest));
    }

    private List<QuestRef> dependencies(TeamData team, Quest quest) {
        return quest.streamDependencies()
                .filter(dep -> dep instanceof Quest q && q.isVisible(team))
                .map(dep -> (Quest) dep)
                .map(dep -> new QuestRef(QuestIds.id(dep), QuestIds.id(dep.getChapter()), RichTexts.of(dep.getTitle()),
                        QuestIds.iconHandle(dep), statuses.status(team, dep)))
                .toList();
    }
}
