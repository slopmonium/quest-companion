package net.slopmonium.questcompanion.integration.ftbquests;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Turns FTB Quests description components into plain text lines, dropping in-book-only markup. */
final class QuestTextFlattener {

    List<String> lines(List<Component> components) {
        List<String> lines = new ArrayList<>(components.size());
        for (Component component : components) {
            String line = component.getString();
            String trimmed = line.trim();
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
