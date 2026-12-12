package net.slopmonium.questcompanion.client.stack;

import net.slopmonium.questcompanion.core.domain.StackRef;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * Turns game stacks into {@link StackRef}s that the recipe viewer understands.
 * Lets the quest integration link items to recipes without knowing which recipe mod is behind it.
 */
public interface StackCatalog {

    StackRef ofItem(ItemStack stack);

    StackRef ofFluid(Fluid fluid, long amount);
}
