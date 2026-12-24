package thaumcraft.common.lib.crafting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.world.item.ItemStack;
import thaumcraft.api.crafting.InfusionRecipe;

/**
 * Where each ingredient of an infusion recipe can come from: what already lies on the pedestals, then the player's
 * inventory. Need 0 is the central item and need n the recipe's component n - 1. The same on both sides: the infusion
 * guide's screen counts with it and the server moves the items it names. Not in Thaumcraft.
 */
public final class InfusionPlan {
    /** One item that could be used: a unit of an inventory slot, or what a pedestal holds. */
    public record Unit(ItemStack stack, int pedestal, int slot) {
    }

    /** The unit found for each need, or null when it is missing. */
    public final Unit[] found;

    private InfusionPlan(Unit[] found) {
        this.found = found;
    }

    /** @param central the item on the central pedestal, which counts as pedestal 0; outer pedestal i is pedestal i + 1 */
    public static InfusionPlan of(InfusionRecipe recipe, ItemStack central, List<ItemStack> outer, List<ItemStack> inventory) {
        List<Predicate<ItemStack>> needs = new ArrayList<>();
        needs.add(recipe::acceptsCentral);
        needs.addAll(recipe.getComponents());

        List<Unit> pedestals = new ArrayList<>();
        for (int i = 0; i < outer.size(); i++) {
            if (!outer.get(i).isEmpty()) pedestals.add(new Unit(outer.get(i), i + 1, -1));
        }
        Unit middle = central.isEmpty() ? null : new Unit(central, 0, -1);
        List<Unit> carried = new ArrayList<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.get(i);
            for (int n = 0; n < Math.min(stack.getCount(), needs.size()); n++) {
                carried.add(new Unit(stack, -1, i));
            }
        }
        // What already lies where it is needed goes first, so it stays there.
        List<Unit> forCentral = new ArrayList<>();
        if (middle != null) forCentral.add(middle);
        forCentral.addAll(carried);
        forCentral.addAll(pedestals);
        List<Unit> forComponents = new ArrayList<>(pedestals);
        forComponents.addAll(carried);
        if (middle != null) forComponents.add(middle);

        Unit[] found = new Unit[needs.size()];
        for (int need = 0; need < needs.size(); need++) {
            assign(need, needs, forCentral, forComponents, found, new boolean[needs.size()]);
        }
        return new InfusionPlan(found);
    }

    /** Finds a unit for a need, moving other needs to other units when that is what it takes (ingredients can overlap). */
    private static boolean assign(int need, List<Predicate<ItemStack>> needs, List<Unit> forCentral, List<Unit> forComponents,
                                  Unit[] found, boolean[] visited) {
        visited[need] = true;
        List<Unit> units = need == 0 ? forCentral : forComponents;
        List<Unit> taken = new ArrayList<>();
        ItemStack failed = null;
        for (Unit unit : units) {
            // Units of one stack are the same item, so there is no need to test them all.
            if (unit.stack == failed) continue;
            if (!needs.get(need).test(unit.stack)) {
                failed = unit.stack;
            } else if (holder(found, unit) < 0) {
                found[need] = unit;
                return true;
            } else {
                taken.add(unit);
            }
        }
        for (Unit unit : taken) {
            int other = holder(found, unit);
            if (other >= 0 && !visited[other] && assign(other, needs, forCentral, forComponents, found, visited)) {
                found[need] = unit;
                return true;
            }
        }
        return false;
    }

    /** By identity: the units of one stack are equal but not the same. */
    private static int holder(Unit[] found, Unit unit) {
        for (int i = 0; i < found.length; i++) {
            if (found[i] == unit) return i;
        }
        return -1;
    }

    public int needed() {
        return found.length;
    }

    public int have() {
        return (int) Arrays.stream(found).filter(u -> u != null).count();
    }

    public boolean has(int need) {
        return found[need] != null;
    }

    /** The central item that would be used, or an empty stack. */
    public ItemStack central() {
        return found[0] == null ? ItemStack.EMPTY : found[0].stack;
    }
}
