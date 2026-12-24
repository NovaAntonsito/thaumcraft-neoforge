package thaumcraft.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerTurretBasic;

/** Port of GuiTurretBasic. */
public class GuiTurretBasic extends GuiConstruct<ContainerTurretBasic> {
    public GuiTurretBasic(ContainerTurretBasic menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Thaumcraft.id("textures/gui/gui_turret_basic.png"), 68);
    }
}
