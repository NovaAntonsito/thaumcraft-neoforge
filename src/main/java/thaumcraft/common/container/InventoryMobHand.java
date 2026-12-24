package thaumcraft.common.container;

import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a mob holds in its main hand, as a one slot inventory (SlotMobEquipment of the original). */
public class InventoryMobHand implements Container {
    private final Mob entity;

    public InventoryMobHand(Mob entity) {
        this.entity = entity;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return getItem(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return entity.getMainHandItem();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = getItem(0).split(amount);
        if (getItem(0).isEmpty()) {
            setItem(0, ItemStack.EMPTY);
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(0);
        setItem(0, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        entity.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return entity.isAlive() && player.canInteractWithEntity(entity, 4.0);
    }

    @Override
    public void clearContent() {
        setItem(0, ItemStack.EMPTY);
    }
}
