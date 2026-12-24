package thaumcraft.common.container;

import java.util.function.Predicate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

/** What the containers of the turrets and the arcane bore share: the construct's hand and the player's inventory. */
public abstract class ContainerConstruct<T extends EntityOwnedConstruct> extends AbstractContainerMenu {
    public final T construct;
    private final InventoryMobHand hand;

    protected ContainerConstruct(MenuType<?> type, int id, Inventory playerInv, T construct, int slotX, Predicate<ItemStack> accepts) {
        super(type, id);
        this.construct = construct;
        hand = new InventoryMobHand(construct);
        addSlot(new Slot(hand, 0, slotX, 29) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return accepts.test(stack);
            }
        });
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                addSlot(new Slot(playerInv, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            addSlot(new Slot(playerInv, i, 8 + i * 18, 142));
        }
    }

    /** Client side: the construct comes from the open packet. */
    @SuppressWarnings("unchecked")
    protected static <T extends EntityOwnedConstruct> T fromNetwork(Inventory playerInv, RegistryFriendlyByteBuf buf) {
        return (T) playerInv.player.level().getEntity(buf.readVarInt());
    }

    /** Always true in the original, which let the window stay open on a construct already picked up. */
    @Override
    public boolean stillValid(Player player) {
        return hand.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
