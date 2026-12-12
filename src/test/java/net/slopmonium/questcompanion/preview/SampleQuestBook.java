package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.*;
import net.slopmonium.questcompanion.core.port.QuestBookSource;

import java.util.List;
import java.util.Optional;

import static net.slopmonium.questcompanion.preview.SampleStacks.*;

/** A small GregTech-style quest book for the preview server. */
final class SampleQuestBook implements QuestBookSource {

    private static final String LV = "4C56000000000001";

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public Optional<QuestBook> book() {
        return Optional.of(new QuestBook("Star Technology", List.of(
                new ChapterGroupView("g0", "", List.of(
                        new ChapterSummary("5354000000000001", "Steam Age", "q_bronze", 100))),
                new ChapterGroupView("g1", "Electric Technology", List.of(
                        new ChapterSummary(LV, "Low Voltage", "s_lv_motor", 46),
                        new ChapterSummary("4D56000000000001", "Medium Voltage", "q_mv_motor", 0),
                        new ChapterSummary("4856000000000001", "High Voltage", "q_stainless", 0))))));
    }

    @Override
    public Optional<ChapterView> chapter(String id) {
        if (!LV.equals(id)) {
            return Optional.of(new ChapterView(id, "Coming up", List.of(), List.of(), List.of()));
        }
        List<QuestNode> nodes = List.of(
                node("A1", "Welcome to LV", "s_lv_motor", 0, 0, 1.5, "gear", QuestStatus.COMPLETED, false),
                node("A2", "Basic Circuits", "s_circuit", 3, -2.5, 1, "circle", QuestStatus.COMPLETED, false),
                node("A3", "Steel", "s_steel_ingot", 3.5, 0.5, 1.25, "circle", QuestStatus.IN_PROGRESS, false),
                node("A4", "Steel Plates", "s_steel_plate", 7, 0.5, 1, "square", QuestStatus.AVAILABLE, false),
                node("A5", "LV Motors", "s_lv_motor", 7, -2.5, 1, "square", QuestStatus.AVAILABLE, false),
                node("A6", "Electric Blast Furnace", "s_ebf", 3.5, 3.5, 1.5, "hexagon", QuestStatus.LOCKED, false),
                node("A7", "Wrought Iron", "s_wrought_ingot", 0, 3.5, 1, "diamond", QuestStatus.COMPLETED, true),
                new QuestNode("L1", "Coke Oven", "q_bronze", -3.5, 0, 1, "rsquare", QuestStatus.COMPLETED, false,
                        "5354000000000009", "5354000000000001"));
        List<QuestEdge> edges = List.of(new QuestEdge("A1", "A2"), new QuestEdge("A1", "A3"), new QuestEdge("A3", "A4"),
                new QuestEdge("A2", "A5"), new QuestEdge("A4", "A5"), new QuestEdge("A3", "A6"), new QuestEdge("A7", "A6"));
        return Optional.of(new ChapterView(LV, "Low Voltage", List.of("Your first steps into electricity."), nodes, edges));
    }

    @Override
    public Optional<QuestDetail> quest(String id) {
        return Optional.of(new QuestDetail(id, LV, "Steel", "The backbone of LV",
                List.of("Steel is needed for almost every LV machine.",
                        "",
                        "Smelt Iron Dust with Oxygen in an Electric Blast Furnace, or craft ingots from nuggets."),
                QuestStatus.IN_PROGRESS, false,
                List.of(new TaskView("T1", "16x Steel Ingot", "s_steel_ingot", "ftbquests:item", "5 / 16", false, List.of(STEEL_INGOT)),
                        new TaskView("T2", "4x Steel Plate", "s_steel_plate", "ftbquests:item", "0 / 4", false, List.of(STEEL_PLATE)),
                        new TaskView("T3", "1,000 mB Oxygen", "s_oxygen", "ftbquests:fluid", "1,000 / 1,000", true,
                                List.of(withAmount(OXYGEN, 1000)))),
                List.of(new RewardView("4x Steel Ingot", "s_steel_ingot", STEEL_INGOT),
                        new RewardView("LV Electric Motor", "s_lv_motor", LV_MOTOR),
                        new RewardView("250 XP", "q_xp", null)),
                List.of(new QuestRef("A1", LV, "Welcome to LV", "s_lv_motor", QuestStatus.COMPLETED))));
    }

    private static QuestNode node(String id, String title, String icon, double x, double y, double size, String shape,
                                  QuestStatus status, boolean optional) {
        return new QuestNode(id, title, icon, x, y, size, shape, status, optional, null, null);
    }
}
