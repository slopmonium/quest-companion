package net.slopmonium.questcompanion.integration.ftbquests;

import net.minecraft.network.chat.Component;
import net.slopmonium.questcompanion.client.text.RichTexts;
import net.slopmonium.questcompanion.core.domain.RichText;

import java.util.ArrayList;
import java.util.List;

/** Turns FTB Quests description components into styled lines, dropping in-book-only markup. */
final class QuestTextFlattener {

    List<RichText> lines(List<Component> components) {
        List<RichText> lines = new ArrayList<>(components.size());
        for (Component component : components) {
            RichText line = RichTexts.of(component);
            String trimmed = line.plain().trim();
            // Embedded images and page breaks only make sense inside the in-game book.
            if (trimmed.startsWith("{image:") || trimmed.equals("{@pagebreak}")) {
                continue;
            }
            lines.add(line);
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }
}
