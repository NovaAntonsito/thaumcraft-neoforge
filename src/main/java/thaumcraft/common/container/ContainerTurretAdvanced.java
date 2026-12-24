package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;
import thaumcraft.common.registry.TCMenus;

/** Port of ContainerTurretAdvanced: the arrows of an advanced automated crossbow, and what it may shoot (buttons 1-4). */
public class ContainerTurretAdvanced extends ContainerConstruct<EntityTurretCrossbowAdvanced> {
    public ContainerTurretAdvanced(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, ContainerConstruct.<EntityTurretCrossbowAdvanced>fromNetwork(playerInv, buf));
    }

    public ContainerTurretAdvanced(int id, Inventory playerInv, EntityTurretCrossbowAdvanced turret) {
        super(TCMenus.TURRET_ADVANCED.get(), id, playerInv, turret, 42, stack -> stack.getItem() instanceof ArrowItem);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        switch (id) {
            case 1 -> construct.setTargetAnimal(!construct.getTargetAnimal());
            case 2 -> construct.setTargetMob(!construct.getTargetMob());
            case 3 -> construct.setTargetPlayer(!construct.getTargetPlayer());
            case 4 -> construct.setTargetFriendly(!construct.getTargetFriendly());
            default -> {
                return super.clickMenuButton(player, id);
            }
        }
        return true;
    }
}
