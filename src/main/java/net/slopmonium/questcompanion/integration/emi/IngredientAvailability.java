package net.slopmonium.questcompanion.integration.emi;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.slopmonium.questcompanion.client.stack.AutocraftLookup;
import net.slopmonium.questcompanion.core.domain.Availability;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Marks each recipe input as on hand, auto-craftable, or missing, the way EMI tints slots when you view a
 * recipe from a crafting screen. "On hand" uses what EMI's handler for the open screen can draw from
 * (player inventory, plus terminal storage for Tom's storage and AE2), counting shared stacks only once.
 */
final class IngredientAvailability {

    private final AutocraftLookup autocraft;

    IngredientAvailability(AutocraftLookup autocraft) {
        this.autocraft = autocraft;
    }

    List<Availability> of(EmiRecipe recipe) {
        EmiPlayerInventory inventory = EmiPlayerInventory.of(Minecraft.getInstance().player);
        Optional<AutocraftLookup.Catalog> craftable = autocraft.forOpenScreen();
        Map<EmiStack, Long> used = new HashMap<>();
        List<Availability> result = new ArrayList<>();
        for (EmiIngredient ingredient : RecipeInputs.of(recipe)) {
            Availability availability = takeFromInventory(ingredient, inventory, used) ? Availability.HAVE
                    : craftable.filter(c -> anyAutocraftable(ingredient, c)).isPresent() ? Availability.CRAFTABLE
                    : Availability.MISSING;
            result.add(availability);
        }
        return result;
    }

    private static boolean takeFromInventory(EmiIngredient ingredient, EmiPlayerInventory inventory, Map<EmiStack, Long> used) {
        for (EmiStack option : ingredient.getEmiStacks()) {
            EmiStack stored = inventory.inventory.get(option);
            if (stored == null) continue;
            long need = Math.max(1, option.getAmount());
            long left = stored.getAmount() - used.getOrDefault(stored, 0L);
            if (left >= need) {
                used.merge(stored, need, Long::sum);
                return true;
            }
        }
        return false;
    }

    private static boolean anyAutocraftable(EmiIngredient ingredient, AutocraftLookup.Catalog catalog) {
        for (EmiStack option : ingredient.getEmiStacks()) {
            Object key = option.getKey();
            if (key instanceof Item && catalog.canAutocraft(option.getItemStack())) return true;
            if (key instanceof Fluid fluid && catalog.canAutocraft(fluid)) return true;
        }
        return false;
    }
}
