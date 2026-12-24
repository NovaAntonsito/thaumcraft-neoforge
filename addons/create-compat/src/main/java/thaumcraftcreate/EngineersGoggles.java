package thaumcraftcreate;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.lib.utils.BaublesHelper;

public final class EngineersGoggles {
    /**
     * On the head or in a Curios slot. This looks at the items and not at GogglesItem.isWearingGoggles, which asks
     * Thaumcraft's hasGoggles, which would ask here again and never end.
     */
    public static boolean wornBy(Player player) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof GogglesItem) return true;
        for (ItemStack stack : BaublesHelper.getBaubles(player)) {
            if (stack.getItem() instanceof GogglesItem) return true;
        }
        return false;
    }

    private EngineersGoggles() {
    }
}
