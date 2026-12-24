package thaumcraft.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import thaumcraft.common.container.ContainerConstruct;

/** What the screens of the turrets and the arcane bore share: the background and a row of hearts with its health. */
public abstract class GuiConstruct<M extends ContainerConstruct<?>> extends AbstractContainerScreen<M> {
    protected final ResourceLocation texture;
    private final int heartsX;

    protected GuiConstruct(M menu, Inventory inventory, Component title, ResourceLocation texture, int heartsX) {
        super(menu, inventory, title);
        this.texture = texture;
        this.heartsX = heartsX;
        imageWidth = 175;
        imageHeight = 232;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** drawGuiContainerForegroundLayer was empty. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int health = (int) (39.0f * (menu.construct.getHealth() / menu.construct.getMaxHealth()));
        graphics.blit(texture, leftPos + heartsX, topPos + 59, 192, 48, health, 6);
        RenderSystem.disableBlend();
    }
}
