package voidexpeditions.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.lib.SoundsTC;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.perk.Perk;
import voidexpeditions.registry.VEAttachments;
import voidexpeditions.registry.VEItems;
import voidexpeditions.run.RunState;
import voidexpeditions.shop.Shop;

/**
 * The look shared by the void gate's screens: obsidian, brass and the horizon. They are laid out on a canvas of
 * {@link #W} x {@link #H}, centred in the window and shrunk when it does not fit. Whatever can be clicked is declared
 * with {@link #area} while drawing. The textures come from tools/gen_gate_gui.py, at twice the size they are drawn.
 */
public abstract class GateScreen extends Screen {
    protected static final int W = 480;
    protected static final int H = 270;
    protected static final int GOLD = 0xFFD070;
    protected static final int CREAM = 0xFFE2C0;
    protected static final int WHITE = 0xFFFFFF;
    protected static final int PALE = 0xD9C6F5;
    protected static final int DIM = 0x9C8FBE;
    protected static final int GREEN = 0x7BE07B;
    protected static final int RED = 0xE06050;
    private static final int RIM = 0xFF5B3F86;
    private static final int BRASS = 0xFFC9962F;
    private static final int DARK = 0xDC140A1E;
    private static final int VIOLET = 0xFF4A1F78;

    private static final ResourceLocation PARTS = VoidExpeditions.id("textures/gui/gate_parts.png");
    private static final ResourceLocation HUD = Thaumcraft.id("textures/gui/hud.png");
    private static final ResourceLocation SHARD = Thaumcraft.id("textures/items/nugget_void.png");
    protected static final ResourceLocation FOCUS = Thaumcraft.id("textures/items/focus_3.png");

    /** A piece of gate_parts.png, in the pixels it is drawn with. */
    protected enum Part {
        SIDE_PANEL(0, 0, 102, 238), LIST_PANEL(102, 0, 190, 214), PLAQUE(292, 0, 136, 74), LIT_SEGMENT(292, 74, 64, 48),
        PORTAL(356, 74, 84, 84), DISC(292, 122, 32, 32), GLOW(292, 158, 64, 64);

        final int u;
        final int v;
        final int w;
        final int h;

        Part(int u, int v, int w, int h) {
            this.u = u;
            this.v = v;
            this.w = w;
            this.h = h;
        }
    }

    protected interface Shape {
        boolean contains(double x, double y);
    }

    private record Area(Shape shape, Runnable click) {
    }

    private final List<Area> areas = new ArrayList<>();
    private double mouseX;
    private double mouseY;
    @Nullable
    private Component tooltip;

    protected GateScreen(Component title) {
        super(title);
    }

    /** Draws the screen on the canvas. */
    protected abstract void draw(GuiGraphics g);

    private float scale() {
        return Math.min(1.0f, Math.min(width / 472.0f, height / 262.0f));
    }

    private double canvasX(double x) {
        return (x - width / 2.0) / scale() + W / 2.0;
    }

    private double canvasY(double y) {
        return (y - height / 2.0) / scale() + H / 2.0;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        g.fill(0, 0, width, height, 0xA0080310);
        mouseX = canvasX(mx);
        mouseY = canvasY(my);
        tooltip = null;
        areas.clear();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(width / 2, height / 2, 0.0f);
        pose.scale(scale(), scale(), 1.0f);
        pose.translate(-W / 2, -H / 2, 0.0f);
        draw(g);
        pose.popPose();
        if (tooltip != null) g.renderTooltip(font, font.split(tooltip, 200), mx, my);
    }

    /** Declares something clickable; true while the mouse is over it. */
    protected boolean area(Shape shape, Runnable click) {
        areas.add(new Area(shape, click));
        return shape.contains(mouseX, mouseY);
    }

    protected boolean area(int x, int y, int w, int h, Runnable click) {
        return area(box(x, y, w, h), click);
    }

    protected static Shape box(int x, int y, int w, int h) {
        return (mx, my) -> mx >= x && mx < x + w && my >= y && my < y + h;
    }

    protected void tooltipOver(int x, int y, int w, int h, Component text) {
        if (box(x, y, w, h).contains(mouseX, mouseY)) tooltip = text;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Area a : areas) {
                if (a.shape.contains(canvasX(mx), canvasY(my))) {
                    a.click.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    protected void clack() {
        if (minecraft.player != null) minecraft.player.playSound(SoundsTC.CLACK.get(), 0.4f, 1.0f);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // The player

    protected RunState run() {
        return minecraft.player.getData(VEAttachments.RUN);
    }

    protected int shards() {
        return minecraft.player.getInventory().countItem(VEItems.VOID_SHARD.get());
    }

    protected boolean owned(Shop.Offer offer) {
        RunState run = run();
        return switch (offer) {
            case EXTRA_LIFE -> run.nextExtraLife;
            case START_PERK -> !run.nextStartPerk.isEmpty();
            case RANDOM_FOCUS -> run.focusBought;
        };
    }

    // Drawing

    protected void part(GuiGraphics g, Part p, int x, int y) {
        RenderSystem.enableBlend();
        g.blit(PARTS, x, y, p.w, p.h, p.u * 2, p.v * 2, p.w * 2, p.h * 2, 1024, 512);
    }

    /** A glow of radius {@code r} around a point. */
    protected void glow(GuiGraphics g, int x, int y, int r) {
        RenderSystem.enableBlend();
        g.blit(PARTS, x - r, y - r, r * 2, r * 2, Part.GLOW.u * 2, Part.GLOW.v * 2, 128, 128, 1024, 512);
    }

    /** A whole square texture. */
    protected void picture(GuiGraphics g, ResourceLocation texture, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(texture, x, y, size, size, 0.0f, 0.0f, 1, 1, 1, 1);
    }

    /** The brass ring of Thaumcraft's caster HUD around a piece of the horizon, 96 across. */
    protected void medallion(GuiGraphics g, int cx, int cy) {
        part(g, Part.PORTAL, cx - 42, cy - 42);
        g.blit(HUD, cx - 48, cy - 48, 96, 96, 8.0f, 8.0f, 48, 48, 256, 256);
    }

    /** An aspect's symbol, the dark ones lightened to show on obsidian. */
    protected void aspect(GuiGraphics g, Aspect aspect, int cx, int cy, int size) {
        int c = aspect.getColor();
        int r = c >> 16 & 255;
        int gr = c >> 8 & 255;
        int b = c & 255;
        float k = Math.max(1.0f, 176.0f / Math.max(1, Math.max(r, Math.max(gr, b)))) / 255.0f;
        g.setColor(r * k, gr * k, b * k, 1.0f);
        picture(g, aspect.getImage(), cx - size / 2, cy - size / 2, size);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    protected void shard(GuiGraphics g, int x, int y, int size) {
        // Void metal is nearly black, as is everything behind it.
        g.setColor(1.8f, 1.8f, 1.8f, 1.0f);
        picture(g, SHARD, x, y, size);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    /** A shard and a number, together centred on {@code cx}. */
    protected void shardCount(GuiGraphics g, String text, int cx, int y, int color) {
        int x = cx - (18 + font.width(text)) / 2;
        shard(g, x, y - 5, 16);
        g.drawString(font, text, x + 18, y, color);
    }

    protected void centered(GuiGraphics g, Component text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color);
    }

    protected void title(GuiGraphics g, Component text, int cx, int y, int color) {
        centered(g, text.copy().withStyle(ChatFormatting.BOLD), cx, y, color);
    }

    protected void paragraph(GuiGraphics g, Component text, int cx, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(text, w)) {
            g.drawString(font, line, cx - font.width(line) / 2, y, color);
            y += 10;
        }
    }

    protected void slot(GuiGraphics g, int x, int y, int w, int h, boolean selected, boolean hovered) {
        g.fill(x, y, x + w, y + h, selected ? VIOLET : DARK);
        g.renderOutline(x, y, w, h, selected ? 0xFF000000 | GOLD : hovered ? BRASS : RIM);
    }

    protected void button(GuiGraphics g, int cx, int y, int w, Component label, boolean enabled, Runnable click) {
        int x = cx - w / 2;
        boolean over = enabled && area(x, y, w, 18, click);
        g.fill(x, y, x + w, y + 18, enabled ? over ? VIOLET : 0xFF3A1A5C : DARK);
        g.renderOutline(x, y, w, 18, !enabled ? RIM : over ? 0xFF000000 | GOLD : BRASS);
        centered(g, label, cx, y + 5, enabled ? CREAM : DIM);
    }

    /** The button of an offer: buys it, or says why it cannot be bought. */
    protected void buyButton(GuiGraphics g, Shop.Offer offer, int cx, int y, int w, Runnable buy) {
        int missing = Shop.price(offer) - shards();
        if (owned(offer)) {
            centered(g, Component.translatable("voidexpeditions.shop.owned"), cx, y + 5, GREEN);
        } else if (run().active) {
            button(g, cx, y, w, Component.translatable("voidexpeditions.shop.closed"), false, buy);
            tooltipOver(cx - w / 2, y, w, 18, Component.translatable("voidexpeditions.shop.during_run"));
        } else if (missing > 0) {
            button(g, cx, y, w, Component.translatable("voidexpeditions.shop.missing", missing), false, buy);
        } else {
            button(g, cx, y, w, Component.translatable("voidexpeditions.shop.buy"), true, buy);
        }
    }

    /** A perk category's colour on obsidian. */
    protected static int light(Perk.Category c) {
        return switch (c) {
            case PLAYER -> 0x7BE07B;
            case CASTER -> 0x7FD4F5;
            case AURA -> 0xF08BEA;
            case WARP -> 0xB58CFF;
            case UTILITY -> 0xFFC75A;
            case CURSED -> 0xFF6B5E;
        };
    }

    protected static Component name(Perk perk) {
        return Component.translatable("voidexpeditions.perk." + perk.id());
    }
}
