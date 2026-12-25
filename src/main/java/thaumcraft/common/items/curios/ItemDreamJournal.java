package thaumcraft.common.items.curios;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The dream written down after sleeping with a vis crystal, with the recipe of salis mundus. It replaces the
 * vanilla written book of the original (ConfigItems.startBook).
 */
public class ItemDreamJournal extends Item {
    public ItemDreamJournal(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        if (world.isClientSide) thaumcraft.client.ClientPacketHandlers.openDreamJournal();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), world.isClientSide);
    }
}
