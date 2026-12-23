package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.PlayerAspects;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.misc.PacketAspectCombinationToServer;
import thaumcraft.common.lib.network.misc.PacketAspectPlaceToServer;
import thaumcraft.common.lib.network.misc.PacketCopyPlayerNoteToServer;
import thaumcraft.common.lib.network.misc.PacketPointExchangeToServer;
import thaumcraft.common.lib.research.PointExchange;
import thaumcraft.common.lib.research.ResearchNoteData;
import thaumcraft.common.lib.research.ResearchNoteManager;
import thaumcraft.common.lib.utils.HexUtils;
import thaumcraft.common.tiles.crafting.TileResearchTable;

/**
 * The TC4 research table screen (the minigame rules are those of TC4 Research Port: Reborn), laid out as an open book
 * with up to four bookmarks:
 * <ul>
 * <li>Note: the player's aspects and the two slots to combine them on the left page, the note's hex grid on the right.</li>
 * <li>Shop: a catalogue of the known compounds, and the recipe of the chosen one with a seal to combine it.</li>
 * <li>Backpack: the player's inventory in place of the aspects, to put the tools and the note on the table.</li>
 * <li>Point exchange: the offers for spare points in place of the aspects, once its research is complete.</li>
 * </ul>
 * Drag an aspect onto an empty cell to write it, click a written one to erase it. The note is solved when every
 * aspect on its rim is linked through a chain of related aspects.
 * <p>
 * The book is larger than the smallest GUI sizes, so there it is drawn scaled down: mouse positions are converted to
 * the book's own scale before use.
 */
public class GuiResearchTable extends AbstractContainerScreen<ContainerResearchTable> {
    private enum Tab { NOTE, SHOP, BACKPACK, EXCHANGE }

    private static final ResourceLocation TEX = Thaumcraft.id("textures/gui/guiresearchtable2.png");
    private static final ResourceLocation BOOK = Thaumcraft.id("textures/gui/gui_researchbook.png");
    /** Drawn at half size: two texels per GUI pixel, like the aspect icons. */
    private static final ResourceLocation PARTS = Thaumcraft.id("textures/gui/gui_researchtable_book.png");
    private static final ResourceLocation SCRIPT = Thaumcraft.id("textures/misc/script.png");
    private static final ResourceLocation BACK = Thaumcraft.id("textures/aspects/_back.png");
    private static final ResourceLocation UNKNOWN = Thaumcraft.id("textures/aspects/_unknown.png");

    private static final ResourceLocation WARP = Thaumcraft.id("textures/research/r_warp.png");

    private static final int INK = 0x3A2410;
    private static final int INK_LIGHT = 0x8A6A40;
    private static final int INK_RED = 0x8A3020;
    private static final int HEX_SIZE = 10;
    private static final int BOOK_WIDTH = 428;
    /** The left page: its margin and the width of its text. */
    private static final int LEFT = 26;
    private static final int PAGE_WIDTH = 172;
    /** The middle of the right page, and of the hex grid on it. */
    private static final int RIGHT_X = 316;
    private static final int GRID_Y = 126;
    private static final int TAB_X = BOOK_WIDTH - 6;
    private static final int TAB_Y = 28;
    private static final int COMPOUND_COLUMNS = 9;
    private static final int COMPOUND_ROWS = 4;
    private static final int COMBINE_Y = 180;
    private static final int COMBINE_X1 = LEFT + 20;
    private static final int COMBINE_X2 = LEFT + 68;
    private static final int COMBINE_SEAL_X = LEFT + 136;
    private static final int SHOP_ROWS = 8;
    private static final int SHOP_SEAL_Y = 205;
    private static final int OFFER_Y = 52;
    private static final int OFFER_HEIGHT = 34;

    private final boolean researchMastery;
    private final boolean researchDupe;
    private final boolean pointExchange;
    private final TileResearchTable tileEntity;
    private final Player player;
    private Tab tab = Tab.NOTE;
    private float fit = 1.0f;
    private long butcount2;
    /** First row of compounds shown on the note tab. */
    private int row;
    private int shopPage;
    @Nullable
    private Aspect shopAspect;
    private boolean dragging;
    @Nullable
    private Aspect draggedAspect;
    @Nullable
    public Aspect select1;
    @Nullable
    public Aspect select2;
    private final Map<String, Rune> runes = new HashMap<>();
    private long lastRuneCheck;
    private final Map<String, HexUtils.Hex[]> lines = new HashMap<>();
    private final List<String> checked = new ArrayList<>();
    private final List<String> highlight = new ArrayList<>();
    /** Source aspects in all, and in the largest linked group. */
    private int sources;
    private int linked;

    /** An aspect of the left page and where its 16px icon is, relative to the book. */
    private record Spot(Aspect aspect, int x, int y) {
    }

    public GuiResearchTable(ContainerResearchTable menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        tileEntity = menu.tileEntity;
        player = inventory.player;
        imageWidth = BOOK_WIDTH + 18;
        imageHeight = 250;
        researchMastery = ThaumcraftCapabilities.getKnowledge(player).isResearchComplete("RESEARCHMASTERY");
        researchDupe = ThaumcraftCapabilities.getKnowledge(player).isResearchComplete("RESEARCHDUPE");
        pointExchange = ThaumcraftCapabilities.getKnowledge(player).isResearchComplete(PointExchange.RESEARCH);
        // With nothing to work on yet, start where the tools and the note can be put in.
        setTab(tileEntity.getItem(0).isEmpty() || tileEntity.getItem(1).isEmpty() ? Tab.BACKPACK : Tab.NOTE);
    }

    @Override
    protected void init() {
        super.init();
        fit = Math.min(1.0f, Math.min(width / (float) (imageWidth + 4), height / (float) (imageHeight + 4)));
        leftPos = (int) ((width / fit - imageWidth) / 2);
        topPos = (int) ((height / fit - imageHeight) / 2);
    }

    private void setTab(Tab tab) {
        this.tab = tab;
        menu.showTable = tab != Tab.SHOP;
        menu.showInventory = tab == Tab.BACKPACK;
    }

    /** The bookmarks the player has: the point exchange is there only once researched. */
    private List<Tab> tabs() {
        return pointExchange ? List.of(Tab.values()) : List.of(Tab.NOTE, Tab.SHOP, Tab.BACKPACK);
    }

    private PlayerAspects aspects() {
        return ThaumcraftCapabilities.getAspects(player);
    }

    @Nullable
    private ResearchNoteData note() {
        return tileEntity.note;
    }

    /** Points the player can spend here: their own and those the table gives. */
    private int available(Aspect aspect) {
        return aspects().aspectCount(aspect) + tileEntity.bonusAspects.getAmount(aspect);
    }

    private List<Aspect> compounds() {
        List<Aspect> out = new ArrayList<>();
        for (Aspect aspect : Aspect.aspects.values()) {
            if (!aspect.isPrimal() && aspects().isKnowAspect(aspect)) out.add(aspect);
        }
        return out;
    }

    private int lastRow() {
        return Math.max(0, Mth.positiveCeilDiv(compounds().size(), COMPOUND_COLUMNS) - COMPOUND_ROWS);
    }

    private int lastShopPage() {
        return Math.max(0, Mth.positiveCeilDiv(compounds().size(), SHOP_ROWS) - 1);
    }

    /** The aspects listed on the note tab: the primals on their own row, the compounds under them. */
    private List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        int i = 0;
        for (Aspect aspect : PlayerAspects.PRIMAL_ASPECTS) {
            if (aspects().isKnowAspect(aspect)) out.add(new Spot(aspect, LEFT + 4 + i * 29, 45));
            ++i;
        }
        List<Aspect> compounds = compounds();
        row = Math.min(row, lastRow());
        for (i = row * COMPOUND_COLUMNS; i < Math.min(compounds.size(), (row + COMPOUND_ROWS) * COMPOUND_COLUMNS); ++i) {
            out.add(new Spot(compounds.get(i), LEFT + 2 + i % COMPOUND_COLUMNS * 19, 75 + (i / COMPOUND_COLUMNS - row) * 19));
        }
        return out;
    }

    // --- Drawing ---

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        int mx = (int) (mouseX / fit);
        int my = (int) (mouseY / fit);
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1);
        super.render(g, mx, my, partialTicks);
        ResearchNoteData note = note();
        if (note != null && canCopy(note) && overCopy(mx, my)) drawCopyCost(g, note);
        if (dragging && draggedAspect != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            drawOrb(g, mx - 8, my - 8, draggedAspect.getColor());
            drawIcon(g, draggedAspect, mx - 8, my - 8, 16, 1);
            g.pose().popPose();
        }
        g.pose().popPose();
        // Tooltips keep their normal size.
        Aspect hovered = dragging ? null : aspectAt(mx, my);
        if (hovered != null) drawAspectTooltip(g, hovered, mouseX, mouseY);
        ItemStack tools = tileEntity.getItem(0);
        if (note != null && tab == Tab.NOTE && (tools.isEmpty() || tools.getDamageValue() >= tools.getMaxDamage())) {
            String l0 = I18n.get("tile.researchtable.noink.0");
            String l1 = I18n.get("tile.researchtable.noink.1");
            int sx = Math.max(font.width(l0), font.width(l1)) / 2;
            UtilsFX.drawCustomTooltip(g, font, List.of(l0, l1), (int) ((leftPos + RIGHT_X) * fit) - sx - 10, (int) ((topPos + GRID_Y) * fit), 11);
        }
        for (Tab t : tabs()) {
            if (overTab(t, mx, my)) g.renderTooltip(font, Component.translatable("tc.researchtable.tab." + t.name().toLowerCase(Locale.ROOT)), mouseX, mouseY);
        }
        PointExchange.Offer offer = tab == Tab.EXCHANGE ? offerAt(mx, my) : null;
        if (offer != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable(offer.key()));
            lines.add(Component.translatable(offer.key() + ".desc").withStyle(ChatFormatting.GRAY));
            if (offer.daily) lines.add(Component.translatable("tc.exchange.daily").withStyle(ChatFormatting.DARK_PURPLE));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
        renderTooltip(g, mouseX, mouseY);
    }

    /** The dark veil covers the whole screen, not just the scaled part. */
    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().scale(1 / fit, 1 / fit, 1);
        super.renderTransparentBackground(g);
        g.pose().popPose();
    }

    /** The pages draw their own titles. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mx, int my) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        tileEntity.gatherResults();
        int x = leftPos;
        int y = topPos;
        for (Tab t : tabs()) {
            boolean open = t == tab;
            int ty = y + TAB_Y + t.ordinal() * 26;
            part(g, x + TAB_X, ty, open ? 24 : 18, 20, open ? 0 : 52, 96);
            int ix = x + BOOK_WIDTH + (open ? 0 : -4);
            if (t == Tab.SHOP) {
                drawIcon(g, Aspect.DESIRE, ix, ty + 2, 16, 1);
            } else {
                g.renderItem(new ItemStack(switch (t) {
                    case NOTE -> ConfigItems.researchNote.get();
                    case EXCHANGE -> ConfigItems.cartographicNote.get();
                    default -> Items.CHEST;
                }), ix, ty + 2);
            }
        }
        RenderSystem.enableBlend();
        UtilsFX.quad(g, BOOK, x, y, x + BOOK_WIDTH, y + imageHeight, 10 / 512f, 502 / 512f, 1 / 512f, 356 / 512f);
        switch (tab) {
            case NOTE -> drawAspectPage(g, x, y);
            case SHOP -> drawShop(g, x, y);
            case BACKPACK -> drawBackpackPage(g, x, y);
            case EXCHANGE -> drawExchangePage(g, x, y, mx, my);
        }
        if (tab != Tab.SHOP) {
            drawTableSlots(g, x, y);
            drawSheet(g, x, y, mx, my);
        }
        RenderSystem.defaultBlendFunc();
        g.setColor(1, 1, 1, 1);
    }

    /** A piece of the book's own texture, at two texels per pixel. */
    private static void part(GuiGraphics g, float x, float y, float w, float h, int u, int v) {
        UtilsFX.quad(g, PARTS, x, y, x + w, y + h, u / 256f, (u + w * 2) / 256f, v / 256f, (v + h * 2) / 256f);
    }

    private static void seal(GuiGraphics g, int cx, int cy, int r, boolean active) {
        if (!active) g.setColor(0.6f, 0.55f, 0.55f, 0.6f);
        UtilsFX.quad(g, PARTS, cx - r, cy - r, cx + r, cy + r, 0, 108 / 256f, 140 / 256f, 248 / 256f);
        g.setColor(1, 1, 1, 1);
    }

    private static void rule(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 1, 0x806A4A20);
        part(g, x + w / 2 - 3, y - 2, 6.5f, 5.5f, 96, 98);
    }

    private void centered(GuiGraphics g, String text, int x, int y, int color) {
        String cut = font.plainSubstrByWidth(text, PAGE_WIDTH);
        g.drawString(font, cut, x - font.width(cut) / 2, y, color, false);
    }

    /** An aspect's icon in its color. Dark aspects are lightened so they show on the dark medallions. */
    private static void drawIcon(GuiGraphics g, Aspect aspect, float x, float y, float size, float alpha) {
        int c = aspect.getColor();
        int red = (c >> 16) & 0xFF;
        int green = (c >> 8) & 0xFF;
        int blue = c & 0xFF;
        int lift = red + green + blue < 270 ? 70 : 0;
        g.setColor(Math.min(255, red + lift) / 255f, Math.min(255, green + lift) / 255f, Math.min(255, blue + lift) / 255f, alpha);
        UtilsFX.quad(g, aspect.getImage(), x, y, x + size, y + size, 0, 1, 0, 1);
        g.setColor(1, 1, 1, 1);
    }

    /** An aspect of the list: medallion, icon, the points the player has, and the sparkle of the table's bonus. */
    private void drawListed(GuiGraphics g, Aspect aspect, int x, int y) {
        int amount = aspects().aspectCount(aspect);
        int bonus = tileEntity.bonusAspects.getAmount(aspect);
        part(g, x - 2, y - 2, 20, 20, 0, 0);
        drawIcon(g, aspect, x, y, 16, amount + bonus > 0 ? 1 : 0.35f);
        String text = String.valueOf(amount);
        // Three digits and more would cover the icon.
        float scale = amount < 100 ? 1 : 0.5f;
        g.pose().pushPose();
        g.pose().translate(x + 18 - font.width(text) * scale, y + 18 - 8 * scale, 1);
        g.pose().scale(scale, scale, 1);
        for (int i = -1; i <= 1; i += 2) {
            g.drawString(font, text, i, 0, 0x101010, false);
            g.drawString(font, text, 0, i, 0x101010, false);
        }
        g.drawString(font, text, 0, 0, amount > 0 ? 0xFFFFFF : 0xB08080, false);
        g.pose().popPose();
        if (bonus > 0) UtilsFX.drawTag(g, x, y, aspect, 0, bonus, 0, false);
    }

    /** Note tab, left page: the aspects and the combination. */
    private void drawAspectPage(GuiGraphics g, int x, int y) {
        g.drawString(font, I18n.get("tc.researchtable.aspects"), x + LEFT, y + 16, INK, false);
        int known = 0;
        for (Aspect aspect : Aspect.aspects.values()) if (aspects().isKnowAspect(aspect)) ++known;
        String count = known + "/" + Aspect.aspects.size();
        g.drawString(font, count, x + LEFT + PAGE_WIDTH - font.width(count), y + 16, INK_LIGHT, false);
        rule(g, x + LEFT, y + 28, PAGE_WIDTH);
        g.drawString(font, I18n.get("tc.researchtable.primal"), x + LEFT, y + 33, INK_RED, false);
        g.drawString(font, I18n.get("tc.researchtable.compound"), x + LEFT, y + 64, INK_RED, false);
        for (Spot spot : spots()) drawListed(g, spot.aspect, x + spot.x, y + spot.y);
        if (row > 0) part(g, x + LEFT + PAGE_WIDTH - 24, y + 64, 8.5f, 7.5f, 112, 96);
        if (row < lastRow()) part(g, x + LEFT + PAGE_WIDTH - 10, y + 64, 8.5f, 7.5f, 136, 96);

        rule(g, x + LEFT, y + 153, PAGE_WIDTH);
        g.drawString(font, I18n.get("tc.researchtable.combine"), x + LEFT, y + 157, INK_RED, false);
        if (select1 != null && available(select1) <= 0) select1 = null;
        if (select2 != null && available(select2) <= 0) select2 = null;
        int cy = y + COMBINE_Y;
        part(g, x + COMBINE_X1 - 12, cy - 12, 24, 24, 40, 0);
        part(g, x + COMBINE_X2 - 12, cy - 12, 24, 24, 40, 0);
        if (select1 != null) drawIcon(g, select1, x + COMBINE_X1 - 8, cy - 8, 16, 1);
        if (select2 != null) drawIcon(g, select2, x + COMBINE_X2 - 8, cy - 8, 16, 1);
        centered(g, "+", x + (COMBINE_X1 + COMBINE_X2) / 2 + 1, cy - 4, INK);
        g.fill(x + COMBINE_X2 + 16, cy, x + COMBINE_SEAL_X - 28, cy + 1, 0xFF6A4A20);
        part(g, x + COMBINE_SEAL_X - 28, cy - 2.5f, 5.5f, 6.5f, 160, 96);
        boolean ready = select1 != null && select2 != null;
        seal(g, x + COMBINE_SEAL_X, cy, 20, ready && butcount2 < System.nanoTime());
        if (ready) {
            // Only a result the player already knows is shown: finding the others is part of the game.
            Aspect result = Aspect.getCombinationResult(select1, select2);
            if (result != null && aspects().isKnowAspect(result)) {
                drawIcon(g, result, x + COMBINE_SEAL_X - 8, cy - 8, 16, 1);
            } else {
                UtilsFX.drawTexturedQuadFull(g, UNKNOWN, x + COMBINE_SEAL_X - 8, cy - 8);
            }
        }
    }

    /** Backpack tab, left page: frames for the inventory slots. */
    private void drawBackpackPage(GuiGraphics g, int x, int y) {
        g.drawString(font, I18n.get("tc.researchtable.tab.backpack"), x + LEFT, y + 16, INK, false);
        rule(g, x + LEFT, y + 28, PAGE_WIDTH);
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()) part(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 200, 96);
        }
        int ty = y + 146;
        for (var line : font.split(Component.translatable("tc.researchtable.backpack.hint"), PAGE_WIDTH)) {
            g.drawString(font, line, x + LEFT, ty, INK_LIGHT, false);
            ty += 10;
        }
    }

    /** Point exchange tab (dream branch), left page: the spare points and what they buy. */
    private void drawExchangePage(GuiGraphics g, int x, int y, int mx, int my) {
        int spare = PointExchange.surplus(aspects());
        g.drawString(font, I18n.get("tc.exchange.title"), x + LEFT, y + 16, INK, false);
        rule(g, x + LEFT, y + 28, PAGE_WIDTH);
        g.drawString(font, I18n.get("tc.exchange.spare", spare), x + LEFT, y + 36, INK_RED, false);
        PointExchange.Offer over = offerAt(mx, my);
        for (PointExchange.Offer offer : PointExchange.Offer.values()) {
            int ry = y + OFFER_Y + offer.ordinal() * OFFER_HEIGHT;
            if (offer == over) g.fill(x + LEFT - 3, ry, x + LEFT + PAGE_WIDTH + 3, ry + OFFER_HEIGHT - 4, 0x70D9AD58);
            int ix = x + LEFT + 4;
            int iy = ry + 7;
            switch (offer) {
                case INK -> g.renderItem(new ItemStack(ConfigItems.scribingTools.get()), ix, iy);
                case CALM -> UtilsFX.quad(g, WARP, ix, iy, ix + 16, iy + 16, 0, 1, 0, 1);
                case RARE -> UtilsFX.drawTexturedQuadFull(g, UNKNOWN, ix, iy);
                case CARTOGRAPHY -> g.renderItem(new ItemStack(ConfigItems.cartographicNote.get()), ix, iy);
            }
            g.drawString(font, font.plainSubstrByWidth(I18n.get(offer.key()), PAGE_WIDTH - 28), x + LEFT + 28, ry + 6, INK, false);
            g.drawString(font, I18n.get("tc.exchange.cost", offer.cost), x + LEFT + 28, ry + 17, spare >= offer.cost ? INK_LIGHT : INK_RED, false);
        }
    }

    @Nullable
    private PointExchange.Offer offerAt(int mx, int my) {
        for (PointExchange.Offer offer : PointExchange.Offer.values()) {
            if (inside(mx, my, leftPos + LEFT - 3, topPos + OFFER_Y + offer.ordinal() * OFFER_HEIGHT, PAGE_WIDTH + 6, OFFER_HEIGHT - 4)) return offer;
        }
        return null;
    }

    /** The scribing tools and the note, with the ink left. */
    private void drawTableSlots(GuiGraphics g, int x, int y) {
        for (int i = 0; i < 2; ++i) {
            Slot slot = menu.slots.get(i);
            part(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 200, 96);
        }
        ItemStack tools = tileEntity.getItem(0);
        int max = tools.getMaxDamage();
        int left = max - tools.getDamageValue();
        int ix = x + LEFT + 46;
        int iw = PAGE_WIDTH - 46;
        g.drawString(font, I18n.get("tc.researchtable.ink", left, max), ix, y + 207, INK, false);
        g.fill(ix, y + 218, ix + iw, y + 223, 0xFFB1833A);
        g.fill(ix + 1, y + 219, ix + iw - 1, y + 222, 0xFF0C0806);
        if (max > 0) {
            int filled = (iw - 2) * left / max;
            g.fill(ix + 1, y + 219, ix + 1 + filled, y + 222, 0xFF3C3F9C);
            g.fill(ix + 1, y + 219, ix + 1 + filled, y + 220, 0xFF8C90F0);
        }
    }

    /** Shop tab: the catalogue on the left, the chosen compound's recipe on the right. */
    private void drawShop(GuiGraphics g, int x, int y) {
        List<Aspect> compounds = compounds();
        shopPage = Math.min(shopPage, lastShopPage());
        g.drawString(font, I18n.get("tc.researchtable.catalogue"), x + LEFT, y + 16, INK, false);
        rule(g, x + LEFT, y + 28, PAGE_WIDTH);
        centered(g, I18n.get("tc.researchtable.recipe"), x + RIGHT_X, y + 16, INK);
        rule(g, x + RIGHT_X - PAGE_WIDTH / 2, y + 28, PAGE_WIDTH);
        if (compounds.isEmpty()) {
            int ty = y + 38;
            for (var line : font.split(Component.translatable("tc.researchtable.catalogue.empty"), PAGE_WIDTH)) {
                g.drawString(font, line, x + LEFT, ty, INK_LIGHT, false);
                ty += 10;
            }
            return;
        }
        if (shopAspect == null) shopAspect = compounds.get(0);
        for (int i = 0; i < SHOP_ROWS && shopPage * SHOP_ROWS + i < compounds.size(); ++i) {
            Aspect aspect = compounds.get(shopPage * SHOP_ROWS + i);
            int ry = y + 34 + i * 22;
            if (aspect == shopAspect) {
                g.fill(x + LEFT - 3, ry - 1, x + LEFT + PAGE_WIDTH + 3, ry + 20, 0x70D9AD58);
                g.renderOutline(x + LEFT - 3, ry - 1, PAGE_WIDTH + 6, 21, 0xFF000000 | INK_RED);
            } else if (i < SHOP_ROWS - 1) {
                g.fill(x + LEFT, ry + 20, x + LEFT + PAGE_WIDTH, ry + 21, 0x306A4A20);
            }
            part(g, x + LEFT, ry, 20, 20, 0, 0);
            drawIcon(g, aspect, x + LEFT + 2, ry + 2, 16, 1);
            g.drawString(font, font.plainSubstrByWidth(aspect.getDisplayName().getString(), 92), x + LEFT + 24, ry + 1, INK, false);
            g.drawString(font, I18n.get("tc.researchtable.have", available(aspect)), x + LEFT + 24, ry + 11, INK_LIGHT, false);
            for (int c = 0; c < 2; ++c) {
                Aspect component = aspect.getComponents()[c];
                int cx = x + LEFT + PAGE_WIDTH - 50 + c * 28;
                part(g, cx, ry, 20, 20, 0, 0);
                if (aspects().isKnowAspect(component)) {
                    drawIcon(g, component, cx + 2, ry + 2, 16, available(component) > 0 ? 1 : 0.35f);
                } else {
                    UtilsFX.drawTexturedQuadFull(g, UNKNOWN, cx + 2, ry + 2);
                }
            }
            centered(g, "+", x + LEFT + PAGE_WIDTH - 25, ry + 6, INK);
        }
        if (lastShopPage() > 0) {
            int cx = x + LEFT + PAGE_WIDTH / 2;
            centered(g, I18n.get("tc.researchtable.page", shopPage + 1, lastShopPage() + 1), cx, y + 220, INK_LIGHT);
            if (shopPage > 0) part(g, cx - 40, y + 220, 8.5f, 7.5f, 112, 96);
            if (shopPage < lastShopPage()) part(g, cx + 32, y + 220, 8.5f, 7.5f, 136, 96);
        }

        int cx = x + RIGHT_X;
        part(g, cx - 21, y + 39, 42, 42, 88, 0);
        drawIcon(g, shopAspect, cx - 16, y + 44, 32, 1);
        centered(g, shopAspect.getDisplayName().getString(), cx, y + 85, INK);
        int brass = 0xFFB1833A;
        part(g, cx - 3, y + 95, 6.5f, 4.5f, 180, 97);
        g.fill(cx, y + 99, cx + 1, y + 105, brass);
        g.fill(cx - 32, y + 104, cx + 33, y + 105, brass);
        for (int c = 0; c < 2; ++c) {
            Aspect component = shopAspect.getComponents()[c];
            int ax = cx + (c == 0 ? -32 : 32);
            g.fill(ax, y + 105, ax + 1, y + 112, brass);
            part(g, ax - 12, y + 112, 24, 24, 40, 0);
            boolean known = aspects().isKnowAspect(component);
            if (known) {
                drawIcon(g, component, ax - 8, y + 116, 16, available(component) > 0 ? 1 : 0.35f);
            } else {
                UtilsFX.drawTexturedQuadFull(g, UNKNOWN, ax - 8, y + 116);
            }
            // Centered a little outwards so long names do not meet.
            int tx = ax + (c == 0 ? -6 : 6);
            centered(g, known ? component.getDisplayName().getString() : "?", tx, y + 140, INK);
            centered(g, I18n.get("tc.researchtable.have", available(component)), tx, y + 150, available(component) > 0 ? INK_LIGHT : INK_RED);
        }
        centered(g, "+", cx + 1, y + 120, INK);
        centered(g, I18n.get("tc.researchtable.gain"), cx, y + 166, INK);
        seal(g, cx, y + SHOP_SEAL_Y, 27, canCombine(shopAspect) && butcount2 < System.nanoTime());
        String label = I18n.get("tc.researchtable.combine");
        g.drawString(font, label, cx - font.width(label) / 2, y + SHOP_SEAL_Y - 4, 0xFFE0C0, true);
    }

    private boolean canCombine(Aspect compound) {
        return !compound.isPrimal() && available(compound.getComponents()[0]) > 0 && available(compound.getComponents()[1]) > 0;
    }

    private boolean canCopy(ResearchNoteData note) {
        return tab != Tab.SHOP && researchDupe && note.isComplete();
    }

    private boolean overCopy(int mx, int my) {
        return inside(mx, my, leftPos + RIGHT_X + 62, topPos + 34, 24, 24);
    }

    /** The copy cost: one more of each aspect per copy already made. */
    private void drawCopyCost(GuiGraphics g, ResearchNoteData note) {
        int x = leftPos + RIGHT_X - 86;
        int y = topPos + 62;
        AspectList al = note.aspects.copy();
        for (Aspect aspect : al.getAspects()) al.add(aspect, note.copies);
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(x - 4, y - 4, x + 176, y + 30 + (al.size() + 2) / 10 * 17, 0xE0100010);
        g.drawString(font, I18n.get("tc.research.copy"), x, y, 0xFFFFFF, true);
        UtilsFX.blit(g, TEX, x, y + 10, 184, 224, 48, 16);
        int count = 3;
        for (Aspect aspect : al.getAspects()) {
            UtilsFX.drawTag(g, x + count % 10 * 17, y + 10 + count / 10 * 17, aspect, al.getAmount(aspect), 0);
            ++count;
        }
        g.pose().popPose();
    }

    /** The aspect under the cursor on either page, for its tooltip. */
    @Nullable
    private Aspect aspectAt(int mx, int my) {
        int x = mx - leftPos;
        int y = my - topPos;
        if (tab == Tab.SHOP) {
            Aspect listed = shopRowAt(mx, my);
            if (listed != null) {
                for (int c = 0; c < 2; ++c) {
                    if (inside(x, 0, LEFT + PAGE_WIDTH - 50 + c * 28, 0, 20, 1)) return knownOrNull(listed.getComponents()[c]);
                }
                return x < LEFT + 20 ? listed : null;
            }
            if (shopAspect == null) return null;
            if (inside(x, y, RIGHT_X - 21, 39, 42, 42)) return shopAspect;
            if (inside(x, y, RIGHT_X - 44, 112, 24, 24)) return knownOrNull(shopAspect.getComponents()[0]);
            if (inside(x, y, RIGHT_X + 20, 112, 24, 24)) return knownOrNull(shopAspect.getComponents()[1]);
            return null;
        }
        if (tab == Tab.NOTE) {
            for (Spot spot : spots()) if (inside(x, y, spot.x, spot.y, 16, 16)) return spot.aspect;
            if (select1 != null && inside(x, y, COMBINE_X1 - 8, COMBINE_Y - 8, 16, 16)) return select1;
            if (select2 != null && inside(x, y, COMBINE_X2 - 8, COMBINE_Y - 8, 16, 16)) return select2;
        }
        ResearchNoteData note = note();
        if (note != null && !note.key.isEmpty()) {
            ResearchNoteData.HexEntry e = note.hexEntries.get(hexAt(mx, my).toString());
            if (e != null) return knownOrNull(e.aspect());
        }
        return null;
    }

    @Nullable
    private Aspect knownOrNull(@Nullable Aspect aspect) {
        return aspect != null && aspects().isKnowAspect(aspect) ? aspect : null;
    }

    private HexUtils.Hex hexAt(int mx, int my) {
        return new HexUtils.Pixel(mx - (leftPos + RIGHT_X), my - (topPos + GRID_Y)).toHex(HEX_SIZE);
    }

    /**
     * Name and description, and for a compound its two components under the cursor. The original showed the
     * components only with Research Expertise; here they always show.
     */
    private void drawAspectTooltip(GuiGraphics g, Aspect aspect, int mx, int my) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        UtilsFX.drawCustomTooltip(g, font, List.of(aspect.getDisplayName().getString(), aspect.getLocalizedDescription().getString()), mx, my - 8, 11);
        if (!aspect.isPrimal()) {
            g.pose().translate(0, 0, 100);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            UtilsFX.quad(g, BACK, mx + 6, my + 6, mx + 6 + 20, my + 6 + 20, 0, 1, 0, 1);
            UtilsFX.quad(g, BACK, mx + 24, my + 6, mx + 24 + 20, my + 6 + 20, 0, 1, 0, 1);
            UtilsFX.drawTag(g, mx + 26, my + 8, aspect.getComponents()[1], 0, 0);
            UtilsFX.drawTag(g, mx + 8, my + 8, aspect.getComponents()[0], 0, 0);
        }
        g.pose().popPose();
    }

    /** The right page: the note's name, drifting runes, the links found so far, the grid, and the aspects on it. */
    private void drawSheet(GuiGraphics g, int x, int y, int mx, int my) {
        int cx = x + RIGHT_X;
        int cy = y + GRID_Y;
        rule(g, cx - PAGE_WIDTH / 2, y + 28, PAGE_WIDTH);
        ResearchNoteData note = note();
        if (note == null || note.key.isEmpty()) {
            runes.clear();
            centered(g, I18n.get("tc.researchtable.nonote"), cx, y + 16, INK_LIGHT);
            return;
        }
        ResearchEntry entry = ResearchCategories.getResearch(ResearchNoteManager.getStrippedKey(note.key));
        if (entry != null) centered(g, entry.getLocalizedName().getString(), cx, y + 16, INK);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawRunes(g, note, cx, cy);

        HexUtils.Hex hp = hexAt(mx, my);
        findLinks(note);
        for (HexUtils.Hex[] con : lines.values()) {
            HexUtils.Pixel p1 = con[0].toPixel(HEX_SIZE);
            HexUtils.Pixel p2 = con[1].toPixel(HEX_SIZE);
            drawLink(g, cx + p1.x, cy + p1.y, cx + p2.x, cy + p2.y);
        }
        boolean complete = note.isComplete();
        for (HexUtils.Hex hex : note.hexes.values()) {
            ResearchNoteData.HexEntry e = note.hexEntries.get(hex.toString());
            HexUtils.Pixel pix = hex.toPixel(HEX_SIZE);
            float px = (float) (cx + pix.x);
            float py = (float) (cy + pix.y);
            boolean source = e.type() == 1;
            boolean lit = highlight.contains(hex.toString());
            if (!source && !complete) {
                part(g, px - 10, py - 10, 20, 20, 0, 44);
                if (hex.equals(hp)) part(g, px - 10, py - 10, 20, 20, 44, 52);
            }
            if (e.aspect() == null) continue;
            if (source) {
                part(g, px - 10, py - 10, 20, 20, 172, lit ? 40 : 0);
            } else {
                part(g, px - 8, py - 8, 16, 16, 212, lit ? 32 : 0);
            }
            if (!aspects().isKnowAspect(e.aspect())) {
                UtilsFX.quad(g, UNKNOWN, px - 7, py - 7, px + 7, py + 7, 0, 1, 0, 1);
            } else {
                drawIcon(g, e.aspect(), px - 6.5f, py - 6.5f, 13, source || lit ? 1 : 0.5f);
            }
        }
        if (complete) {
            centered(g, I18n.get("tc.researchtable.complete"), cx, y + 222, INK_RED);
            if (canCopy(note)) UtilsFX.blit(g, TEX, cx + 62, y + 34, 232, 200, 24, 24);
        } else {
            centered(g, I18n.get("tc.researchtable.linked", linked, sources), cx, y + 222, INK_LIGHT);
        }
    }

    private void drawRunes(GuiGraphics g, ResearchNoteData note, int cx, int cy) {
        long time = System.currentTimeMillis();
        if (lastRuneCheck < time) {
            lastRuneCheck = time + 250L;
            int k = player.getRandom().nextInt(150) - 75;
            int l = player.getRandom().nextInt(150) - 75;
            HexUtils.Hex hp = new HexUtils.Pixel(k, l).toHex(HEX_SIZE);
            if (!runes.containsKey(hp.toString()) && !note.hexes.containsKey(hp.toString())) {
                runes.put(hp.toString(), new Rune(hp.q, hp.r, time, lastRuneCheck + 15000L + player.getRandom().nextInt(10000), player.getRandom().nextInt(16)));
            }
        }
        for (Rune rune : runes.values().toArray(new Rune[0])) {
            if (rune.decay < time) {
                runes.remove(rune.q + ":" + rune.r);
            } else {
                HexUtils.Pixel pix = new HexUtils.Hex(rune.q, rune.r).toPixel(HEX_SIZE);
                float progress = (float) (time - rune.start) / (float) (rune.decay - rune.start);
                float alpha = 0.5f;
                if (progress < 0.25f) {
                    alpha = progress * 2.0f;
                } else if (progress > 0.5f) {
                    alpha = 1.0f - progress;
                }
                drawRune(g, cx + pix.x, cy + pix.y, rune.rune, alpha * 0.66f);
            }
        }
    }

    /** Follows the related aspects out from each source, and counts the sources in the largest linked group. */
    private void findLinks(ResearchNoteData note) {
        lines.clear();
        checked.clear();
        highlight.clear();
        sources = 0;
        linked = 0;
        for (HexUtils.Hex hex : note.hexes.values()) {
            ResearchNoteData.HexEntry e = note.hexEntries.get(hex.toString());
            if (e.type() != 1) continue;
            ++sources;
            if (!aspects().isKnowAspect(e.aspect()) || checked.contains(hex.toString())) continue;
            int from = checked.size();
            checkConnections(note, hex);
            int group = 0;
            for (String key : checked.subList(from, checked.size())) {
                if (note.hexEntries.get(key).type() == 1) ++group;
            }
            linked = Math.max(linked, group);
        }
        // A source on its own is not linked to anything yet.
        if (linked == 1) linked = 0;
    }

    private void checkConnections(ResearchNoteData note, HexUtils.Hex hex) {
        checked.add(hex.toString());
        for (int a = 0; a < 6; ++a) {
            HexUtils.Hex target = hex.getNeighbour(a);
            ResearchNoteData.HexEntry te = note.hexEntries.get(target.toString());
            if (!checked.contains(target.toString()) && te != null && te.type() >= 1
                    && ResearchNoteManager.canConnect(aspects(), note.hexEntries.get(hex.toString()).aspect(), te.aspect())) {
                String k1 = hex + ":" + target;
                String k2 = target + ":" + hex;
                if (!lines.containsKey(k1) && !lines.containsKey(k2)) {
                    lines.put(k1, new HexUtils.Hex[]{hex, target});
                    highlight.add(hex.toString());
                    highlight.add(target.toString());
                }
                checkConnections(note, target);
            }
        }
    }

    /** A link between two cells: a dark stroke so it shows on the paper, and a light pulsing with the player's ticks. */
    private void drawLink(GuiGraphics g, double x, double y, double x2, double y2) {
        float pulse = 0.75f + Mth.sin((float) ((player.tickCount + x) / 6.0)) * 0.25f;
        strip(g, x, y, x2, y2, 2.25, 0.04f, 0.21f, 0.31f, 0.75f);
        strip(g, x, y, x2, y2, 1.25, 0.25f * pulse, 0.78f * pulse, pulse, 1);
    }

    private static void strip(GuiGraphics g, double x, double y, double x2, double y2, double half, float red, float green, float blue, float alpha) {
        double dx = x2 - x;
        double dy = y2 - y;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001) return;
        float nx = (float) (-dy / len * half);
        float ny = (float) (dx / len * half);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        b.addVertex(m, (float) x + nx, (float) y + ny, 0).setColor(red, green, blue, alpha);
        b.addVertex(m, (float) x2 + nx, (float) y2 + ny, 0).setColor(red, green, blue, alpha);
        b.addVertex(m, (float) x2 - nx, (float) y2 - ny, 0).setColor(red, green, blue, alpha);
        b.addVertex(m, (float) x - nx, (float) y - ny, 0).setColor(red, green, blue, alpha);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** One of the 16 glyphs of script.png, turned a quarter as the original, 10px wide. */
    private void drawRune(GuiGraphics g, double x, double y, int rune, float alpha) {
        float u8 = 0.0625f * rune;
        float u9 = u8 + 0.0625f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZN.rotationDegrees(90.0f));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, SCRIPT);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, -5, 5, 0).setUv(u9, 1).setColor(0, 0, 0, alpha);
        b.addVertex(m, 5, 5, 0).setUv(u9, 0).setColor(0, 0, 0, alpha);
        b.addVertex(m, 5, -5, 0).setUv(u8, 0).setColor(0, 0, 0, alpha);
        b.addVertex(m, -5, -5, 0).setUv(u8, 1).setColor(0, 0, 0, alpha);
        BufferUploader.drawWithShader(b.buildOrThrow());
        g.pose().popPose();
    }

    /** A 16px orb from the particle sheet (eight animation frames). */
    private void drawOrb(GuiGraphics g, double x, double y, int color) {
        int part = player.tickCount % 8;
        float u1 = (0.5f + part / 8.0f) / 4.0f;
        float u2 = u1 + 0.0624375f / 4.0f;
        float v1 = 0.5f / 4.0f;
        float v2 = v1 + 0.0624375f / 4.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, 1.0f);
        UtilsFX.quad(g, UtilsFX.PARTICLE_TEXTURE, (float) x, (float) y, (float) x + 16, (float) y + 16, u1, u2, v1, v2);
        g.setColor(1, 1, 1, 1);
    }

    // --- Mouse ---

    private boolean overTab(Tab t, int mx, int my) {
        return inside(mx, my, leftPos + BOOK_WIDTH, topPos + TAB_Y + t.ordinal() * 26, 18, 20);
    }

    @Nullable
    private Aspect shopRowAt(int mx, int my) {
        List<Aspect> compounds = compounds();
        for (int i = 0; i < SHOP_ROWS && shopPage * SHOP_ROWS + i < compounds.size(); ++i) {
            if (inside(mx, my, leftPos + LEFT - 3, topPos + 33 + i * 22, PAGE_WIDTH + 6, 21)) return compounds.get(shopPage * SHOP_ROWS + i);
        }
        return null;
    }

    /** Sends a combination to the server and holds the button for a moment. */
    private void combine(Aspect a1, Aspect a2) {
        butcount2 = System.nanoTime() + 200000000L;
        playButtonCombine();
        PacketDistributor.sendToServer(new PacketAspectCombinationToServer(tileEntity.getBlockPos(), a1.getTag(), a2.getTag()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double sx = mouseX / fit;
        double sy = mouseY / fit;
        int mx = (int) sx;
        int my = (int) sy;
        if (button == 0) {
            for (Tab t : tabs()) {
                if (t != tab && overTab(t, mx, my)) {
                    setTab(t);
                    playButtonScroll();
                    return true;
                }
            }
        }
        boolean handled = super.mouseClicked(sx, sy, button);
        if (button != 0 || butcount2 > System.nanoTime()) return handled;
        if (tab == Tab.SHOP) return clickShop(mx, my) || handled;
        PointExchange.Offer offer = tab == Tab.EXCHANGE ? offerAt(mx, my) : null;
        if (offer != null) {
            butcount2 = System.nanoTime() + 200000000L;
            playButtonClick();
            PacketDistributor.sendToServer(new PacketPointExchangeToServer(tileEntity.getBlockPos(), offer.ordinal()));
            return true;
        }
        ResearchNoteData note = note();
        if (note != null) {
            checkClickedHex(note, mx, my);
            if (canCopy(note) && overCopy(mx, my)) {
                PacketDistributor.sendToServer(new PacketCopyPlayerNoteToServer(tileEntity.getBlockPos()));
                playButtonClick();
                return true;
            }
        }
        return tab == Tab.NOTE && clickAspectPage(mx, my) || handled;
    }

    private boolean clickShop(int mx, int my) {
        Aspect listed = shopRowAt(mx, my);
        if (listed != null) {
            shopAspect = listed;
            playButtonAspect();
            if (Screen.hasShiftDown() && researchMastery && canCombine(listed)) combine(listed.getComponents()[0], listed.getComponents()[1]);
            return true;
        }
        int cx = leftPos + LEFT + PAGE_WIDTH / 2;
        if (inside(mx, my, cx - 44, topPos + 216, 16, 16)) return turnShopPage(-1);
        if (inside(mx, my, cx + 28, topPos + 216, 16, 16)) return turnShopPage(1);
        if (shopAspect != null && canCombine(shopAspect) && inside(mx, my, leftPos + RIGHT_X - 25, topPos + SHOP_SEAL_Y - 25, 50, 50)) {
            playButtonClick();
            combine(shopAspect.getComponents()[0], shopAspect.getComponents()[1]);
            return true;
        }
        return false;
    }

    private boolean turnShopPage(int by) {
        int to = Mth.clamp(shopPage + by, 0, lastShopPage());
        if (to == shopPage) return false;
        shopPage = to;
        playButtonScroll();
        return true;
    }

    private boolean turnRow(int by) {
        int to = Mth.clamp(row + by, 0, lastRow());
        if (to == row) return false;
        row = to;
        playButtonScroll();
        return true;
    }

    private boolean clickAspectPage(int mx, int my) {
        int x = mx - leftPos;
        int y = my - topPos;
        if (select1 != null && select2 != null && inside(x, y, COMBINE_SEAL_X - 19, COMBINE_Y - 19, 38, 38)) {
            playButtonClick();
            combine(select1, select2);
            return true;
        }
        if (inside(x, y, LEFT + PAGE_WIDTH - 26, 61, 13, 13)) return turnRow(-1);
        if (inside(x, y, LEFT + PAGE_WIDTH - 12, 61, 13, 13)) return turnRow(1);
        if (select1 != null && inside(x, y, COMBINE_X1 - 12, COMBINE_Y - 12, 24, 24)) {
            select1 = null;
            playButtonAspect();
            return true;
        }
        if (select2 != null && inside(x, y, COMBINE_X2 - 12, COMBINE_Y - 12, 24, 24)) {
            select2 = null;
            playButtonAspect();
            return true;
        }
        Aspect aspect = listedAspectAt(mx, my);
        if (aspect == null) return false;
        if (Screen.hasShiftDown() && researchMastery && !aspect.isPrimal()) {
            // Shift-click a compound: combine its two components straight away.
            if (canCombine(aspect)) combine(aspect.getComponents()[0], aspect.getComponents()[1]);
            return true;
        }
        if (available(aspect) <= 0) return false;
        // Start dragging an aspect out of the list.
        playButtonAspect();
        dragging = true;
        draggedAspect = aspect;
        return true;
    }

    /** Dropping a dragged aspect: on an empty cell it is written; on a combine slot, or back on itself, it is selected. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        double sx = mouseX / fit;
        double sy = mouseY / fit;
        if (button == 0 && dragging && draggedAspect != null) {
            int mx = (int) sx;
            int my = (int) sy;
            dropAspect(draggedAspect, mx, my);
            dragging = false;
            draggedAspect = null;
            return true;
        }
        dragging = false;
        draggedAspect = null;
        return super.mouseReleased(sx, sy, button);
    }

    private void dropAspect(Aspect aspect, int mx, int my) {
        ResearchNoteData note = note();
        if (note != null) {
            HexUtils.Hex hp = hexAt(mx, my);
            ResearchNoteData.HexEntry e = note.hexEntries.get(hp.toString());
            if (e != null && e.type() == 0) {
                playButtonCombine();
                playButtonWrite();
                PacketDistributor.sendToServer(new PacketAspectPlaceToServer(tileEntity.getBlockPos(), hp.q, hp.r, aspect.getTag()));
                return;
            }
        }
        int x = mx - leftPos;
        int y = my - topPos;
        if (inside(x, y, COMBINE_X1 - 16, COMBINE_Y - 16, 32, 32)) {
            playButtonAspect();
            select1 = aspect;
        } else if (inside(x, y, COMBINE_X2 - 16, COMBINE_Y - 16, 32, 32)) {
            playButtonAspect();
            select2 = aspect;
        } else if (listedAspectAt(mx, my) == aspect) {
            if (select1 == null) {
                select1 = aspect;
            } else if (select2 == null) {
                select2 = aspect;
            }
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(mouseX / fit, mouseY / fit, button, dragX / fit, dragY / fit);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            int by = scrollY > 0 ? -1 : 1;
            if (tab == Tab.SHOP && turnShopPage(by) || tab == Tab.NOTE && turnRow(by)) return true;
        }
        return super.mouseScrolled(mouseX / fit, mouseY / fit, scrollX, scrollY);
    }

    private void checkClickedHex(ResearchNoteData note, int mx, int my) {
        HexUtils.Hex hp = hexAt(mx, my);
        ResearchNoteData.HexEntry e = note.hexEntries.get(hp.toString());
        if (note.hexes.containsKey(hp.toString()) && e != null && e.type() == 2) {
            playButtonCombine();
            playButtonErase();
            PacketDistributor.sendToServer(new PacketAspectPlaceToServer(tileEntity.getBlockPos(), hp.q, hp.r, ""));
        }
    }

    @Nullable
    private Aspect listedAspectAt(int mx, int my) {
        for (Spot spot : spots()) if (inside(mx, my, leftPos + spot.x, topPos + spot.y, 16, 16)) return spot.aspect;
        return null;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void playSound(SoundEvent sound, float volume, float pitch) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, net.minecraft.sounds.SoundSource.MASTER, volume, pitch, false);
    }

    private void playButtonClick() {
        playSound(SoundsTC.CLACK.get(), 0.4f, 1.0f);
    }

    private void playButtonAspect() {
        playSound(SoundsTC.HHOFF.get(), 0.2f, 1.0f + player.getRandom().nextFloat() * 0.1f);
    }

    private void playButtonCombine() {
        playSound(SoundsTC.HHON.get(), 0.3f, 1.0f);
    }

    private void playButtonWrite() {
        playSound(SoundsTC.WRITE.get(), 0.2f, 1.0f);
    }

    private void playButtonErase() {
        playSound(SoundsTC.ERASE.get(), 0.2f, 1.0f + player.getRandom().nextFloat() * 0.1f);
    }

    private void playButtonScroll() {
        playSound(SoundsTC.KEY.get(), 0.3f, 1.0f);
    }

    private record Rune(int q, int r, long start, long decay, int rune) {
    }
}
