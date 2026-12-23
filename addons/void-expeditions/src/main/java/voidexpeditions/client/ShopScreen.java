package voidexpeditions.client;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.api.aspects.Aspect;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.shop.Shop;

/**
 * The terminal's shop: what void shards buy on the left, and the one picked in the gate's window on the right. The
 * starting gift is the one lit on the terminal's ring. Closing it goes back to the terminal.
 */
public class ShopScreen extends GateScreen {
    private static final ResourceLocation WINDOW = VoidExpeditions.id("textures/gui/shop_ring.png");
    private static final Shop.Offer[] OFFERS = {Shop.Offer.EXTRA_LIFE, Shop.Offer.RANDOM_FOCUS, Shop.Offer.START_PERK};
    private static final int CX = 342;
    private static final int CY = 146;
    private static final int LIST_X = 14;
    private static final int LIST_Y = 40;

    private final TerminalScreen terminal;
    private Shop.Offer selected = Shop.Offer.EXTRA_LIFE;

    ShopScreen(TerminalScreen terminal) {
        super(Component.translatable("voidexpeditions.shop.title"));
        this.terminal = terminal;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(terminal);
    }

    private static Component label(Shop.Offer offer) {
        return Component.translatable(switch (offer) {
            case EXTRA_LIFE -> "voidexpeditions.shop.extra_life";
            case START_PERK -> "voidexpeditions.shop.start_perk";
            case RANDOM_FOCUS -> "voidexpeditions.shop.focus";
        });
    }

    private void icon(GuiGraphics g, Shop.Offer offer, int cx, int cy, int size) {
        switch (offer) {
            case EXTRA_LIFE -> aspect(g, Aspect.LIFE, cx, cy, size);
            case START_PERK -> aspect(g, terminal.selectedPerk().aspect(), cx, cy, size);
            case RANDOM_FOCUS -> picture(g, FOCUS, cx - size / 2, cy - size / 2, size);
        }
    }

    private int priceColor(Shop.Offer offer) {
        return shards() >= Shop.price(offer) ? WHITE : RED;
    }

    @Override
    protected void draw(GuiGraphics g) {
        button(g, 46, 10, 64, Component.literal("‹ ").append(Component.translatable("voidexpeditions.shop.back")), true, () -> {
            clack();
            onClose();
        });
        title(g, title, W / 2, 15, GOLD);
        Component have = Component.translatable("voidexpeditions.shop.have", shards());
        int w = font.width(have) + 28;
        slot(g, 466 - w, 10, w, 18, false, false);
        shard(g, 468 - w, 11, 16);
        g.drawString(font, have, 487 - w, 15, WHITE);

        drawList(g);
        drawWindow(g);
    }

    private void drawList(GuiGraphics g) {
        part(g, Part.LIST_PANEL, LIST_X, LIST_Y);
        for (int i = 0; i < OFFERS.length; i++) {
            Shop.Offer offer = OFFERS[i];
            int y = LIST_Y + 9 + i * 49;
            boolean over = area(LIST_X + 8, y, 174, 43, () -> {
                selected = offer;
                clack();
            });
            slot(g, LIST_X + 8, y, 174, 43, offer == selected, over);
            part(g, Part.DISC, LIST_X + 14, y + 6);
            icon(g, offer, LIST_X + 30, y + 22, 22);
            g.drawString(font, label(offer), LIST_X + 54, y + 10, WHITE);
            if (owned(offer)) {
                g.drawString(font, Component.translatable("voidexpeditions.shop.owned"), LIST_X + 54, y + 24, GREEN);
            } else {
                shard(g, LIST_X + 52, y + 19, 16);
                g.drawString(font, Integer.toString(Shop.price(offer)), LIST_X + 70, y + 24, priceColor(offer));
            }
        }

        int cx = LIST_X + 95;
        centered(g, Component.translatable("voidexpeditions.terminal.loadout"), cx, LIST_Y + 160, GOLD);
        for (int i = 0; i < OFFERS.length; i++) {
            int x = cx + (i - 1) * 36;
            boolean owned = owned(OFFERS[i]);
            g.setColor(1.0f, 1.0f, 1.0f, owned ? 1.0f : 0.3f);
            part(g, Part.DISC, x - 16, LIST_Y + 173);
            g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (owned) {
                icon(g, OFFERS[i], x, LIST_Y + 189, 20);
                g.drawString(font, "✔", x + 7, LIST_Y + 195, GREEN);
            }
        }
    }

    private void drawWindow(GuiGraphics g) {
        RenderSystem.enableBlend();
        g.blit(WINDOW, CX - 128, CY - 128, 256, 256, 0.0f, 0.0f, 512, 512, 512, 512);
        icon(g, selected, CX, 98, 40);
        title(g, label(selected), CX, 124, WHITE);
        Component text = switch (selected) {
            case EXTRA_LIFE -> Component.translatable("voidexpeditions.shop.extra_life.desc");
            case START_PERK -> Component.empty().append(name(terminal.selectedPerk())).append(": ").append(terminal.selectedPerk().description());
            case RANDOM_FOCUS -> Component.translatable("voidexpeditions.shop.focus.desc");
        };
        paragraph(g, text, CX, 138, 150, PALE);
        if (!owned(selected)) shardCount(g, Integer.toString(Shop.price(selected)), CX, 184, priceColor(selected));
        buyButton(g, selected, CX, 198, 84, () -> terminal.buy(selected));
        if (selected == Shop.Offer.START_PERK && !owned(selected)) {
            tooltipOver(CX - 80, 70, 160, 110, Component.translatable("voidexpeditions.shop.start_perk.change"));
        }
    }
}
