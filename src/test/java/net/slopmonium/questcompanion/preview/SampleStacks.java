package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.StackRef;

import java.util.List;

import static net.slopmonium.questcompanion.preview.SampleText.mc;

/** Sample items for the preview. Handles match image names under src/test/resources/preview/img. */
final class SampleStacks {

    static final StackRef STEEL_INGOT = item("s_steel_ingot", "Steel Ingot");
    static final StackRef STEEL_PLATE = item("s_steel_plate", "Steel Plate");
    static final StackRef STEEL_DUST = item("s_steel_dust", "Steel Dust");
    static final StackRef STEEL_NUGGET = item("s_steel_nugget", "Steel Nugget");
    static final StackRef IRON_DUST = item("s_iron_dust", "Iron Dust");
    static final StackRef WROUGHT_DUST = item("s_wrought_dust", "Wrought Iron Dust");
    static final StackRef WROUGHT_INGOT = item("s_wrought_ingot", "Wrought Iron Ingot");
    static final StackRef OXYGEN = new StackRef("s_oxygen", mc("Oxygen"), "fluid", 200, 1f);
    static final StackRef EBF = item("s_ebf", "Electric Blast Furnace");
    static final StackRef CIRCUIT = item("s_circuit", "§eBasic Electronic Circuit");
    static final StackRef LV_MOTOR = item("s_lv_motor", "LV Electric Motor");
    static final StackRef MV_MOTOR = item("q_mv_motor", "MV Electric Motor");

    /** GregTech registers one machine per voltage tier; the card has to wrap these. */
    static final List<StackRef> MACERATORS = List.of(
            item("q_bronze", "Steam Macerator"), item("s_lv_motor", "§7Basic Macerator"),
            item("q_mv_motor", "§bAdvanced Macerator"), item("q_steel_casing", "§6Advanced Macerator II"),
            item("q_stainless", "§5Advanced Macerator III"), item("s_ebf", "§1Elite Macerator"),
            item("q_steel_casing", "§dElite Macerator II"), item("q_stainless", "§cElite Macerator III"),
            item("s_ebf", "§3Ultimate Macerator"), item("q_bronze", "§4Ultimate Macerator II"));

    static final List<StackRef> ALL = List.of(STEEL_INGOT, STEEL_PLATE, STEEL_DUST, STEEL_NUGGET, IRON_DUST,
            WROUGHT_DUST, WROUGHT_INGOT, OXYGEN, EBF, CIRCUIT, LV_MOTOR);

    private SampleStacks() {
    }

    static StackRef item(String handle, String name) {
        return new StackRef(handle, mc(name), "item", 1, 1f);
    }

    static StackRef withAmount(StackRef stack, long amount) {
        return new StackRef(stack.handle(), stack.name(), stack.kind(), amount, stack.chance());
    }

    static StackRef withChance(StackRef stack, float chance) {
        return new StackRef(stack.handle(), stack.name(), stack.kind(), stack.amount(), chance);
    }
}
