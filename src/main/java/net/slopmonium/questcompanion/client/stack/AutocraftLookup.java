package net.slopmonium.questcompanion.client.stack;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.Optional;

/**
 * What the storage network behind the open screen can auto-craft (e.g. an AE2 terminal).
 * Lets recipe views mark inputs as "will be crafted" without knowing which storage mod is behind it.
 */
@FunctionalInterface
public interface AutocraftLookup {

    AutocraftLookup NONE = Optional::empty;

    /** A snapshot for the currently open screen, or empty if it has no auto-crafting network. Game thread only. */
    Optional<Catalog> forOpenScreen();

    interface Catalog {
        boolean canAutocraft(ItemStack stack);

        boolean canAutocraft(Fluid fluid);
    }
}
