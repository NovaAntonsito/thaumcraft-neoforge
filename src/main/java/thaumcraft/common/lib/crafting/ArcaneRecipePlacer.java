package thaumcraft.common.lib.crafting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.ArcaneCraftingInput;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerArcaneWorkbench;

/**
 * Lays an arcane recipe out on the arcane workbench from the player's inventory. Unlike the vanilla recipe book it also
 * places incomplete recipes: what the player has goes in, the rest stays empty for the screen to mark.
 */
public final class ArcaneRecipePlacer {
    private ArcaneRecipePlacer() {
    }

    /** What goes in each of the nine grid slots; {@link Ingredient#EMPTY} for the ones left empty. */
    public static Ingredient[] layout(IArcaneRecipe recipe) {
        Ingredient[] out = new Ingredient[ArcaneCraftingInput.GRID];
        Arrays.fill(out, Ingredient.EMPTY);
        List<Ingredient> ingredients = recipe.getIngredients();
        int width = 3;
        int left = 0;
        int top = 0;
        if (recipe.getCraftingRecipe() instanceof ShapedRecipe shaped) {
            width = shaped.getWidth();
            left = (3 - width) / 2;
            top = (3 - shaped.getHeight()) / 2;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            out[left + i % width + (top + i / width) * 3] = ingredients.get(i);
        }
        return out;
    }

    /** Which slots of the layout can be filled with what is in the grid and the inventory. */
    public static boolean[] available(Ingredient[] layout, Container bench, Inventory inventory) {
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < ArcaneCraftingInput.GRID; i++) {
            if (!bench.getItem(i).isEmpty()) pool.add(bench.getItem(i).copy());
        }
        for (ItemStack stack : inventory.items) {
            if (isUsable(stack)) pool.add(stack.copy());
        }
        boolean[] out = new boolean[layout.length];
        for (int slot : pickOrder(layout)) {
            for (ItemStack stack : pool) {
                if (!stack.isEmpty() && layout[slot].test(stack)) {
                    stack.shrink(1);
                    out[slot] = true;
                    break;
                }
            }
        }
        return out;
    }

    /** How many crystals of an aspect the player has, in the workbench and the inventory. */
    public static int countCrystals(Aspect aspect, Container bench, Inventory inventory) {
        ItemStack crystal = ConfigItems.crystalEssence.get().makeCrystal(aspect, 1);
        int count = 0;
        for (int i = ArcaneCraftingInput.GRID; i < ArcaneCraftingInput.SIZE; i++) {
            if (ItemStack.isSameItemSameComponents(crystal, bench.getItem(i))) count += bench.getItem(i).getCount();
        }
        for (ItemStack stack : inventory.items) {
            if (ItemStack.isSameItemSameComponents(crystal, stack)) count += stack.getCount();
        }
        return count;
    }

    /**
     * Places the recipe. If it is already complete in the workbench one more of each ingredient is added, or as many as
     * possible with {@code all}, as the vanilla recipe book does.
     */
    public static void place(Player player, Container bench, IArcaneRecipe recipe, boolean all) {
        Inventory inventory = player.getInventory();
        Ingredient[] layout = layout(recipe);
        boolean complete = isComplete(layout, bench);
        if (!complete) {
            // What another recipe left goes back to the inventory. If there is no room nothing more is done.
            for (int i = 0; i < layout.length; i++) {
                ItemStack stack = bench.getItem(i);
                int keep = layout[i].test(stack) ? 1 : 0;
                if (stack.getCount() <= keep) continue;
                // add() leaves in the stack whatever did not fit.
                ItemStack moved = stack.copyWithCount(stack.getCount() - keep);
                inventory.add(moved);
                bench.setItem(i, stack.copyWithCount(keep + moved.getCount()));
                if (!moved.isEmpty()) return;
            }
            for (int slot : pickOrder(layout)) {
                if (!bench.getItem(slot).isEmpty()) continue;
                ItemStack found = find(inventory, layout[slot], null);
                if (found != null) bench.setItem(slot, found.split(1));
            }
        }
        if (all && isComplete(layout, bench) || complete && hasCrystals(recipe, bench)) {
            while (addOneOfEach(layout, bench, inventory) && all) {
                // Keep going until something runs out.
            }
        }
        placeCrystals(recipe, bench, inventory);
        inventory.setChanged();
    }

    /** Tops the crystal slots up to what the crafts laid out in the grid need. */
    private static void placeCrystals(IArcaneRecipe recipe, Container bench, Inventory inventory) {
        AspectList crystals = recipe.getCrystals();
        if (crystals == null) return;
        int crafts = 64;
        for (int i = 0; i < ArcaneCraftingInput.GRID; i++) {
            if (!bench.getItem(i).isEmpty()) crafts = Math.min(crafts, bench.getItem(i).getCount());
        }
        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
            Aspect aspect = ContainerArcaneWorkbench.CRYSTALS[i];
            int slot = ArcaneCraftingInput.GRID + i;
            ItemStack crystal = ConfigItems.crystalEssence.get().makeCrystal(aspect, 1);
            int wanted = Math.min(crystals.getAmount(aspect) * crafts, crystal.getMaxStackSize());
            ItemStack placed = bench.getItem(slot);
            if (!placed.isEmpty() && !ItemStack.isSameItemSameComponents(crystal, placed)) continue;
            int count = placed.getCount();
            for (ItemStack stack : inventory.items) {
                if (count >= wanted) break;
                if (!ItemStack.isSameItemSameComponents(crystal, stack)) continue;
                count += stack.split(wanted - count).getCount();
            }
            if (count > placed.getCount()) bench.setItem(slot, crystal.copyWithCount(count));
        }
    }

    /** Whether the grid holds this recipe, in this layout, and nothing else. */
    private static boolean isComplete(Ingredient[] layout, Container bench) {
        for (int i = 0; i < layout.length; i++) {
            ItemStack placed = bench.getItem(i);
            if (layout[i].isEmpty() ? !placed.isEmpty() : !layout[i].test(placed)) return false;
        }
        return true;
    }

    private static boolean hasCrystals(IArcaneRecipe recipe, Container bench) {
        AspectList crystals = recipe.getCrystals();
        if (crystals == null) return true;
        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
            if (bench.getItem(ArcaneCraftingInput.GRID + i).getCount() < crystals.getAmount(ContainerArcaneWorkbench.CRYSTALS[i])) return false;
        }
        return true;
    }

    /** Adds one item to every used slot, or nothing at all if one of them can not grow. */
    private static boolean addOneOfEach(Ingredient[] layout, Container bench, Inventory inventory) {
        List<ItemStack> taken = new ArrayList<>();
        boolean ok = true;
        for (int i = 0; i < layout.length && ok; i++) {
            if (layout[i].isEmpty()) continue;
            ItemStack placed = bench.getItem(i);
            ItemStack found = placed.getCount() < placed.getMaxStackSize() ? find(inventory, layout[i], placed) : null;
            if (found == null) {
                ok = false;
            } else {
                found.shrink(1);
                taken.add(found);
            }
        }
        if (!ok) {
            taken.forEach(stack -> stack.grow(1));
            return false;
        }
        for (int i = 0; i < layout.length; i++) {
            if (!layout[i].isEmpty()) bench.setItem(i, bench.getItem(i).copyWithCount(bench.getItem(i).getCount() + 1));
        }
        return true;
    }

    /** A stack of the inventory that fits the ingredient and, if given, stacks with what is already placed. */
    @Nullable
    private static ItemStack find(Inventory inventory, Ingredient ingredient, @Nullable ItemStack placed) {
        for (ItemStack stack : inventory.items) {
            if (isUsable(stack) && ingredient.test(stack) && (placed == null || ItemStack.isSameItemSameComponents(placed, stack))) return stack;
        }
        return null;
    }

    /** As in the vanilla recipe book, damaged, enchanted and renamed items are never used up. */
    private static boolean isUsable(ItemStack stack) {
        return !stack.isEmpty() && !stack.isDamaged() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME);
    }

    /** The used slots, the ones with the fewest options first, so "any planks" does not take the only greatwood. */
    private static List<Integer> pickOrder(Ingredient[] layout) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < layout.length; i++) {
            if (!layout[i].isEmpty()) order.add(i);
        }
        order.sort(Comparator.comparingInt(i -> layout[i].getItems().length));
        return order;
    }
}
