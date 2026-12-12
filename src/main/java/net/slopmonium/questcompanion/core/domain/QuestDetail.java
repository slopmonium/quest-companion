package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** Everything the side panel shows for one quest. {@code detailsHidden} mirrors FTB Quests' "hide details until startable". */
public record QuestDetail(String id, String chapterId, RichText title, RichText subtitle, List<RichText> description,
                          QuestStatus status, boolean detailsHidden, List<TaskView> tasks, List<RewardView> rewards,
                          List<QuestRef> dependencies) {
}
