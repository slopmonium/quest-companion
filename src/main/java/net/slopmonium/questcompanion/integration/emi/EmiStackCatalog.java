package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.slopmonium.questcompanion.client.session.HandleRegistry;
import net.slopmonium.questcompanion.client.stack.StackCatalog;
import net.slopmonium.questcompanion.core.domain.StackRef;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.Optional;

/** Maps game stacks to EMI stacks and hands out stable handles for them. */
public final class EmiStackCatalog implements StackCatalog {

    private final HandleRegistry<EmiStack> handles;

    public EmiStackCatalog(HandleRegistry<EmiStack> handles) {
        this.handles = handles;
    }

    @Override
    public StackRef ofItem(ItemStack stack) {
        return of(EmiStack.of(stack), stack.getCount(), 1f);
    }

    @Override
    public StackRef ofFluid(Fluid fluid, long amount) {
        return of(EmiStack.of(fluid), amount, 1f);
    }

    public StackRef of(EmiStack stack) {
        return of(stack, stack.getAmount(), stack.getChance());
    }

    /** Uses the ingredient's amount/chance, which is what a recipe slot shows. */
    public StackRef of(EmiStack stack, EmiIngredient context) {
        return of(stack, context.getAmount(), context.getChance());
    }

    public Optional<EmiStack> resolve(String handle) {
        return handles.owns(handle) ? handles.resolve(handle) : Optional.empty();
    }

    public boolean owns(String handle) {
        return handles.owns(handle);
    }

    private StackRef of(EmiStack stack, long amount, float chance) {
        // One handle per distinct stack regardless of amount, so the same item always maps to the same URL.
        EmiStack key = stack.copy().setAmount(1).setChance(1f);
        return new StackRef(handles.handleOf(key), stack.getName().getString(), kindOf(stack), amount, chance);
    }

    private static String kindOf(EmiStack stack) {
        Object key = stack.getKey();
        if (key instanceof Item) return "item";
        if (key instanceof Fluid) return "fluid";
        return "other";
    }
}
