package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.slopmonium.questcompanion.client.live.CraftingStateProbe;

import java.util.Map;

/**
 * Fingerprints what decides whether recipes can be filled: which container is open, its slots, and the
 * ingredients its EMI handler can see. Storage terminals sync their contents outside the menu's slots
 * (AE2 network repo, Tom's stored items), so the handler's inventory is included too.
 */
final class EmiCraftingStateProbe implements CraftingStateProbe {

    private final EmiInternals emi;

    EmiCraftingStateProbe(EmiInternals emi) {
        this.emi = emi;
    }

    @Override
    public long screenFingerprint() {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        if (screen == null) return 0;
        long h = System.identityHashCode(screen);
        h = h * 31 + screen.getMenu().containerId;
        h = h * 31 + screen.getMenu().getStateId(); // bumps on every slot sync from the server
        return h;
    }

    @Override
    public long inventoryFingerprint() {
        AbstractContainerScreen<?> screen = EmiApi.getHandledScreen();
        if (screen == null) return 0;
        return emi.inventoryOf(screen).map(EmiCraftingStateProbe::hash).orElse(0L);
    }

    @Override
    public String target() {
        return EmiRecipeFill.titleOf(EmiApi.getHandledScreen());
    }

    /** Order-independent, so it doesn't matter how the handler lists its stacks. */
    private static long hash(EmiPlayerInventory inventory) {
        long sum = inventory.inventory.size();
        for (Map.Entry<EmiStack, EmiStack> entry : inventory.inventory.entrySet()) {
            sum += (entry.getKey().hashCode() * 1_000_003L) ^ entry.getValue().getAmount();
        }
        return sum;
    }
}
