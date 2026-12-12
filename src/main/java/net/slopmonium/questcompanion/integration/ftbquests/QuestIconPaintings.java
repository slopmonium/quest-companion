package net.slopmonium.questcompanion.integration.ftbquests;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import net.slopmonium.questcompanion.client.render.Painting;
import net.slopmonium.questcompanion.client.render.PaintingProvider;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Optional;

/** Icons for quests, chapters, tasks and rewards, drawn with FTB Quests' own icon renderer. */
final class QuestIconPaintings implements PaintingProvider {

    @Override
    public Optional<Painting> painting(String handle) {
        if (!QuestIds.isIconHandle(handle) || !ClientQuestFile.exists()) {
            return Optional.empty();
        }
        return QuestIds.parseIconHandle(handle).stream()
                .mapToObj(id -> ClientQuestFile.INSTANCE.getBase(id))
                .filter(object -> object != null)
                .findFirst()
                .map(QuestObjectBase::getIcon)
                .filter(icon -> !icon.isEmpty())
                .map(QuestIconPaintings::painting);
    }

    private static Painting painting(Icon icon) {
        return new Painting() {
            @Override public int width() { return 16; }
            @Override public int height() { return 16; }
            @Override public void paint(GuiGraphics graphics) { icon.draw(graphics, 0, 0, 16, 16); }
        };
    }
}
