package net.slopmonium.questcompanion.integration.ftbquests;

import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.slopmonium.questcompanion.core.domain.QuestStatus;

/** Decides how a quest's progress is shown, using the same rules as the in-game book. */
final class QuestStatusResolver {

    QuestStatus status(TeamData team, Quest quest) {
        if (team.isCompleted(quest)) {
            return QuestStatus.COMPLETED;
        }
        if (!team.canStartTasks(quest)) {
            return QuestStatus.LOCKED;
        }
        return team.getRelativeProgress(quest) > 0 ? QuestStatus.IN_PROGRESS : QuestStatus.AVAILABLE;
    }
}
