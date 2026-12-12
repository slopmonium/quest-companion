package net.slopmonium.questcompanion.integration.ftbquests;

import net.slopmonium.questcompanion.client.text.RichTexts;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.reward.ItemReward;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import dev.ftb.mods.ftbquests.quest.task.FluidTask;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import net.slopmonium.questcompanion.client.stack.StackCatalog;
import net.slopmonium.questcompanion.core.domain.RewardView;
import net.slopmonium.questcompanion.core.domain.StackRef;
import net.slopmonium.questcompanion.core.domain.TaskView;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Maps tasks and rewards, linking the items/fluids they involve to the recipe viewer. */
final class TaskViewMapper {

    private static final int MAX_STACKS_PER_TASK = 48;

    private final StackCatalog stacks;

    TaskViewMapper(StackCatalog stacks) {
        this.stacks = stacks;
    }

    TaskView task(TeamData team, Task task) {
        String progress = task.formatProgress(team, team.getProgress(task)) + " / " + task.formatMaxProgress();
        return new TaskView(QuestIds.id(task), RichTexts.of(task.getTitle()), QuestIds.iconHandle(task),
                task.getType().getTypeId().toString(), progress, team.isCompleted(task), stacksOf(task));
    }

    RewardView reward(Reward reward) {
        StackRef stack = reward instanceof ItemReward item && !item.getItem().isEmpty() ? stacks.ofItem(item.getItem()) : null;
        return new RewardView(RichTexts.of(reward.getTitle()), QuestIds.iconHandle(reward), stack);
    }

    private List<StackRef> stacksOf(Task task) {
        if (task instanceof FluidTask fluid) {
            return List.of(stacks.ofFluid(fluid.getFluid(), fluid.getMaxProgress()));
        }
        if (task instanceof ItemTask item) {
            List<StackRef> refs = new ArrayList<>();
            // Expands tags and item filters into the concrete items that satisfy the task.
            for (ItemStack stack : item.getValidDisplayItems()) {
                if (stack.isEmpty()) continue;
                refs.add(stacks.ofItem(stack));
                if (refs.size() >= MAX_STACKS_PER_TASK) break;
            }
            return refs;
        }
        return List.of();
    }
}
