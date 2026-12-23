package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.anomaly.AnomalyModifiers;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.lib.crafting.ArcaneRecipePlacer;
import thaumcraft.common.lib.network.misc.PacketPlaceArcaneRecipeToServer;
import thaumcraft.common.registry.TCRecipes;

/**
 * The recipe book of the arcane workbench: the vanilla one, untouched, plus a tab that swaps it for a page of the
 * Thaumonomicon with the arcane recipes the player has researched. What the player has and what is needed are written
 * as "3/5", green when it is enough, orange when some is missing and red when there is none.
 */
public class ArcaneRecipeBook extends RecipeBookComponent {
    private static final ResourceLocation PAGE = Thaumcraft.id("textures/gui/gui_researchbook.png");
    private static final ResourceLocation TAB = ResourceLocation.withDefaultNamespace("recipe_book/tab");
    private static final ResourceLocation SEARCH = ResourceLocation.withDefaultNamespace("icon/search");
    private static final Component ONLY_READY = Component.translatable("gui.recipebook.toggleRecipes.craftable");
    private static final Component ALL = Component.translatable("gui.recipebook.toggleRecipes.all");

    /** Space the vanilla book takes to the left of the workbench, and the page with its tabs. */
    private static final int BOOK_OFFSET = 86;
    private static final int PAGE_WIDTH = 196;
    private static final int PAGE_HEIGHT = 242;
    private static final int TABS_WIDTH = 20;
    /** The part of the page that is written on, relative to it. */
    private static final int TEXT_X = 14;
    private static final int TEXT_WIDTH = 158;
    private static final int ROWS = 6;
    private static final int ROWS_Y = 33;
    private static final int ROW_HEIGHT = 21;
    private static final int PAGES_Y = 162;
    private static final int CRYSTALS_Y = 179;
    private static final int VIS_Y = 212;
    private static final int REFRESH_TICKS = 5;

    private static final int INK = 0xFF2B1D12;
    private static final int BROWN = 0xFF8A6A45;
    private static final int LINE = 0xFFB59A72;
    private static final int DARK_RED = 0xFF8E1F17;
    private static final int GREEN = 0xFF2F8F2A;
    private static final int ORANGE = 0xFFC77A12;
    private static final int RED = 0xFFC0281E;

    /** Kept while the game runs, so the workbench opens where it was left. */
    private static boolean arcane;
    private static boolean onlyReady;

    private ContainerArcaneWorkbench workbench;
    private int screenWidth;
    private int screenHeight;
    private boolean narrow;
    private EditBox search;
    private boolean ignoreText;
    private int page;
    private int ticks;
    /** Whether the list was arranged with the contents and the vis the server sent. */
    private boolean arranged;
    /** How many crystals of each kind the player has, in the order of the crystal slots. */
    private final int[] crystals = new int[ContainerArcaneWorkbench.CRYSTALS.length];
    private final List<Entry> known = new ArrayList<>();
    private List<Entry> shown = new ArrayList<>();
    @Nullable
    private Entry selected;

    /** A known recipe and how much of it the player has. */
    private static class Entry {
        final RecipeHolder<IArcaneRecipe> holder;
        final ItemStack result;
        final String name;
        final Ingredient[] layout;
        final int need;
        int have;
        boolean ready;

        Entry(RecipeHolder<IArcaneRecipe> holder, ItemStack result) {
            this.holder = holder;
            this.result = result;
            name = result.getHoverName().getString();
            layout = ArcaneRecipePlacer.layout(holder.value());
            int used = 0;
            for (Ingredient ingredient : layout) if (!ingredient.isEmpty()) used++;
            need = used;
        }

        int crystals(Aspect aspect) {
            AspectList crystals = holder.value().getCrystals();
            return crystals == null ? 0 : crystals.getAmount(aspect);
        }
    }

    // ---- Set up -------------------------------------------------------------------------------------

    @Override
    public void init(int width, int height, Minecraft minecraft, boolean widthTooNarrow, RecipeBookMenu<?, ?> menu) {
        screenWidth = width;
        screenHeight = height;
        narrow = widthTooNarrow;
        workbench = (ContainerArcaneWorkbench) menu;
        super.init(width, height, minecraft, widthTooNarrow, menu);
        String text = search != null ? search.getValue() : "";
        search = new EditBox(minecraft.font, pageX() + TEXT_X + 14, pageY() + 18, TEXT_WIDTH - 62, 10, Component.translatable("itemGroup.search"));
        search.setBordered(false);
        search.setMaxLength(50);
        search.setTextColor(INK);
        search.setTextShadow(false);
        search.setValue(text);
        search.setResponder(s -> {
            page = 0;
            arrange();
        });
        readRecipes();
    }

    /** The screen's left edge: next to the vanilla book, or further right if the page does not fit there. */
    @Override
    public int updateScreenPosition(int width, int imageWidth) {
        if (!isVisible() || narrow) return (width - imageWidth) / 2;
        int left = bookX() + IMAGE_WIDTH + 2;
        return arcane ? Math.max(left, PAGE_WIDTH + TABS_WIDTH + 2) : left;
    }

    /** The narrowest screen on which the page and the workbench fit side by side. */
    static int minWidth(int imageWidth) {
        return PAGE_WIDTH + TABS_WIDTH + 2 + imageWidth;
    }

    public boolean isArcane() {
        return arcane && isVisible();
    }

    private int bookX() {
        return (screenWidth - IMAGE_WIDTH) / 2 - (narrow ? 0 : BOOK_OFFSET);
    }

    private int pageX() {
        if (narrow) return (screenWidth - PAGE_WIDTH) / 2;
        return Math.max(bookX() + IMAGE_WIDTH + 2, PAGE_WIDTH + TABS_WIDTH + 2) - PAGE_WIDTH - 2;
    }

    private int pageY() {
        return (screenHeight - PAGE_HEIGHT) / 2;
    }

    /** The space taken on the screen, for the recipe viewers to stay out of: x, y, width, height. */
    public int[] bounds() {
        if (isArcane()) return new int[] {pageX() - TABS_WIDTH, pageY(), PAGE_WIDTH + TABS_WIDTH, PAGE_HEIGHT};
        return new int[] {bookX() - 32, (screenHeight - IMAGE_HEIGHT) / 2, IMAGE_WIDTH + 32, IMAGE_HEIGHT};
    }

    // ---- Recipes ------------------------------------------------------------------------------------

    private void readRecipes() {
        known.clear();
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(minecraft.player);
        for (RecipeHolder<IArcaneRecipe> holder : minecraft.level.getRecipeManager().getAllRecipesFor(TCRecipes.ARCANE_TYPE.get())) {
            if (!knowledge.isResearchKnown(holder.value().getResearch())) continue;
            ItemStack result = holder.value().getResultItem(minecraft.level.registryAccess());
            if (!result.isEmpty()) known.add(new Entry(holder, result));
        }
        if (selected != null) {
            ResourceLocation id = selected.holder.id();
            selected = known.stream().filter(e -> e.holder.id().equals(id)).findFirst().orElse(null);
        }
        count();
        arrange();
    }

    private void count() {
        for (int i = 0; i < crystals.length; i++) {
            crystals[i] = ArcaneRecipePlacer.countCrystals(ContainerArcaneWorkbench.CRYSTALS[i], workbench.getTile().inventoryCraft, minecraft.player.getInventory());
        }
        for (Entry entry : known) {
            entry.have = 0;
            for (boolean available : ArcaneRecipePlacer.available(entry.layout, workbench.getTile().inventoryCraft, minecraft.player.getInventory())) {
                if (available) entry.have++;
            }
            entry.ready = entry.have == entry.need && vis() >= cost(entry);
            for (int i = 0; i < crystals.length; i++) {
                if (crystals[i] < entry.crystals(ContainerArcaneWorkbench.CRYSTALS[i])) entry.ready = false;
            }
        }
    }

    /** Filters and sorts the list. Not done while counting, so the rows do not move under the mouse. */
    private void arrange() {
        String text = search.getValue().toLowerCase(Locale.ROOT);
        shown = new ArrayList<>();
        for (Entry entry : known) {
            if ((!onlyReady || entry.ready) && entry.name.toLowerCase(Locale.ROOT).contains(text)) shown.add(entry);
        }
        shown.sort(Comparator.comparing((Entry e) -> !e.ready).thenComparing(e -> -(float) e.have / e.need).thenComparing(e -> e.name));
        page = Mth.clamp(page, 0, pages() - 1);
    }

    private int pages() {
        return Math.max(1, Mth.positiveCeilDiv(shown.size(), ROWS));
    }

    private int vis() {
        return workbench.getTile().auraVisClient;
    }

    private int cost(Entry entry) {
        return AnomalyModifiers.arcaneVis(minecraft.level, entry.holder.value().getVis());
    }

    @Override
    public void tick() {
        super.tick();
        if (!arranged && workbench.isSynced()) {
            // The screen opens before the server says what is in the workbench and how much vis there is.
            arranged = true;
            count();
            arrange();
        }
        if ((isArcane() || selected != null) && ++ticks % REFRESH_TICKS == 0) count();
    }

    @Override
    public void recipesUpdated() {
        super.recipesUpdated();
        readRecipes();
    }

    // ---- On the workbench ---------------------------------------------------------------------------

    /** The recipe chosen on the page, or null if the player is putting something else in the grid. */
    @Nullable
    public IArcaneRecipe selectedRecipe() {
        if (selected == null) return null;
        for (int i = 0; i < selected.layout.length; i++) {
            ItemStack placed = workbench.getSlot(1 + i).getItem();
            if (!placed.isEmpty() && !selected.layout[i].test(placed)) return null;
        }
        return selected.holder.value();
    }

    /** Draws what the chosen recipe still lacks on the workbench, and how much of it there is. */
    private void renderMissing(GuiGraphics graphics, int left, int top) {
        Font font = minecraft.font;
        for (int i = 0; i < selected.layout.length; i++) {
            Slot slot = workbench.getSlot(1 + i);
            if (selected.layout[i].isEmpty() || slot.hasItem()) continue;
            int x = left + slot.x;
            int y = top + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0x60FF281E);
            graphics.renderOutline(x - 1, y - 1, 18, 18, 0xFFE23A2E);
            ghost(graphics, example(selected.layout[i]), x, y, 0x68501818);
        }
        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
            int need = selected.crystals(ContainerArcaneWorkbench.CRYSTALS[i]);
            if (need == 0) continue;
            int x = left + ContainerArcaneWorkbench.xx[i];
            int y = top + ContainerArcaneWorkbench.yy[i];
            if (!workbench.getSlot(10 + i).hasItem()) ghost(graphics, crystal(i), x, y, 0x90203020);
            String text = crystals[i] + "/" + need;
            int half = font.width(text) / 2;
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 250);
            graphics.fill(x + 7 - half, y + 16, x + 10 + half, y + 26, 0xC8061A0E);
            graphics.drawCenteredString(font, text, x + 9, y + 17, lightColor(crystals[i], need));
            graphics.pose().popPose();
        }
        ItemStack result = workbench.getSlot(0).getItem();
        int x = left + workbench.getSlot(0).x;
        int y = top + workbench.getSlot(0).y;
        if (result.isEmpty()) ghost(graphics, selected.result, x, y, 0x58302018);
        graphics.drawCenteredString(font, selected.have + "/" + selected.need, x + 8, y + 28, lightColor(selected.have, selected.need));
    }

    /** An item under a veil of the color behind it, which makes it look transparent. */
    private static void ghost(GuiGraphics graphics, ItemStack stack, int x, int y, int veil) {
        graphics.renderFakeItem(stack, x, y);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.fill(x, y, x + 16, y + 16, veil);
        graphics.pose().popPose();
    }

    private static ItemStack crystal(int index) {
        return ConfigItems.crystalEssence.get().makeCrystal(ContainerArcaneWorkbench.CRYSTALS[index], 1);
    }

    /** One of the items that fit, a different one every second. */
    private static ItemStack example(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[(int) (System.currentTimeMillis() / 1000 % items.length)];
    }

    static int lightColor(int have, int need) {
        return have >= need ? 0xFF6FE066 : have > 0 ? 0xFFFFB04A : 0xFFFF6A5C;
    }

    private static int color(int have, int need) {
        return have >= need ? GREEN : have > 0 ? ORANGE : RED;
    }

    // ---- Drawing ------------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) return;
        graphics.pose().pushPose();
        if (arcane) {
            graphics.pose().translate(0, 0, 100);
            renderPage(graphics, mouseX, mouseY, partialTick);
        } else {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.pose().translate(0, 0, 100);
            graphics.setColor(0.72f, 0.55f, 0.95f, 1.0f);
            graphics.blitSprite(TAB, arcaneTabX(), arcaneTabY(), 35, 27);
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.renderFakeItem(new ItemStack(ConfigItems.thaumonomicon.get()), arcaneTabX() + 9, arcaneTabY() + 5);
        }
        graphics.pose().popPose();
    }

    /** Below the five tabs the vanilla book can have. */
    private int arcaneTabX() {
        return bookX() - 30;
    }

    private int arcaneTabY() {
        return (screenHeight - IMAGE_HEIGHT) / 2 + 3 + 27 * 5;
    }

    private void renderPage(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = minecraft.font;
        int x = pageX() + TEXT_X;
        int y = pageY();
        renderPageTab(graphics, 0, new ItemStack(Items.CRAFTING_TABLE), false);
        renderPageTab(graphics, 1, new ItemStack(ConfigItems.thaumonomicon.get()), true);
        // The page has a soft shadow.
        RenderSystem.enableBlend();
        graphics.blit(PAGE, pageX(), y, PAGE_WIDTH, PAGE_HEIGHT, 258.0f, 0.0f, 249, 362, 512, 512);

        graphics.fill(x, y + 15, x + TEXT_WIDTH - 46, y + 28, 0x2E785A32);
        graphics.renderOutline(x, y + 15, TEXT_WIDTH - 46, 13, LINE);
        graphics.blitSprite(SEARCH, x + 1, y + 16, 11, 11);
        search.render(graphics, mouseX, mouseY, partialTick);
        int ready = (int) known.stream().filter(e -> e.ready).count();
        int filterX = x + TEXT_WIDTH - 42;
        if (onlyReady) graphics.fill(filterX, y + 15, filterX + 42, y + 28, GREEN);
        graphics.renderOutline(filterX, y + 15, 42, 13, GREEN);
        int filterInk = onlyReady ? 0xFFFFFFFF : GREEN;
        renderCheck(graphics, filterX + 6, y + 18, filterInk);
        graphics.drawString(font, String.valueOf(ready), filterX + 18, y + 18, filterInk, false);

        for (int i = 0; i < ROWS && page * ROWS + i < shown.size(); i++) {
            Entry entry = shown.get(page * ROWS + i);
            int rowY = y + ROWS_Y + i * ROW_HEIGHT;
            boolean hovered = isOver(mouseX, mouseY, x - 2, rowY - 1, TEXT_WIDTH + 4, 20);
            if (entry == selected) {
                graphics.fill(x - 2, rowY - 1, x + TEXT_WIDTH + 2, rowY + 19, 0x61D6A046);
                graphics.renderOutline(x - 2, rowY - 1, TEXT_WIDTH + 4, 20, DARK_RED);
            } else if (hovered) {
                graphics.fill(x - 2, rowY - 1, x + TEXT_WIDTH + 2, rowY + 19, 0x30D6A046);
            }
            renderRow(graphics, entry, x, rowY);
        }

        graphics.drawString(font, "<", x + TEXT_WIDTH / 2 - 26, y + PAGES_Y, page > 0 ? DARK_RED : LINE, false);
        graphics.drawString(font, ">", x + TEXT_WIDTH / 2 + 21, y + PAGES_Y, page < pages() - 1 ? DARK_RED : LINE, false);
        centered(graphics, (page + 1) + "/" + pages(), x + TEXT_WIDTH / 2, y + PAGES_Y, BROWN);
        graphics.fill(x, y + PAGES_Y + 12, x + TEXT_WIDTH, y + PAGES_Y + 13, LINE);
        renderDiamond(graphics, x + TEXT_WIDTH / 2.0f, y + PAGES_Y + 12.5f, 5, DARK_RED, DARK_RED);

        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) renderCrystal(graphics, i, x + i * 27, y + CRYSTALS_Y);
        renderVis(graphics, x, y + VIS_Y);
    }

    private void renderPageTab(GuiGraphics graphics, int index, ItemStack icon, boolean open) {
        int x = pageX() - TABS_WIDTH + (open ? 0 : 4);
        int y = pageTabY(index);
        graphics.fill(x, y, pageX() + 6, y + 26, 0xFF4A2A18);
        graphics.fill(x + 1, y + 1, pageX() + 6, y + 25, open ? 0xFFE8D7B1 : 0xFFA98F66);
        graphics.renderFakeItem(icon, x + (open ? 3 : 1), y + 5);
    }

    private int pageTabY(int index) {
        return pageY() + 24 + index * 30;
    }

    private void renderRow(GuiGraphics graphics, Entry entry, int x, int y) {
        Font font = minecraft.font;
        graphics.renderFakeItem(entry.result, x, y + 1);
        graphics.renderItemDecorations(font, entry.result, x, y + 1);
        String count = entry.have + "/" + entry.need;
        int badge = font.width(count) + 4;
        int right = x + TEXT_WIDTH - 1;
        graphics.fill(right - badge, y + 4, right, y + 15, color(entry.have, entry.need));
        graphics.drawString(font, count, right - badge + 2, y + 6, 0xFFFFFFFF, true);

        boolean any = false;
        int dotX = x + 23;
        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
            int need = entry.crystals(ContainerArcaneWorkbench.CRYSTALS[i]);
            if (need == 0) continue;
            boolean enough = crystals[i] >= need;
            int color = 0xFF000000 | ContainerArcaneWorkbench.CRYSTALS[i].getColor();
            renderDiamond(graphics, dotX, y + 14, 5, enough ? 0xFF5A4630 : RED, enough ? color : 0xFFF0E2C0);
            dotX += 8;
            any = true;
        }
        int space = TEXT_WIDTH - 24 - badge;
        // The crystals take the place of the second line.
        UtilsFX.drawFitted(graphics, font, entry.name, x + 20, any ? y + 5 : y + 10, space, any ? 1 : 2, entry == selected ? DARK_RED : INK);
    }

    private void renderCrystal(GuiGraphics graphics, int index, int x, int y) {
        int need = selected != null ? selected.crystals(ContainerArcaneWorkbench.CRYSTALS[index]) : 0;
        int have = crystals[index];
        int frame = need == 0 ? LINE : color(have, need);
        graphics.fill(x, y, x + 23, y + 28, frame);
        graphics.fill(x + 2, y + 2, x + 21, y + 26, need == 0 ? 0xFFEADDBF : have >= need ? 0xFFDFE6BF : 0xFFF0CDB8);
        graphics.renderFakeItem(crystal(index), x + 3, y + 1);
        if (need == 0 || have < need) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(x + 2, y + 2, x + 21, y + 17, need == 0 ? 0xA0EADDBF : 0x80F0CDB8);
            graphics.pose().popPose();
        }
        String text = need == 0 ? String.valueOf(have) : have + "/" + need;
        // Two digits on both sides do not fit at full size.
        float scale = Math.min(1.0f, 19.0f / minecraft.font.width(text));
        graphics.pose().pushPose();
        graphics.pose().translate(x + 12, y + 22, 201);
        graphics.pose().scale(scale, scale, 1.0f);
        centered(graphics, text, 0, -4, need == 0 ? BROWN : frame);
        graphics.pose().popPose();
    }

    private void renderVis(GuiGraphics graphics, int x, int y) {
        int cost = selected != null ? cost(selected) : 0;
        float filled = cost > 0 ? Math.min(1.0f, vis() / (float) cost) : 1.0f;
        graphics.fill(x - 1, y - 1, x + TEXT_WIDTH + 1, y + 11, BROWN);
        graphics.fill(x, y, x + TEXT_WIDTH, y + 10, 0xFFCDB88F);
        boolean enough = vis() >= cost;
        graphics.fillGradient(x, y, x + (int) (TEXT_WIDTH * filled), y + 10, enough ? 0xFF9A78E0 : 0xFFE0665A, enough ? 0xFF6A3FC0 : RED);
        graphics.drawCenteredString(minecraft.font, cost > 0 ? vis() + "/" + cost : String.valueOf(vis()), x + TEXT_WIDTH / 2, y + 1, 0xFFFFFFFF);
    }

    private void centered(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(minecraft.font, text, x - minecraft.font.width(text) / 2, y, color, false);
    }

    private static void renderDiamond(GuiGraphics graphics, float x, float y, int size, int border, int fill) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(45));
        graphics.pose().translate(-size / 2.0f, -size / 2.0f, 0);
        graphics.fill(0, 0, size, size, border);
        graphics.fill(1, 1, size - 1, size - 1, fill);
        graphics.pose().popPose();
    }

    private static void renderCheck(GuiGraphics graphics, int x, int y, int color) {
        int[] rows = {3, 4, 5, 4, 3, 2, 1, 0};
        for (int i = 0; i < rows.length; i++) graphics.fill(x + i, y + rows[i], x + i + 1, y + rows[i] + 2, color);
    }

    @Override
    public void renderGhostRecipe(GuiGraphics graphics, int left, int top, boolean offset, float partialTick) {
        if (selectedRecipe() != null) {
            renderMissing(graphics, left, top);
        } else {
            super.renderGhostRecipe(graphics, left, top, offset, partialTick);
        }
    }

    @Override
    public void renderTooltip(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        if (!isArcane()) {
            super.renderTooltip(graphics, left, top, mouseX, mouseY);
        } else {
            Entry entry = entryAt(mouseX, mouseY);
            int x = pageX() + TEXT_X;
            int y = pageY();
            if (entry != null) {
                graphics.renderTooltip(minecraft.font, entry.result, mouseX, mouseY);
            } else if (isOver(mouseX, mouseY, x + TEXT_WIDTH - 42, y + 15, 42, 13)) {
                graphics.renderTooltip(minecraft.font, onlyReady ? ONLY_READY : ALL, mouseX, mouseY);
            }
            for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
                if (isOver(mouseX, mouseY, x + i * 27, y + CRYSTALS_Y, 23, 28)) graphics.renderTooltip(minecraft.font, crystal(i), mouseX, mouseY);
            }
        }
        if (selectedRecipe() == null || narrow && isVisible() || !workbench.getCarried().isEmpty()) return;
        for (int i = 0; i < selected.layout.length; i++) {
            Slot slot = workbench.getSlot(1 + i);
            if (!selected.layout[i].isEmpty() && !slot.hasItem() && isOver(mouseX, mouseY, left + slot.x, top + slot.y, 16, 16)) {
                graphics.renderTooltip(minecraft.font, example(selected.layout[i]), mouseX, mouseY);
            }
        }
    }

    // ---- Input --------------------------------------------------------------------------------------

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    @Nullable
    private Entry entryAt(double mouseX, double mouseY) {
        int x = pageX() + TEXT_X - 2;
        for (int i = 0; i < ROWS && page * ROWS + i < shown.size(); i++) {
            if (isOver(mouseX, mouseY, x, pageY() + ROWS_Y + i * ROW_HEIGHT - 1, TEXT_WIDTH + 4, 20)) return shown.get(page * ROWS + i);
        }
        return null;
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isVisible() || minecraft.player.isSpectator()) return false;
        if (!arcane) {
            if (button == 0 && isOver(mouseX, mouseY, arcaneTabX(), arcaneTabY(), 32, 27)) {
                click();
                arcane = true;
                ghostRecipe.clear();
                readRecipes();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0 && isOver(mouseX, mouseY, pageX() - TABS_WIDTH, pageTabY(0), TABS_WIDTH, 26)) {
            click();
            arcane = false;
            selected = null;
            search.setFocused(false);
            return true;
        }
        search.setFocused(false);
        if (!isOver(mouseX, mouseY, pageX(), pageY(), PAGE_WIDTH, PAGE_HEIGHT)) return false;
        if (button != 0) return true;
        int x = pageX() + TEXT_X;
        int y = pageY();
        Entry entry = entryAt(mouseX, mouseY);
        if (entry != null) {
            click();
            selected = entry;
            PacketDistributor.sendToServer(new PacketPlaceArcaneRecipeToServer(workbench.containerId, entry.holder.id(), Screen.hasShiftDown()));
            if (narrow) setVisible(false);
        } else if (isOver(mouseX, mouseY, x, y + 15, TEXT_WIDTH - 46, 13)) {
            search.setFocused(true);
            search.mouseClicked(mouseX, mouseY, button);
        } else if (isOver(mouseX, mouseY, x + TEXT_WIDTH - 42, y + 15, 42, 13)) {
            click();
            onlyReady = !onlyReady;
            page = 0;
            arrange();
        } else if (isOver(mouseX, mouseY, x + TEXT_WIDTH / 2 - 32, y + PAGES_Y - 2, 16, 12)) {
            turnPage(-1);
        } else if (isOver(mouseX, mouseY, x + TEXT_WIDTH / 2 + 16, y + PAGES_Y - 2, 16, 12)) {
            turnPage(1);
        }
        return true;
    }

    private void turnPage(int by) {
        int next = Mth.clamp(page + by, 0, pages() - 1);
        if (next == page) return;
        page = next;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isArcane() || scrollY == 0 || !isOver(mouseX, mouseY, pageX(), pageY(), PAGE_WIDTH, PAGE_HEIGHT)) return false;
        turnPage(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int width, int height, int button) {
        if (!isVisible()) return true;
        int[] b = bounds();
        if (isOver(mouseX, mouseY, b[0], b[1], b[2], b[3])) return false;
        return arcane || super.hasClickedOutside(mouseX, mouseY, left, top, width, height, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!isArcane()) return super.keyPressed(keyCode, scanCode, modifiers);
        ignoreText = false;
        if (minecraft.player.isSpectator()) return false;
        if (keyCode == 256) {
            if (!narrow) return false;
            setVisible(false);
            return true;
        }
        if (search.isFocused()) {
            search.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (minecraft.options.keyChat.matches(keyCode, scanCode)) {
            // As in the vanilla book: the chat key starts a search, without typing its own letter.
            ignoreText = true;
            search.setFocused(true);
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!isArcane()) return super.charTyped(codePoint, modifiers);
        return !ignoreText && search.charTyped(codePoint, modifiers);
    }
}
