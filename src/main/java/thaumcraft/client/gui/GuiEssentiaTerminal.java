package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerEssentiaTerminal;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.tiles.essentia.TileJarFillable;

/**
 * The essentia terminal screen. Not in Thaumcraft.
 * <ul>
 * <li>Left: the essentia on the network, searchable, with how full the jars holding each one are.</li>
 * <li>Middle: the selected one in a great jar.</li>
 * <li>Right: fill empty phials with it, and empty into the jars the filled phials the player carries.</li>
 * </ul>
 * Larger than the smallest GUI sizes, so there it is drawn scaled down, like the focal manipulator: mouse positions
 * are converted to its own scale before use. The background is built by tools/gen_terminal_gui.py.
 */
public class GuiEssentiaTerminal extends AbstractContainerScreen<ContainerEssentiaTerminal> {
    private static final ResourceLocation TEX = Thaumcraft.id("textures/gui/gui_essentia_terminal.png");
    private static final ResourceLocation GLOW = Thaumcraft.id("blocks/animatedglow");
    private static final String LANG = "tc.terminal.";

    private static final int WHITE = 0xFFFFFF;
    private static final int LIGHT = 0xE9E3D4;
    private static final int DIM = 0xA89C86;
    private static final int GOLD = 0xFFD477;

    private static final int LIST_X = 15;
    private static final int LIST_Y = 47;
    private static final int ROW_WIDTH = 119;
    private static final int ROW_HEIGHT = 20;
    private static final int ROWS = 9;
    private static final int TRACK_X = 135;
    private static final int JAR_CENTER = 219;
    private static final int JAR_X = 173;
    private static final int JAR_Y = 61;
    private static final int JAR_WIDTH = 92;
    private static final int JAR_HEIGHT = 122;
    /** The inside of the great jar, from under the cork to the bottom. */
    private static final int JAR_ROOM = 103;
    private static final int SIDE_X = 305;
    private static final int SIDE_WIDTH = 120;
    private static final int SLIDER_Y = 71;
    private static final int COUNT_Y = 84;
    private static final int FILL_Y = 105;
    private static final int PHIALS_Y = 154;
    private static final int PHIAL_ROWS = 3;
    private static final int EMPTY_Y = 214;
    private static final int BUTTON_HEIGHT = 18;

    private float fit = 1.0f;
    @Nullable
    private Aspect selected;
    private int count = 1;
    private int firstRow;
    private boolean draggingCount;
    private boolean draggingList;
    private EditBox searchField;
    /** The aspects shown, in list order, rebuilt each frame from the totals and the search. */
    private final List<Aspect> shown = new ArrayList<>();
    /** The phials the player carries, counted each frame: the empty ones, and the filled ones by aspect. */
    private int emptyPhials;
    private final Map<Aspect, Integer> filledPhials = new LinkedHashMap<>();

    public GuiEssentiaTerminal(ContainerEssentiaTerminal menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 444;
        imageHeight = 250;
    }

    @Override
    protected void init() {
        super.init();
        fit = Math.min(1.0f, Math.min(width / (float) (imageWidth + 4), height / (float) (imageHeight + 4)));
        leftPos = (int) ((width / fit - imageWidth) / 2);
        topPos = (int) ((height / fit - imageHeight) / 2);
        String search = searchField == null ? "" : searchField.getValue();
        searchField = new EditBox(font, leftPos + 33, topPos + 32, 98, 10, Component.translatable("tc.logistics.search"));
        searchField.setMaxLength(24);
        searchField.setBordered(false);
        searchField.setTextColor(WHITE);
        searchField.setValue(search);
    }

    // ---- what the screen shows ----

    private int amount(Aspect a) {
        return menu.amounts[ContainerEssentiaTerminal.ORDER.indexOf(a)];
    }

    private int jars(Aspect a) {
        return menu.jars[ContainerEssentiaTerminal.ORDER.indexOf(a)];
    }

    /** How full the jars holding an aspect are, from 0 to 1. */
    private float fullness(Aspect a) {
        return Mth.clamp(amount(a) / (float) (TileJarFillable.CAPACITY * Math.max(1, jars(a))), 0.0f, 1.0f);
    }

    /** The aspects with essentia on the network whose name or description match the search, by name; and the phials. */
    private void rebuild() {
        shown.clear();
        String q = searchField.getValue().toLowerCase(Locale.ROOT).trim();
        for (Aspect a : ContainerEssentiaTerminal.ORDER) {
            if (amount(a) <= 0) continue;
            if (!q.isEmpty() && !a.getName().toLowerCase(Locale.ROOT).contains(q)
                    && !a.getLocalizedDescription().getString().toLowerCase(Locale.ROOT).contains(q)) continue;
            shown.add(a);
        }
        shown.sort((x, y) -> x.getName().compareTo(y.getName()));
        firstRow = Mth.clamp(firstRow, 0, Math.max(0, shown.size() - ROWS));
        if (selected != null && amount(selected) <= 0) selected = null;
        if (selected == null && !shown.isEmpty()) select(shown.get(0));

        emptyPhials = 0;
        filledPhials.clear();
        ItemPhial phial = ConfigItems.phial.get();
        Inventory inv = minecraft.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(phial)) continue;
            AspectList al = phial.getAspects(s);
            if (al == null || al.size() == 0) {
                emptyPhials += s.getCount();
            } else {
                filledPhials.merge(al.getAspects()[0], s.getCount(), Integer::sum);
            }
        }
        count = Mth.clamp(count, 1, Math.max(1, maxPhials()));
    }

    private void select(Aspect a) {
        selected = a;
        count = 1;
    }

    /** How many phials can be filled with the selected aspect: by essentia and by empty phials carried. */
    private int maxPhials() {
        return selected == null ? 0 : Math.min(64, Math.min(emptyPhials, amount(selected) / ContainerEssentiaTerminal.PHIAL));
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        rebuild();
        int mx = (int) (mouseX / fit);
        int my = (int) (mouseY / fit);
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1);
        super.render(g, mx, my, partialTicks);
        g.pose().popPose();
        // Tooltips keep their normal size.
        Aspect over = aspectAt(mx, my);
        if (over != null) {
            int a = amount(over);
            g.renderComponentTooltip(font, List.of(over.getDisplayName(), over.getLocalizedDescription().withStyle(ChatFormatting.GRAY),
                    Component.translatable(LANG + "amount", a, a / ContainerEssentiaTerminal.PHIAL).withStyle(ChatFormatting.DARK_GRAY)), mouseX, mouseY);
        } else if (in(mx, my, SIDE_X, EMPTY_Y, SIDE_WIDTH, BUTTON_HEIGHT)) {
            g.renderTooltip(font, Component.translatable(LANG + "deposit.tip"), mouseX, mouseY);
        }
    }

    /** The dark veil covers the whole screen, not just the scaled part. */
    @Override
    public void renderTransparentBackground(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().scale(1 / fit, 1 / fit, 1);
        super.renderTransparentBackground(g);
        g.pose().popPose();
    }

    /** The panels draw their own titles. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mx, int my) {
        part(g, 0, 0, 0, 0, imageWidth, imageHeight);
        drawList(g, mx, my, partialTicks);
        drawJar(g);
        drawFill(g, mx, my);
        drawEmpty(g, mx, my);
    }

    private void drawList(GuiGraphics g, int mx, int my, float partialTicks) {
        text(g, Component.translatable(LANG + "essences"), 19, 17, GOLD);
        String jars = Component.translatable(LANG + "jars", menu.jarCount.get()).getString();
        text(g, Component.literal(jars), 133 - font.width(jars), 17, DIM);
        // The magnifying glass.
        int lx = leftPos + 22;
        int ly = topPos + 32;
        g.renderOutline(lx, ly, 5, 5, 0xFF000000 | DIM);
        g.fill(lx + 5, ly + 5, lx + 6, ly + 6, 0xFF000000 | DIM);
        g.fill(lx + 6, ly + 6, lx + 7, ly + 7, 0xFF000000 | DIM);
        searchField.render(g, mx, my, partialTicks);
        if (!searchField.isFocused() && searchField.getValue().isEmpty()) {
            text(g, Component.translatable("tc.logistics.search"), 33, 32, DIM);
        }
        for (int i = 0; i < ROWS && firstRow + i < shown.size(); i++) {
            Aspect a = shown.get(firstRow + i);
            int x = leftPos + LIST_X;
            int y = topPos + LIST_Y + i * ROW_HEIGHT;
            boolean on = a == selected;
            if (on) {
                g.fill(x, y, x + ROW_WIDTH, y + ROW_HEIGHT, 0x30FFD477);
                g.renderOutline(x, y, ROW_WIDTH, ROW_HEIGHT, 0xFF000000 | GOLD);
            } else if (a == aspectAt(mx, my)) {
                g.fill(x, y, x + ROW_WIDTH, y + ROW_HEIGHT, 0x20FFFFFF);
            }
            UtilsFX.drawTag(g, x + 3, y + 2, a, 0, 0);
            String n = "" + amount(a);
            int nx = ROW_WIDTH - 3 - font.width(n);
            text(g, Component.literal(font.plainSubstrByWidth(a.getName(), nx - 26)), LIST_X + 23, LIST_Y + i * ROW_HEIGHT + 3, on ? WHITE : LIGHT);
            text(g, Component.literal(n), LIST_X + nx, LIST_Y + i * ROW_HEIGHT + 3, on ? GOLD : LIGHT);
            int bar = ROW_WIDTH - 26;
            g.fill(x + 23, y + 13, x + 23 + bar, y + 17, 0xFF0C0810);
            g.fill(x + 23, y + 13, x + 23 + Math.max(1, Math.round(bar * fullness(a))), y + 17, 0xFF000000 | a.getColor());
        }
        if (shown.size() > ROWS) {
            int h = ROWS * ROW_HEIGHT;
            int knob = Math.max(12, h * ROWS / shown.size());
            int ky = topPos + LIST_Y + (h - knob) * firstRow / (shown.size() - ROWS);
            g.fill(leftPos + TRACK_X, topPos + LIST_Y, leftPos + TRACK_X + 3, topPos + LIST_Y + h, 0xFF0C0810);
            g.fill(leftPos + TRACK_X, ky, leftPos + TRACK_X + 3, ky + knob, 0xFFB07C26);
        }
    }

    private void drawJar(GuiGraphics g) {
        if (selected == null) {
            part(g, JAR_X, JAR_Y, 0, 256, JAR_WIDTH, JAR_HEIGHT);
            String key = menu.jarCount.get() == 0 ? "nojars" : searchField.getValue().isBlank() ? "empty" : "notfound";
            int y = topPos + 196;
            for (FormattedCharSequence line : font.split(Component.translatable(LANG + key), 134)) {
                g.drawString(font, line, leftPos + JAR_CENTER - font.width(line) / 2, y, LIGHT);
                y += 11;
            }
            return;
        }
        int color = selected.getColor();
        float red = ((color >> 16) & 0xFF) / 255f, green = ((color >> 8) & 0xFF) / 255f, blue = (color & 0xFF) / 255f;
        g.setColor(red, green, blue, 1.0f);
        part(g, 147, 11, 144, 256, 144, 226);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);

        // The essentia, in 16 pixel tiles from the bottom up; the glass goes over it.
        int level = Math.max(2, Math.round(JAR_ROOM * fullness(selected)));
        int bottom = topPos + JAR_Y + JAR_HEIGHT - 2;
        int right = leftPos + JAR_X + JAR_WIDTH - 2;
        TextureAtlasSprite icon = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(GLOW);
        g.enableScissor((int) ((leftPos + JAR_X + 2) * fit), (int) ((bottom - level) * fit), (int) (right * fit), (int) Math.ceil(bottom * fit));
        for (int y = bottom - 16; y > bottom - level - 16; y -= 16) {
            for (int x = leftPos + JAR_X + 2; x < right; x += 16) {
                g.blit(x, y, 0, 16, 16, icon, red, green, blue, 1.0f);
            }
        }
        g.fill(leftPos + JAR_X + 2, bottom - level, right, bottom - level + 1, 0x90FFFFFF);
        g.disableScissor();
        part(g, JAR_X, JAR_Y, 0, 256, JAR_WIDTH, JAR_HEIGHT);
        part(g, JAR_CENTER - 15, JAR_Y + 53, 96, 256, 30, 30);
        // Darkened, so that pale aspects can be read on the paper.
        g.setColor(red * 0.6f, green * 0.6f, blue * 0.6f, 1.0f);
        int ix = leftPos + JAR_CENTER - 11;
        int iy = topPos + JAR_Y + 57;
        UtilsFX.quad(g, selected.getImage(), ix, iy, ix + 22, iy + 22, 0, 1, 0, 1);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);

        centered(g, Component.literal(selected.getName()).withStyle(ChatFormatting.BOLD), 17, readable(color));
        centered(g, Component.literal(font.plainSubstrByWidth(selected.getLocalizedDescription().getString(), 136)), 29, DIM);
        int a = amount(selected);
        centered(g, Component.literal("" + a).withStyle(ChatFormatting.BOLD), 196, WHITE);
        centered(g, Component.translatable(LANG + "enough", a / ContainerEssentiaTerminal.PHIAL), 209, LIGHT);
        centered(g, Component.translatable(LANG + "injars", jars(selected)), 222, DIM);
    }

    private void drawFill(GuiGraphics g, int mx, int my) {
        text(g, Component.translatable(LANG + "fillphials"), SIDE_X, 17, GOLD);
        int max = maxPhials();
        // The phials about to be filled, then the ones that stay empty.
        ItemStack filled = selected == null ? ItemStack.EMPTY : ItemPhial.makeFilledPhial(selected);
        ItemStack empty = new ItemStack(ConfigItems.phial.get());
        for (int i = 0; i < Math.min(8, emptyPhials); i++) {
            g.renderItem(i < count && max > 0 ? filled : empty, leftPos + SIDE_X - 1 + i * 15, topPos + 30);
        }
        text(g, Component.translatable(LANG + "phials", emptyPhials), SIDE_X, 54, LIGHT);
        boolean on = max > 0;
        int x = leftPos + SIDE_X;
        int y = topPos + SLIDER_Y;
        g.fill(x, y, x + SIDE_WIDTH, y + 4, 0xFF0C0810);
        int knob = max > 1 ? (SIDE_WIDTH - 7) * (count - 1) / (max - 1) : 0;
        if (on) {
            g.fill(x, y, x + knob + 3, y + 4, 0xFF000000 | selected.getColor());
            part(g, SIDE_X + knob, SLIDER_Y - 4, 128, 256, 7, 12);
        }
        button(g, SIDE_X, COUNT_Y, 16, 16, Component.literal("-"), on && count > 1, mx, my);
        String n = "" + (on ? count : 0);
        text(g, Component.literal(n), 338 - font.width(n) / 2, COUNT_Y + 4, on ? WHITE : DIM);
        button(g, SIDE_X + 50, COUNT_Y, 16, 16, Component.literal("+"), on && count < max, mx, my);
        button(g, SIDE_X + 70, COUNT_Y, 50, 16, Component.translatable(LANG + "all"), on && count < max, mx, my);
        button(g, SIDE_X, FILL_Y, SIDE_WIDTH, BUTTON_HEIGHT, Component.translatable(LANG + "fill"), on, mx, my);
    }

    private void drawEmpty(GuiGraphics g, int mx, int my) {
        text(g, Component.translatable(LANG + "emptyphials"), SIDE_X, 143, GOLD);
        if (filledPhials.isEmpty()) {
            int y = topPos + PHIALS_Y + 6;
            for (FormattedCharSequence line : font.split(Component.translatable(LANG + "nophials"), SIDE_WIDTH)) {
                g.drawString(font, line, leftPos + SIDE_X, y, DIM);
                y += 11;
            }
        }
        int row = 0;
        for (Map.Entry<Aspect, Integer> e : filledPhials.entrySet()) {
            int y = PHIALS_Y + row * 18;
            if (++row == PHIAL_ROWS && filledPhials.size() > PHIAL_ROWS) {
                text(g, Component.translatable(LANG + "more", filledPhials.size() - PHIAL_ROWS + 1), SIDE_X + 18, y + 5, DIM);
                break;
            }
            g.renderItem(ItemPhial.makeFilledPhial(e.getKey()), leftPos + SIDE_X - 1, topPos + y);
            text(g, Component.literal(e.getKey().getName()), SIDE_X + 18, y + 5, LIGHT);
            String n = "x" + e.getValue();
            text(g, Component.literal(n), SIDE_X + SIDE_WIDTH - font.width(n), y + 5, LIGHT);
        }
        button(g, SIDE_X, EMPTY_Y, SIDE_WIDTH, BUTTON_HEIGHT, Component.translatable(LANG + "deposit"), !filledPhials.isEmpty(), mx, my);
    }

    /** A piece of the texture; x and y are inside the screen. */
    private void part(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        UtilsFX.quad(g, TEX, leftPos + x, topPos + y, leftPos + x + w, topPos + y + h, u / 512f, (u + w) / 512f, v / 512f, (v + h) / 512f);
    }

    private void text(GuiGraphics g, Component s, int x, int y, int color) {
        g.drawString(font, s, leftPos + x, topPos + y, color);
    }

    /** Centred under the great jar. */
    private void centered(GuiGraphics g, Component s, int y, int color) {
        text(g, s, JAR_CENTER - font.width(s) / 2, y, color);
    }

    /** Dark aspects, such as perditio, lightened enough to be read on the dark panel. */
    private static int readable(int color) {
        int top = Math.max((color >> 16) & 0xFF, Math.max((color >> 8) & 0xFF, color & 0xFF));
        if (top >= 0xA0) return color;
        int add = 0xA0 - top;
        return (((color >> 16) & 0xFF) + add) << 16 | (((color >> 8) & 0xFF) + add) << 8 | ((color & 0xFF) + add);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component label, boolean on, int mx, int my) {
        boolean over = on && in(mx, my, x, y, w, h);
        int bx = leftPos + x;
        int by = topPos + y;
        g.fill(bx, by, bx + w, by + h, 0xFF3A240A);
        g.fillGradient(bx + 1, by + 1, bx + w - 1, by + h - 1, on ? over ? 0xFFFFE08A : 0xFFE7BF62 : 0xFF4B4038, on ? over ? 0xFFD09A3C : 0xFFB07C26 : 0xFF3A312B);
        g.drawString(font, label, bx + (w - font.width(label) + 1) / 2, by + (h - 8) / 2, on ? 0x2B1604 : 0x8C8176, false);
    }

    // ---- input ----

    /** Whether a point is in a rectangle given from the corner of the screen. */
    private boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && my >= topPos + y && mx < leftPos + x + w && my < topPos + y + h;
    }

    @Nullable
    private Aspect aspectAt(double mx, double my) {
        if (!in(mx, my, LIST_X, LIST_Y, ROW_WIDTH, ROWS * ROW_HEIGHT)) return null;
        int i = firstRow + (int) (my - topPos - LIST_Y) / ROW_HEIGHT;
        return i < shown.size() ? shown.get(i) : null;
    }

    private void slideCount(double mx) {
        int max = maxPhials();
        count = 1 + Math.round(Mth.clamp((float) (mx - leftPos - SIDE_X - 3) / (SIDE_WIDTH - 7), 0.0f, 1.0f) * Math.max(0, max - 1));
    }

    private void slideList(double my) {
        firstRow = Math.round(Mth.clamp((float) (my - topPos - LIST_Y) / (ROWS * ROW_HEIGHT), 0.0f, 1.0f) * Math.max(0, shown.size() - ROWS));
    }

    private void send(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX / fit;
        double my = mouseY / fit;
        boolean search = in(mx, my, 18, 29, 116, 14);
        searchField.setFocused(search);
        if (search) {
            // A right click clears it.
            if (button == 1) searchField.setValue("");
            else searchField.mouseClicked(mx, searchField.getY() + 2, button);
            return true;
        }
        if (button != 0) return super.mouseClicked(mx, my, button);
        Aspect a = aspectAt(mx, my);
        if (a != null) {
            minecraft.player.playSound(SoundsTC.CLACK.get(), 0.66f, 1.0f);
            if (a != selected) select(a);
            return true;
        }
        if (shown.size() > ROWS && in(mx, my, TRACK_X - 1, LIST_Y, 6, ROWS * ROW_HEIGHT)) {
            draggingList = true;
            slideList(my);
            return true;
        }
        if (!filledPhials.isEmpty() && in(mx, my, SIDE_X, EMPTY_Y, SIDE_WIDTH, BUTTON_HEIGHT)) {
            click();
            send(ContainerEssentiaTerminal.DEPOSIT);
            return true;
        }
        int max = maxPhials();
        if (max > 0) {
            if (in(mx, my, SIDE_X, SLIDER_Y - 5, SIDE_WIDTH, 14)) {
                draggingCount = true;
                slideCount(mx);
                return true;
            }
            int before = count;
            if (in(mx, my, SIDE_X, COUNT_Y, 16, 16)) count = Math.max(1, count - 1);
            else if (in(mx, my, SIDE_X + 50, COUNT_Y, 16, 16)) count = Math.min(max, count + 1);
            else if (in(mx, my, SIDE_X + 70, COUNT_Y, 50, 16)) count = max;
            if (count != before) {
                click();
                return true;
            }
            if (in(mx, my, SIDE_X, FILL_Y, SIDE_WIDTH, BUTTON_HEIGHT)) {
                click();
                int n = Screen.hasShiftDown() ? max : Math.min(count, max);
                send(ContainerEssentiaTerminal.FILL + ContainerEssentiaTerminal.ORDER.indexOf(selected) * 64 + (n - 1));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingCount) {
            slideCount(mouseX / fit);
            return true;
        }
        if (draggingList) {
            slideList(mouseY / fit);
            return true;
        }
        return super.mouseDragged(mouseX / fit, mouseY / fit, button, dragX / fit, dragY / fit);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingCount = false;
        draggingList = false;
        return super.mouseReleased(mouseX / fit, mouseY / fit, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (in(mouseX / fit, mouseY / fit, 12, 10, 128, 228)) {
            firstRow = Mth.clamp(firstRow - (int) Math.signum(scrollY), 0, Math.max(0, shown.size() - ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX / fit, mouseY / fit, scrollX, scrollY);
    }

    // ---- the search field takes every key while it has focus, so the inventory key does not close the screen ----

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchField.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            searchField.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchField.isFocused()) {
            searchField.charTyped(codePoint, modifiers);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }
}
