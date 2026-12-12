package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.*;
import net.slopmonium.questcompanion.core.port.RecipeSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static net.slopmonium.questcompanion.preview.SampleStacks.*;
import static net.slopmonium.questcompanion.preview.SampleText.mc;

/** A handful of steel recipes in three categories; every stack shows them so drill-down can be clicked through. */
final class SampleRecipes implements RecipeSource {

    private static final int P = 4; // RecipeCardMapper.PADDING

    record Category(String id, RichText name, String icon) {
    }

    static final Category EBF_CAT = new Category("gtceu:electric_blast_furnace", mc("Electric Blast Furnace"), "c_ebf");
    static final Category CRAFTING = new Category("minecraft:crafting", mc("Crafting"), "c_crafting");
    static final Category MACERATOR = new Category("gtceu:macerator", mc("Macerator"), "q_steel_casing");

    record Sample(Category category, RecipeCard card) {
    }

    static final List<Sample> RECIPES = List.of(
            new Sample(EBF_CAT, card("r_ebf_iron", "gtceu:electric_blast_furnace/steel_from_iron", EBF_CAT, 120, 62,
                    List.of(slot(0, 0, "input", 0, IRON_DUST, WROUGHT_DUST), slot(18, 0, "input", 1, OXYGEN), slot(72, 0, "output", -1, STEEL_INGOT)),
                    List.of(EBF),
                    List.of(new IngredientView(List.of(IRON_DUST, WROUGHT_DUST)), new IngredientView(List.of(OXYGEN))),
                    List.of(STEEL_INGOT))),
            new Sample(CRAFTING, card("r_nuggets", "gtceu:shaped/steel_ingot_from_nuggets", CRAFTING, 124, 62,
                    nuggetGrid(), List.of(),
                    java.util.Collections.nCopies(9, new IngredientView(List.of(STEEL_NUGGET))),
                    List.of(STEEL_INGOT))),
            new Sample(EBF_CAT, card("r_ebf_dust", "gtceu:electric_blast_furnace/steel_from_dust", EBF_CAT, 120, 62,
                    List.of(slot(0, 0, "input", 0, STEEL_DUST), slot(72, 0, "output", -1, STEEL_INGOT)),
                    List.of(EBF),
                    List.of(new IngredientView(List.of(STEEL_DUST))),
                    List.of(STEEL_INGOT))),
            new Sample(MACERATOR, card("r_macerate", "gtceu:macerator/macerate_steel_ingot", MACERATOR, 120, 62,
                    List.of(slot(0, 0, "input", 0, STEEL_INGOT), slot(72, 0, "output", -1, STEEL_DUST),
                            slot(90, 0, "output", -1, withChance(STEEL_DUST, 0.1f))),
                    MACERATORS,
                    List.of(new IngredientView(List.of(STEEL_INGOT))),
                    List.of(STEEL_DUST, withChance(STEEL_DUST, 0.1f)))));

    @Override
    public Optional<StackInfo> stack(String handle) {
        return find(handle).map(s -> new StackInfo(s, RECIPES.size(), 27));
    }

    @Override
    public Optional<RecipePage> recipes(String handle, RecipeMode mode, String category, int page, int pageSize) {
        return find(handle).map(s -> {
            Map<Category, Integer> counts = new LinkedHashMap<>();
            RECIPES.forEach(r -> counts.merge(r.category(), 1, Integer::sum));
            List<CategoryCount> categories = new ArrayList<>();
            counts.forEach((c, n) -> categories.add(new CategoryCount(c.id(), c.name(), c.icon(), n)));
            List<RecipeCard> shown = RECIPES.stream()
                    .filter(r -> category == null || r.category().id().equals(category))
                    .map(Sample::card).toList();
            return new RecipePage(s, mode, category, 0, 1, shown.size(), categories, shown);
        });
    }

    @Override
    public List<StackRef> search(String query, int limit) {
        String q = query.toLowerCase(Locale.ROOT);
        return ALL.stream().filter(s -> s.name().plain().toLowerCase(Locale.ROOT).contains(q)).limit(limit).toList();
    }

    private static Optional<StackRef> find(String handle) {
        return ALL.stream().filter(s -> s.handle().equals(handle)).findFirst();
    }

    private static RecipeCard card(String handle, String id, Category c, int w, int h, List<SlotView> slots,
                                   List<StackRef> machines, List<IngredientView> inputs, List<StackRef> outputs) {
        return new RecipeCard(handle, id, c.name(), c.icon(), w, h, slots, machines, inputs, outputs);
    }

    private static SlotView slot(int x, int y, String role, int inputIndex, StackRef... options) {
        return new SlotView(x + P, y + P, 18, 18, role, List.of(options), inputIndex);
    }

    private static List<SlotView> nuggetGrid() {
        List<SlotView> slots = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                slots.add(slot(x * 18, y * 18, "input", y * 3 + x, STEEL_NUGGET));
            }
        }
        slots.add(new SlotView(90 + P, 14 + P, 26, 26, "output", List.of(STEEL_INGOT), -1));
        return slots;
    }
}
