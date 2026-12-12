package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** Everything the side panel shows for one quest. {@code detailsHidden} mirrors FTB Quests' "hide details until startable". */
public record QuestDetail(String id, String chapterId, String title, String subtitle, List<String> description,
                          QuestStatus status, boolean detailsHidden, List<TaskView> tasks, List<RewardView> rewards,
                          List<QuestRef> dependencies) {
}
