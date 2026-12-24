package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.registry.TCMenus;

/** Port of ContainerArcaneBore: the pickaxe of an arcane bore. */
public class ContainerArcaneBore extends ContainerConstruct<EntityArcaneBore> {
    public ContainerArcaneBore(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, ContainerConstruct.<EntityArcaneBore>fromNetwork(playerInv, buf));
    }

    public ContainerArcaneBore(int id, Inventory playerInv, EntityArcaneBore bore) {
        super(TCMenus.ARCANE_BORE.get(), id, playerInv, bore, 80, EntityArcaneBore::isPickaxe);
    }
}
