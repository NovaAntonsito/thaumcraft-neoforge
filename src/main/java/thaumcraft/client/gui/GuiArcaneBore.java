package thaumcraft.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Blocks;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerArcaneBore;
import thaumcraft.common.entities.construct.EntityArcaneBore;

/** Port of GuiArcaneBore: the pickaxe, and what it makes of the tunnel. */
public class GuiArcaneBore extends GuiConstruct<ContainerArcaneBore> {
    private int line;

    public GuiArcaneBore(ContainerArcaneBore menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Thaumcraft.id("textures/gui/gui_arcanebore.png"), 68);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        EntityArcaneBore bore = menu.construct;
        if (bore.isWornOut()) {
            graphics.blit(texture, leftPos + 80, topPos + 29, 240, 0, 16, 16);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + 124, topPos + 18, 0.0f);
        graphics.pose().scale(0.5f, 0.5f, 1.0f);
        text(graphics, Component.translatable("gui.thaumcraft.bore.width", 1 + bore.getDigRadius() * 2), 0, 0, 0xFFFFFF);
        text(graphics, Component.translatable("gui.thaumcraft.bore.depth", bore.getDigDepth()), 50, 0, 0xFFFFFF);
        text(graphics, Component.translatable("gui.thaumcraft.bore.speed", bore.getDigSpeed(Blocks.STONE.defaultBlockState())), 0, 10, 0xFFFFFF);
        int refining = bore.getRefining();
        int fortune = bore.getFortune();
        if (bore.hasSilkTouch() || refining > 0 || fortune > 0) {
            text(graphics, Component.translatable("gui.thaumcraft.bore.other"), 0, 24, 0xFFFFFF);
        }
        line = 34;
        if (refining > 0) {
            property(graphics, Component.translatable("enchantment.infusion.REFINING").append(" " + refining), 0xC0C0C0);
        }
        if (fortune > 0) {
            property(graphics, Component.translatable("enchantment.minecraft.fortune").append(" " + fortune), 0xEEC64A);
        }
        if (bore.hasSilkTouch()) {
            property(graphics, Component.translatable("enchantment.minecraft.silk_touch"), 0x8080FF);
        }
        graphics.pose().popPose();
    }

    private void property(GuiGraphics graphics, Component text, int color) {
        text(graphics, text, 4, line, color);
        line += 9;
    }

    private void text(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color);
    }
}
