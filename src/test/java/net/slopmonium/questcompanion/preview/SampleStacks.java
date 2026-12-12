package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.StackRef;

import java.util.List;

/** Sample items for the preview. Handles match image names under src/test/resources/preview/img. */
final class SampleStacks {

    static final StackRef STEEL_INGOT = item("s_steel_ingot", "Steel Ingot", 1);
    static final StackRef STEEL_PLATE = item("s_steel_plate", "Steel Plate", 1);
    static final StackRef STEEL_DUST = item("s_steel_dust", "Steel Dust", 1);
    static final StackRef STEEL_NUGGET = item("s_steel_nugget", "Steel Nugget", 1);
    static final StackRef IRON_DUST = item("s_iron_dust", "Iron Dust", 1);
    static final StackRef WROUGHT_DUST = item("s_wrought_dust", "Wrought Iron Dust", 1);
    static final StackRef WROUGHT_INGOT = item("s_wrought_ingot", "Wrought Iron Ingot", 1);
    static final StackRef OXYGEN = new StackRef("s_oxygen", "Oxygen", "fluid", 200, 1f);
    static final StackRef EBF = item("s_ebf", "Electric Blast Furnace", 1);
    static final StackRef CIRCUIT = item("s_circuit", "Basic Electronic Circuit", 1);
    static final StackRef LV_MOTOR = item("s_lv_motor", "LV Electric Motor", 1);

    static final List<StackRef> ALL = List.of(STEEL_INGOT, STEEL_PLATE, STEEL_DUST, STEEL_NUGGET, IRON_DUST,
            WROUGHT_DUST, WROUGHT_INGOT, OXYGEN, EBF, CIRCUIT, LV_MOTOR);

    private SampleStacks() {
    }

    static StackRef item(String handle, String name, long amount) {
        return new StackRef(handle, name, "item", amount, 1f);
    }

    static StackRef withAmount(StackRef stack, long amount) {
        return new StackRef(stack.handle(), stack.name(), stack.kind(), amount, stack.chance());
    }
}
