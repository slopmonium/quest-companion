package net.slopmonium.questcompanion.integration.ae2;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.IClientRepo;
import appeng.menu.me.common.MEStorageMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.slopmonium.questcompanion.client.stack.AutocraftLookup;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Reads which items the ME network behind an open AE2 terminal can auto-craft, from the terminal's client-side
 * item list. Covers every terminal built on {@link MEStorageMenu}: AE2's crafting/pattern terminals and
 * AE2 Wireless Terminals / ExtendedAE variants.
 */
final class Ae2AutocraftLookup implements AutocraftLookup {

    @Override
    public Optional<Catalog> forOpenScreen() {
        if (!(Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen)
                || !(screen.getMenu() instanceof MEStorageMenu menu)) {
            return Optional.empty();
        }
        IClientRepo repo = menu.getClientRepo();
        if (repo == null) {
            return Optional.empty();
        }
        Set<AEKey> craftable = new HashSet<>();
        for (GridInventoryEntry entry : repo.getAllEntries()) {
            if (entry.isCraftable() && entry.getWhat() != null) {
                craftable.add(entry.getWhat());
            }
        }
        return Optional.of(new Catalog() {
            @Override
            public boolean canAutocraft(ItemStack stack) {
                AEItemKey key = AEItemKey.of(stack);
                return key != null && craftable.contains(key);
            }

            @Override
            public boolean canAutocraft(Fluid fluid) {
                return craftable.contains(AEFluidKey.of(fluid));
            }
        });
    }
}
