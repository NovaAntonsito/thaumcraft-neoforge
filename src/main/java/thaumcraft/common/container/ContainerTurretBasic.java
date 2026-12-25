package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArrowItem;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;
import thaumcraft.common.registry.TCMenus;

/** Port of ContainerTurretBasic: the arrows of an automated crossbow. */
public class ContainerTurretBasic extends ContainerConstruct<EntityTurretCrossbow> {
    public ContainerTurretBasic(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, ContainerConstruct.<EntityTurretCrossbow>fromNetwork(playerInv, buf));
    }

    public ContainerTurretBasic(int id, Inventory playerInv, EntityTurretCrossbow turret) {
        super(TCMenus.TURRET_BASIC.get(), id, playerInv, turret, 80, stack -> stack.getItem() instanceof ArrowItem);
    }
}
