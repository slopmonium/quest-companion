package net.slopmonium.questcompanion.core.port;

import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.domain.FillResult;

/** Moves a recipe's ingredients into the crafting screen open in the game (EMI's "+" button). */
public interface RecipeFiller {

    FillCheck check(String recipeHandle);

    /** @param asMany fill as many crafts as possible (EMI's shift-click) instead of one */
    FillResult fill(String recipeHandle, boolean asMany);
}
