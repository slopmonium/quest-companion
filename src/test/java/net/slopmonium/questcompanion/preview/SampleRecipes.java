package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.*;
import net.slopmonium.questcompanion.core.port.RecipeSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static net.slopmonium.questcompanion.preview.SampleStacks.*;

/** Three steel recipes; every stack shows them so drill-down can be clicked through. */
final class SampleRecipes implements RecipeSource {

    private static final int P = 4; // RecipeCardMapper.PADDING

    static final List<RecipeCard> RECIPES = List.of(
            new RecipeCard("r_ebf_iron", "gtceu:electric_blast_furnace/steel_from_iron", "Electric Blast Furnace", "c_ebf", 120, 62,
                    List.of(slot(0, 0, "input", IRON_DUST, WROUGHT_DUST), slot(18, 0, "input", OXYGEN), slot(72, 0, "output", STEEL_INGOT)),
                    List.of(EBF)),
            new RecipeCard("r_nuggets", "gtceu:shaped/steel_ingot_from_nuggets", "Crafting", "c_crafting", 124, 62,
                    nuggetGrid(), List.of()),
            new RecipeCard("r_ebf_dust", "gtceu:electric_blast_furnace/steel_from_dust", "Electric Blast Furnace", "c_ebf", 120, 62,
                    List.of(slot(0, 0, "input", STEEL_DUST), slot(72, 0, "output", STEEL_INGOT)),
                    List.of(EBF)));

    @Override
    public Optional<StackInfo> stack(String handle) {
        return find(handle).map(s -> new StackInfo(s, 3, 27));
    }

    @Override
    public Optional<RecipePage> recipes(String handle, RecipeMode mode, int page, int pageSize) {
        return find(handle).map(s -> new RecipePage(s, mode, 0, 1, RECIPES.size(), RECIPES));
    }

    @Override
    public List<StackRef> search(String query, int limit) {
        String q = query.toLowerCase(Locale.ROOT);
        return ALL.stream().filter(s -> s.name().toLowerCase(Locale.ROOT).contains(q)).limit(limit).toList();
    }

    private static Optional<StackRef> find(String handle) {
        return ALL.stream().filter(s -> s.handle().equals(handle)).findFirst();
    }

    private static SlotView slot(int x, int y, String role, StackRef... options) {
        return new SlotView(x + P, y + P, 18, 18, role, List.of(options));
    }

    private static List<SlotView> nuggetGrid() {
        List<SlotView> slots = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                slots.add(slot(x * 18, y * 18, "input", STEEL_NUGGET));
            }
        }
        slots.add(new SlotView(90 + P, 14 + P, 26, 26, "output", List.of(STEEL_INGOT)));
        return slots;
    }
}
