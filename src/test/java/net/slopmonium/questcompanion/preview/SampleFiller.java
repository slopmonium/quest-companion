package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.Availability;
import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.domain.FillResult;
import net.slopmonium.questcompanion.core.domain.FillState;
import net.slopmonium.questcompanion.core.port.RecipeFiller;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static net.slopmonium.questcompanion.core.domain.Availability.*;

/**
 * Pretends an AE2 crafting terminal is open: the crafting recipe can be filled (two nuggets would be
 * auto-crafted), the furnace recipes cannot, and one input is missing entirely.
 */
final class SampleFiller implements RecipeFiller {

    static final String TARGET = "ME Crafting Terminal";

    private static final Map<String, List<Availability>> INPUTS = Map.of(
            "r_ebf_iron", List.of(HAVE, MISSING),
            "r_nuggets", List.of(HAVE, HAVE, HAVE, HAVE, HAVE, HAVE, HAVE, CRAFTABLE, CRAFTABLE),
            "r_ebf_dust", List.of(CRAFTABLE),
            "r_macerate", List.of(HAVE));

    @Override
    public FillCheck check(String recipe) {
        return new FillCheck(recipe, state(recipe), TARGET, INPUTS.getOrDefault(recipe, Collections.emptyList()));
    }

    @Override
    public FillResult fill(String recipe, boolean asMany) {
        System.out.println("[preview] fill " + recipe + (asMany ? " (max)" : ""));
        FillState state = state(recipe);
        return new FillResult(recipe, state == FillState.READY, state, TARGET);
    }

    private static FillState state(String recipe) {
        return recipe.equals("r_nuggets") ? FillState.READY : FillState.UNSUPPORTED;
    }
}
