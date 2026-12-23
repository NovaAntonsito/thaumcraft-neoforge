package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.container.ContainerInfusionGuide;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.crafting.InfusionEnchantmentRecipe;
import thaumcraft.common.lib.crafting.InfusionPlan;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.network.misc.PacketInfusionGuideToServer;
import thaumcraft.common.registry.TCRecipes;
import thaumcraft.common.tiles.crafting.TileInfusionGuide;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;

/**
 * The infusion guide's book. Not in Thaumcraft.
 * <ul>
 * <li>Left page: the infusions the player knows, with how many of the ingredients they have.</li>
 * <li>Right page: the chosen one as it goes on the pedestals, the essentia it needs and the seal that confirms it.</li>
 * </ul>
 * Mostly numbers and colors: green is enough, orange is some, red is none. The words are in the tooltips. Confirming
 * closes the screen, so the player sees the ingredients fly. Drawn scaled down when the window is too small for it.
 */
public class GuiInfusionGuide extends AbstractContainerScreen<ContainerInfusionGuide> {
    private static final ResourceLocation BOOK = Thaumcraft.id("textures/gui/gui_researchbook.png");
    private static final ResourceLocation BASE = Thaumcraft.id("textures/gui/gui_base.png");
    /** The same seal in amber, for when some ingredients are missing. */
    private static final ResourceLocation SEAL_AMBER = Thaumcraft.id("textures/gui/gui_infusion_guide_seal.png");
    private static final String LANG = "tc.guide.";

    private static final int INK = 0xFF2B1D12;
    private static final int FADED = 0xFF8A6A45;
    private static final int RED_INK = 0xFF8E1F17;
    private static final int LINE = 0xFFB59A72;
    private static final int ENOUGH = 0xFF2F8F2A;
    private static final int SOME = 0xFFC77A12;
    private static final int NONE = 0xFFC0281E;

    /** From negligible to dangerous. */
    private static final int[] INSTABILITY = {0xFF2F8F2A, 0xFF5E8F1E, 0xFFB5890F, 0xFFC7661A, 0xFFB3261E, 0xFF7D1FA0};

    private static final int LEFT = 19;
    private static final int RIGHT = 219;
    private static final int PAGE = 167;
    private static final int TABS_Y = 33;
    private static final int LIST_Y = 51;
    private static final int ROW = 23;
    private static final int ROWS = 7;
    private static final int PAGER_Y = 223;
    private static final int RING_X = 281;
    private static final int RING_Y = 101;
    private static final int RING_RADIUS = 41;
    private static final int SUMMARY_X = 343;
    private static final int ASPECTS_Y = 163;
    private static final int SEAL_X = 340;
    private static final int SEAL_Y = 165;

    /** A known recipe with where its ingredients are. */
    private record Row(RecipeHolder<InfusionRecipe> holder, InfusionPlan plan) {
        InfusionRecipe recipe() {
            return holder.value();
        }

        boolean ready() {
            return plan.have() == plan.needed();
        }
    }

    private float fit = 1.0f;
    private final List<Row> rows = new ArrayList<>();
    private int ready;
    private boolean onlyReady;
    private int page;
    @Nullable
    private ResourceLocation selected;
    private boolean opened;
    @Nullable
    private TileInfusionMatrix matrix;
    private int pedestals;
    private int refresh;
    private int inventoryVersion = -1;
    /** The tooltip under the mouse this frame. */
    private List<Component> tip = List.of();

    public GuiInfusionGuide(ContainerInfusionGuide menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 418;
        imageHeight = 244;
    }

    @Override
    protected void init() {
        super.init();
        fit = Math.min(1.0f, Math.min(width / (float) (imageWidth + 4), height / (float) (imageHeight + 4)));
        leftPos = (int) ((width / fit - imageWidth) / 2);
        topPos = (int) ((height / fit - imageHeight) / 2);
        rebuild();
        if (!opened) {
            opened = true;
            if (minecraft.level.getBlockEntity(menu.pos) instanceof TileInfusionGuide guide) selected = guide.lastRecipe;
            minecraft.player.playSound(SoundsTC.PAGE.get(), 0.66f, 1.0f);
            keepSelected();
        }
    }

    // ---- what the screen shows ----

    @Override
    protected void containerTick() {
        super.containerTick();
        // The inventory answers at once; the altar and the research, once a second.
        if (++refresh >= 20 || minecraft.player.getInventory().getTimesChanged() != inventoryVersion) rebuild();
    }

    private void rebuild() {
        refresh = 0;
        Inventory inventory = minecraft.player.getInventory();
        inventoryVersion = inventory.getTimesChanged();
        matrix = TileInfusionGuide.findMatrix(minecraft.level, menu.pos);
        ItemStack central = ItemStack.EMPTY;
        List<ItemStack> outer = List.of();
        pedestals = 0;
        if (matrix != null) {
            BlockPos center = matrix.getBlockPos().below(2);
            central = TileInfusionGuide.onPedestal(minecraft.level, center);
            outer = TileInfusionGuide.outerPedestals(matrix).stream().map(p -> TileInfusionGuide.onPedestal(minecraft.level, p)).toList();
            pedestals = outer.size() + (minecraft.level.getBlockEntity(center) instanceof thaumcraft.common.tiles.crafting.TilePedestal ? 1 : 0);
        }
        rows.clear();
        for (RecipeHolder<InfusionRecipe> holder : minecraft.level.getRecipeManager().getAllRecipesFor(TCRecipes.INFUSION_TYPE.get())) {
            if (holder.value().isKnownBy(minecraft.player)) {
                rows.add(new Row(holder, InfusionPlan.of(holder.value(), central, outer, inventory.items)));
            }
        }
        rows.sort(Comparator.<Row>comparingInt(r -> r.plan.needed() - r.plan.have())
                .thenComparing(r -> r.plan.have() == 0).thenComparing(r -> name(r).getString()).thenComparing(r -> r.holder.id()));
        ready = (int) rows.stream().filter(Row::ready).count();
        keepSelected();
    }

    /** Keeps a recipe selected, and its page within the list. */
    private void keepSelected() {
        List<Row> shown = shown();
        if (shown.stream().noneMatch(r -> r.holder.id().equals(selected))) selected = shown.isEmpty() ? null : shown.get(0).holder.id();
        page = Mth.clamp(page, 0, pages() - 1);
    }

    private List<Row> shown() {
        return onlyReady ? rows.stream().filter(Row::ready).toList() : rows;
    }

    private int pages() {
        return Math.max(1, (shown().size() + ROWS - 1) / ROWS);
    }

    @Nullable
    private Row current() {
        return rows.stream().filter(r -> r.holder.id().equals(selected)).findFirst().orElse(null);
    }

    private static Component name(Row row) {
        return row.recipe() instanceof InfusionEnchantmentRecipe e
                ? Component.translatable("enchantment.infusion." + e.getEnchantment().name()) : icon(row).getHoverName();
    }

    /** What the recipe makes. An enchantment shows the item it would go on, or a book when the player has none. */
    private static ItemStack icon(Row row) {
        if (row.recipe() instanceof InfusionEnchantmentRecipe e) {
            if (row.plan.central().isEmpty()) return new ItemStack(Items.ENCHANTED_BOOK);
            ItemStack out = row.plan.central().copyWithCount(1);
            EnumInfusionEnchantment.addInfusionEnchantment(out, e.getEnchantment(), EnumInfusionEnchantment.getInfusionEnchantmentLevel(out, e.getEnchantment()) + 1);
            return out;
        }
        return row.recipe().getRecipeOutput(null, row.plan.central().isEmpty() ? TileInfusionGuide.display(row.recipe(), 0) : row.plan.central(), List.of());
    }

    /** The item of a need: the one that would be used, or the ones that fit in turns. */
    private ItemStack itemFor(Row row, int need) {
        InfusionPlan.Unit unit = row.plan.found[need];
        if (unit != null) return unit.stack().copyWithCount(1);
        Ingredient in = need == 0 ? row.recipe().getRecipeInput() : row.recipe().getComponents().get(need - 1);
        ItemStack[] options = in.getItems();
        return options.length == 0 ? ItemStack.EMPTY : options[(int) (net.minecraft.Util.getMillis() / 1000 % options.length)].copyWithCount(1);
    }

    private AspectList cost(Row row) {
        AspectList full = row.plan.central().isEmpty() ? row.recipe().getAspects()
                : row.recipe().getAspects(minecraft.player, row.plan.central(), List.of());
        float mult = matrix == null ? 1.0f : Math.max(0.5f, matrix.costMult);
        AspectList out = new AspectList();
        for (Aspect a : full.getAspects()) {
            if ((int) (full.getAmount(a) * mult) > 0) out.add(a, (int) (full.getAmount(a) * mult));
        }
        return out;
    }

    private static int color(int have, int need) {
        return have >= need ? ENOUGH : have > 0 ? SOME : NONE;
    }

    /** Why the seal cannot be pressed, or null when it can. */
    @Nullable
    private String problem(@Nullable Row row) {
        if (matrix == null) return "nomatrix";
        if (!(minecraft.level.getBlockEntity(matrix.getBlockPos().below(2)) instanceof thaumcraft.common.tiles.crafting.TilePedestal)) return "nocenter";
        if (matrix.crafting) return "crafting";
        if (minecraft.level.getBlockEntity(menu.pos) instanceof TileInfusionGuide guide && !guide.flying.isEmpty()) return "busy";
        return row == null || row.plan.have() == 0 ? "nothing" : null;
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        tip = List.of();
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1);
        super.render(g, (int) (mouseX / fit), (int) (mouseY / fit), partialTicks);
        g.pose().popPose();
        // Tooltips keep their normal size.
        if (!tip.isEmpty()) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    /** The dark veil covers the whole screen, not just the scaled part. */
    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().scale(1 / fit, 1 / fit, 1);
        super.renderTransparentBackground(g);
        g.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        UtilsFX.quad(g, BOOK, 0, 0, imageWidth, imageHeight, 4 / 512f, 508 / 512f, 0, 362 / 512f);
        drawList(g, mx, my);
        Row row = current();
        if (row != null) {
            drawHeader(g, row, mx, my);
            drawInstability(g, row, mx, my);
            drawRing(g, row, mx, my);
            drawSummary(g, row, mx, my);
            drawAspects(g, row, mx, my);
        }
        drawSeal(g, row, mx, my);
        g.pose().popPose();
    }

    private void drawList(GuiGraphics g, int mx, int my) {
        text(g, Component.translatable(LANG + "title"), LEFT, 15, INK);
        rule(g, LEFT, 26);
        tab(g, LEFT, 81, Component.translatable(LANG + "all", rows.size()), !onlyReady, RED_INK);
        tab(g, LEFT + 83, 84, Component.translatable(LANG + "ready", ready), onlyReady, ENOUGH);
        List<Row> shown = shown();
        if (shown.isEmpty()) {
            int y = LIST_Y + 12;
            for (FormattedCharSequence line : font.split(Component.translatable(LANG + (rows.isEmpty() ? "noneknown" : "noneready")), PAGE - 20)) {
                g.drawString(font, line, LEFT + (PAGE - font.width(line)) / 2, y, FADED, false);
                y += 10;
            }
        }
        for (int i = 0; i < ROWS && page * ROWS + i < shown.size(); i++) {
            Row row = shown.get(page * ROWS + i);
            int y = LIST_Y + i * ROW;
            boolean on = row.holder.id().equals(selected);
            if (on) {
                g.fill(LEFT, y, LEFT + PAGE, y + ROW - 1, 0x59D6A046);
                g.renderOutline(LEFT, y, PAGE, ROW - 1, RED_INK);
            } else if (over(mx, my, LEFT, y, PAGE, ROW - 1)) {
                g.fill(LEFT, y, LEFT + PAGE, y + ROW - 1, 0x26D6A046);
            }
            g.renderItem(icon(row), LEFT + 4, y + 3);
            String count = row.plan.have() + "/" + row.plan.needed();
            int w = font.width(count) + 5;
            int x = LEFT + PAGE - 3 - w;
            Component name = name(row);
            // The fortress helm keeps its name whatever is added to it, so that goes in a line of its own.
            Component addition = row.recipe().keepCentral ? ItemFortressArmor.getAddition(row.recipe().getRecipeOutput()) : null;
            int room = x - LEFT - 28;
            boolean cut;
            if (addition == null) {
                cut = UtilsFX.drawFitted(g, font, name.getString(), LEFT + 25, y + 11, room, 2, on ? RED_INK : INK);
            } else {
                cut = UtilsFX.drawFitted(g, font, name.getString(), LEFT + 25, y + 7, room, 1, on ? RED_INK : INK);
                UtilsFX.drawFitted(g, font, addition.getString(), LEFT + 25, y + 16, room, 1, FADED);
            }
            g.fill(x, y + 5, x + w, y + 16, color(row.plan.have(), row.plan.needed()));
            g.drawString(font, count, x + 3, y + 7, 0xFFFFFFFF, true);
            if (cut && over(mx, my, LEFT, y, PAGE, ROW - 1)) tip = List.of(name);
        }
        rule(g, LEFT, 216);
        String pages = (page + 1) + " / " + pages();
        text(g, Component.literal(pages), LEFT + (PAGE - font.width(pages)) / 2, PAGER_Y, FADED);
        if (page > 0) text(g, Component.literal("<").withStyle(ChatFormatting.BOLD), LEFT + 50, PAGER_Y, RED_INK);
        if (page < pages() - 1) text(g, Component.literal(">").withStyle(ChatFormatting.BOLD), LEFT + 112, PAGER_Y, RED_INK);
    }

    private void tab(GuiGraphics g, int x, int w, Component label, boolean on, int color) {
        if (on) g.fill(x, TABS_Y, x + w, TABS_Y + 13, color);
        else g.renderOutline(x, TABS_Y, w, 13, color);
        text(g, label, x + (w - font.width(label)) / 2, TABS_Y + 3, on ? 0xFFFFF3D6 : color);
    }

    private void drawHeader(GuiGraphics g, Row row, int mx, int my) {
        ItemStack out = icon(row);
        g.renderItem(out, RIGHT, 10);
        Component name = name(row);
        g.drawString(font, cut(name, PAGE - 21), RIGHT + 21, 14, RED_INK, false);
        rule(g, RIGHT, 32);
        if (over(mx, my, RIGHT, 10, PAGE, 18)) tip = getTooltipFromItem(minecraft, out);
    }

    /** The ingredients in a circle around the central item, like on the altar. Green frames are there, red ones are missing. */
    private void drawRing(GuiGraphics g, Row row, int mx, int my) {
        for (int i = 0; i < 72; i += 2) {
            int x = RING_X + Math.round(RING_RADIUS * Mth.cos(i * Mth.TWO_PI / 72));
            int y = RING_Y + Math.round(RING_RADIUS * Mth.sin(i * Mth.TWO_PI / 72));
            g.fill(x, y, x + 1, y + 1, LINE);
        }
        int n = row.recipe().getComponents().size();
        int slots = Math.max(8, n);
        for (int i = 0; i < slots; i++) {
            float angle = -Mth.HALF_PI + i * Mth.TWO_PI / slots;
            int x = RING_X + Math.round(RING_RADIUS * Mth.cos(angle));
            int y = RING_Y + Math.round(RING_RADIUS * Mth.sin(angle));
            if (i < n) {
                slot(g, row, i + 1, x, y, 11, mx, my);
            } else {
                g.fill(x - 9, y - 9, x + 9, y + 9, 0x60E6D6B4);
                g.renderOutline(x - 10, y - 10, 20, 20, 0x73B59A72);
            }
        }
        slot(g, row, 0, RING_X, RING_Y, 14, mx, my);
    }

    private void slot(GuiGraphics g, Row row, int need, int x, int y, int half, int mx, int my) {
        boolean has = row.plan.has(need);
        int frame = has ? ENOUGH : NONE;
        g.fill(x - half, y - half, x + half, y + half, frame);
        g.fill(x - half + 2, y - half + 2, x + half - 2, y + half - 2, has ? 0xFFDFE6BF : 0xFFF0CDB8);
        if (need == 0) g.renderOutline(x - half + 3, y - half + 3, 2 * half - 6, 2 * half - 6, frame);
        ItemStack stack = itemFor(row, need);
        if (stack.isEmpty()) {
            text(g, Component.literal("?"), x - 2, y - 4, NONE);
        } else {
            g.renderItem(stack, x - 8, y - 8);
            if (!has) {
                // Over the item, which is drawn high up.
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x - 8, y - 8, x + 8, y + 8, 0x80F0CDB8);
                g.pose().popPose();
            }
        }
        if (over(mx, my, x - half, y - half, 2 * half, 2 * half)) {
            List<Component> lines = new ArrayList<>(stack.isEmpty() ? List.of(Component.translatable(LANG + "anytool")) : getTooltipFromItem(minecraft, stack));
            if (!has) lines.add(Component.translatable(LANG + "missing").withStyle(ChatFormatting.RED));
            tip = lines;
        }
    }

    /** The instability in words, on a tag that goes from green to purple. Without an altar, that is what it says. */
    private void drawInstability(GuiGraphics g, Row row, int mx, int my) {
        String problem = problem(row);
        if ("nomatrix".equals(problem) || "nocenter".equals(problem)) {
            String s = cut(Component.translatable(LANG + problem), PAGE - 8);
            int w = font.width(s) + 7;
            g.fill(RIGHT + (PAGE - w) / 2, 36, RIGHT + (PAGE + w) / 2, 47, NONE);
            g.drawString(font, s, RIGHT + (PAGE - w) / 2 + 4, 38, 0xFFFFFFFF, true);
            return;
        }
        int level = Mth.clamp(row.recipe().getInstability(minecraft.player, row.plan.central(), List.of()) / 2, 0, 5);
        // The names carry the colors of the thaumonomicon's pages, too pale for a tag.
        String title = ChatFormatting.stripFormatting(Component.translatable("tc.inst").getString()).trim();
        String name = ChatFormatting.stripFormatting(Component.translatable("tc.inst." + level).getString());
        int x = RIGHT + (PAGE - font.width(title) - font.width(name) - 11) / 2;
        text(g, Component.literal(title), x, 38, INK);
        x += font.width(title) + 4;
        g.fill(x, 36, x + font.width(name) + 7, 47, INSTABILITY[level]);
        g.drawString(font, name, x + 4, 38, 0xFFFFFFFF, true);
        if (over(mx, my, RIGHT, 35, PAGE, 13)) tip = List.of(Component.translatable(LANG + "instability.tip"));
    }

    private void drawSummary(GuiGraphics g, Row row, int mx, int my) {
        int have = row.plan.have();
        int need = row.plan.needed();
        g.renderItem(new ItemStack(Items.BUNDLE), SUMMARY_X, 76);
        text(g, Component.literal(have + "/" + need).withStyle(ChatFormatting.BOLD), SUMMARY_X + 19, 81, color(have, need));
        g.renderItem(new ItemStack(ConfigBlocks.pedestalArcane.get()), SUMMARY_X, 101);
        text(g, Component.literal(need + "/" + pedestals).withStyle(ChatFormatting.BOLD), SUMMARY_X + 19, 106, pedestals >= need ? ENOUGH : NONE);
        if (over(mx, my, SUMMARY_X, 75, 45, 18)) {
            tip = List.of(Component.translatable(LANG + "items.tip", have, need));
        } else if (over(mx, my, SUMMARY_X, 100, 45, 18)) {
            tip = List.of(Component.translatable(LANG + "pedestals.tip", need, pedestals));
        }
    }

    /** Up to three aspects with wide bars; more go in two columns. */
    private void drawAspects(GuiGraphics g, Row row, int mx, int my) {
        rule(g, RIGHT, 156);
        AspectList cost = cost(row);
        Aspect[] aspects = cost.getAspects();
        boolean wide = aspects.length <= 3;
        for (int i = 0; i < Math.min(8, aspects.length); i++) {
            Aspect a = aspects[i];
            int need = cost.getAmount(a);
            int have = menu.amount(a);
            int color = color(have, need);
            int x = RIGHT + (wide ? 0 : i % 2 * 60);
            int y = ASPECTS_Y + (wide ? i * 22 : i / 2 * 17);
            int size = wide ? 18 : 14;
            g.fill(x, y, x + size, y + size, color);
            g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF1D1826);
            int c = UtilsFX.legibleColor(a);
            g.setColor(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, 1.0f);
            UtilsFX.quad(g, a.getImage(), x + 2, y + 2, x + size - 2, y + size - 2, 0, 1, 0, 1);
            g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            int bx = x + size + (wide ? 7 : 3);
            int bw = wide ? 88 : 40;
            int by = y + (wide ? 11 : 10);
            int bh = wide ? 5 : 3;
            g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFFA88B5E);
            g.fill(bx, by, bx + bw, by + bh, 0xFFCDB88F);
            g.fill(bx, by, bx + Math.round(bw * Math.min(1.0f, have / (float) need)), by + bh, color);
            if (wide) {
                text(g, Component.literal(have + "/" + need).withStyle(ChatFormatting.BOLD), bx, y + 1, color);
                if (have < need) {
                    Component less = Component.literal("-" + (need - have)).withStyle(ChatFormatting.BOLD);
                    text(g, less, bx + bw - font.width(less), y + 1, NONE);
                }
            } else {
                // The jars can hold thousands, and only what is needed matters here.
                text(g, Component.literal(Math.min(have, 999) + "/" + need), bx - 1, y, color);
            }
            if (over(mx, my, x, y, bx + bw - x, size)) {
                List<Component> lines = new ArrayList<>(List.of(a.getDisplayName(), a.getLocalizedDescription().withStyle(ChatFormatting.GRAY),
                        Component.translatable(LANG + "essentia.tip", have, need).withStyle(have >= need ? ChatFormatting.GREEN : ChatFormatting.RED)));
                tip = lines;
            }
        }
    }

    private void drawSeal(GuiGraphics g, @Nullable Row row, int mx, int my) {
        String problem = problem(row);
        boolean partial = row != null && !row.ready();
        boolean hover = over(mx, my, SEAL_X, SEAL_Y, 62, 60);
        if (problem != null) g.setColor(0.45f, 0.42f, 0.4f, 0.8f);
        else if (partial) g.setColor(1.0f, hover ? 1.0f : 0.9f, 0.45f, 1.0f);
        else if (!hover) g.setColor(0.9f, 0.9f, 0.9f, 1.0f);
        UtilsFX.quad(g, partial && problem == null ? SEAL_AMBER : BASE, SEAL_X, SEAL_Y, SEAL_X + 62, SEAL_Y + 60, 100 / 256f, 1.0f, 4 / 256f, 154 / 256f);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        Component label = Component.translatable(LANG + "confirm");
        int x = SEAL_X + 31 - font.width(label) / 2;
        g.drawString(font, label, x, SEAL_Y + (partial && problem == null ? 21 : 26), problem == null ? 0xFFFFF3D6 : 0xFFB8ADA0, true);
        if (partial && problem == null) {
            String n = row.plan.have() + "/" + row.plan.needed();
            g.drawString(font, n, SEAL_X + 31 - font.width(n) / 2, SEAL_Y + 32, 0xFFFFE3A1, true);
        }
        if (hover) {
            tip = List.of(problem != null ? Component.translatable(LANG + problem).withStyle(ChatFormatting.RED)
                    : Component.translatable(LANG + (partial ? "partial.tip" : "confirm.tip")));
        }
    }

    /** The text, or its start and "..." when it is too long. */
    private String cut(Component s, int room) {
        return font.width(s) <= room ? s.getString() : font.plainSubstrByWidth(s.getString(), room - font.width("...")) + "...";
    }

    private void text(GuiGraphics g, Component s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    /** A thin line across a page with a small red diamond in the middle. */
    private void rule(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + PAGE, y + 1, LINE);
        int c = x + PAGE / 2;
        for (int i = -3; i <= 3; i++) {
            int w = 3 - Math.abs(i);
            g.fill(c - w, y + i, c + w + 1, y + i + 1, RED_INK);
        }
    }

    // ---- input ----

    /** Points are from the corner of the book. */
    private static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private void turnTo(int to) {
        to = Mth.clamp(to, 0, pages() - 1);
        if (to != page) {
            page = to;
            minecraft.player.playSound(SoundsTC.PAGE.get(), 0.66f, 1.0f);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX / fit - leftPos;
        double my = mouseY / fit - topPos;
        if (button == 0) {
            boolean all = over(mx, my, LEFT, TABS_Y, 81, 13);
            if (all || over(mx, my, LEFT + 83, TABS_Y, 84, 13)) {
                if (onlyReady == all) {
                    onlyReady = !all;
                    page = 0;
                    minecraft.player.playSound(SoundsTC.PAGE.get(), 0.66f, 1.0f);
                    keepSelected();
                }
                return true;
            }
            if (over(mx, my, LEFT, LIST_Y, PAGE, ROWS * ROW)) {
                int i = page * ROWS + (int) (my - LIST_Y) / ROW;
                List<Row> shown = shown();
                if (i < shown.size()) {
                    selected = shown.get(i).holder.id();
                    minecraft.player.playSound(SoundsTC.CLACK.get(), 0.66f, 1.0f);
                }
                return true;
            }
            if (over(mx, my, LEFT + 44, PAGER_Y - 4, 20, 16)) {
                turnTo(page - 1);
                return true;
            }
            if (over(mx, my, LEFT + 106, PAGER_Y - 4, 20, 16)) {
                turnTo(page + 1);
                return true;
            }
            Row row = current();
            if (over(mx, my, SEAL_X, SEAL_Y, 62, 60)) {
                if (row != null && problem(row) == null) {
                    minecraft.player.playSound(SoundsTC.WRITE.get(), 0.66f, 1.0f);
                    // The server closes the screen once the ingredients are on their way.
                    PacketDistributor.sendToServer(new PacketInfusionGuideToServer(menu.containerId, row.holder.id()));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX / fit, mouseY / fit, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turnTo(page - (int) Math.signum(scrollY));
        return true;
    }
}
