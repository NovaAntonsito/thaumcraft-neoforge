package thaumcraft.client.gui;

import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerTurretAdvanced;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;

/** Port of GuiTurretAdvanced: four switches for what the turret shoots. */
public class GuiTurretAdvanced extends GuiConstruct<ContainerTurretAdvanced> {
    public GuiTurretAdvanced(ContainerTurretAdvanced menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Thaumcraft.id("textures/gui/gui_turret_advanced.png"), 30);
    }

    @Override
    protected void init() {
        super.init();
        EntityTurretCrossbowAdvanced turret = menu.construct;
        addRenderableWidget(new ToggleButton(1, turret::getTargetAnimal));
        addRenderableWidget(new ToggleButton(2, turret::getTargetMob));
        addRenderableWidget(new ToggleButton(3, turret::getTargetPlayer));
        // The name alone reads as "friends too", and it is "friends only".
        addRenderableWidget(new ToggleButton(4, turret::getTargetFriendly)).setTooltip(Tooltip.create(Component.translatable("button.turretfocus.4.tip")));
    }

    /** Where the switches and their names are, right of the window's edge in longer languages. JEI keeps out of it. */
    public List<Rect2i> switchAreas() {
        return children().stream().filter(ToggleButton.class::isInstance).map(ToggleButton.class::cast)
                .map(b -> new Rect2i(b.getX(), b.getY(), b.getWidth(), b.getHeight())).toList();
    }

    /** GuiToggleButton: a small stud, lit when on, with its name to the right; the name can be clicked too. */
    private class ToggleButton extends Button {
        private final BooleanSupplier on;

        ToggleButton(int id, BooleanSupplier on) {
            super(leftPos + 90, topPos - 1 + id * 14, 8, 8, Component.translatable("button.turretfocus." + id),
                    b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id), DEFAULT_NARRATION);
            this.on = on;
            setWidth(12 + font.width(getMessage()));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
            graphics.blit(texture, getX(), getY(), 192, 16, 8, 8);
            if (on.getAsBoolean()) {
                graphics.blit(texture, getX(), getY(), 192, 24, 8, 8);
            }
            graphics.drawString(font, getMessage(), getX() + 12, getY(), 0xFFFFFF);
        }
    }
}
