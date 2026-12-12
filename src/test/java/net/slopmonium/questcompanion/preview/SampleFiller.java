package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.domain.FillResult;
import net.slopmonium.questcompanion.core.domain.FillState;
import net.slopmonium.questcompanion.core.port.RecipeFiller;

/** Pretends a crafting table is open: only the crafting recipe can be filled. */
final class SampleFiller implements RecipeFiller {

    private static final String TARGET = "Crafting Table";

    @Override
    public FillCheck check(String recipe) {
        return new FillCheck(recipe, state(recipe), TARGET);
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
