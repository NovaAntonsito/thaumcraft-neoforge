package thaumcraft.client.gui;

import java.awt.Color;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.api.casters.IFocusElement.EnumUnitType;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.playerdata.PacketFocusNameToServer;
import thaumcraft.common.lib.network.playerdata.PacketFocusNodesToServer;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.crafting.FocusElementNode;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;

/**
 * The focal manipulator, drawn as a workbench instead of the original's bare icons. The spells, their costs and the
 * packets are the original's.
 * <ul>
 * <li>Left: the known parts by name, one tab per type. The ones that do not fit the selected place are dimmed.</li>
 * <li>Middle: the spell as a tree. Click or drag a part onto a place; drag the background to move a large tree.
 * With the backpack open, the player's inventory takes its place.</li>
 * <li>Right: the selected part, its settings and the button to remove it, or the part under the mouse in the list.</li>
 * <li>Bottom: complexity, costs, and the button to craft, which says what is missing.</li>
 * </ul>
 * The bench is larger than the smallest GUI sizes, so there it is drawn scaled down: mouse positions are converted to
 * its own scale before use.
 */
public class GuiFocalManipulator extends AbstractContainerScreen<ContainerFocalManipulator> {
    private static final ResourceLocation BENCH = Thaumcraft.id("textures/gui/gui_focalmanipulator.png");
    private static final ResourceLocation SYMBOLS = Thaumcraft.id("textures/gui/gui_wandtable.png");
    private static final ResourceLocation ICON_XP = Thaumcraft.id("textures/gui/costxp.png");
    private static final ResourceLocation ICON_VIS = Thaumcraft.id("textures/gui/costvis.png");
    static final ResourceLocation iMedium = Thaumcraft.id("textures/foci/_medium.png");
    static final ResourceLocation iEffect = Thaumcraft.id("textures/foci/_effect.png");
    private static final DecimalFormat DECIMALFORMAT = new DecimalFormat("#.##");
    private static final String LANG = "tc.focalmanipulator.";

    private static final int WHITE = 0xFFFFFF;
    private static final int LIGHT = 0xE6E2D6;
    private static final int DIM = 0x8F9A98;
    private static final int GOLD = 0xFFD477;
    private static final int RED = 0xFF8F7A;
    private static final int GREEN = 0x9BE27F;

    /** The three panels, relative to the bench. They are part of its texture. */
    private static final int PANEL_Y = 40;
    private static final int PANEL_HEIGHT = 172;
    private static final int LIST_X = 16;
    private static final int LIST_WIDTH = 118;
    private static final int TREE_X = 138;
    private static final int TREE_WIDTH = 168;
    private static final int INFO_X = 316;
    private static final int INFO_WIDTH = 118;
    private static final int NAME_X = 40;
    private static final int NAME_WIDTH = 300;
    private static final int BACKPACK_X = 344;
    private static final int BACKPACK_WIDTH = 96;
    private static final int COST_Y = 216;
    private static final int CRAFT_X = 318;
    private static final int CRAFT_WIDTH = 120;
    private static final int CRYSTALS_X = 202;
    private static final int CRYSTALS_WIDTH = 112;

    private static final int LIST_ROWS = 10;
    private static final int ROW_HEIGHT = 15;
    private static final int ROWS_Y = PANEL_Y + 18;
    private static final int TAB_WIDTH = 39;
    private static final int LEAF_GAP = 80;
    private static final int LEVEL_GAP = 40;
    private static final float MIN_ZOOM = 0.5f;
    private static final int SETTING_HEIGHT = 30;
    private static final int REMOVE_Y = PANEL_Y + PANEL_HEIGHT - 24;
    /** The tabs of the list, in the order a spell is built. */
    private static final EnumUnitType[] TABS = {EnumUnitType.MEDIUM, EnumUnitType.MOD, EnumUnitType.EFFECT};

    private final TileFocalManipulator table;
    private EditBox nameField;
    private float fit = 1.0f;
    private EnumUnitType tab = EnumUnitType.MEDIUM;
    private int firstRow;
    private boolean backpack;
    private boolean hadFocus;
    private int selectedNode = -1;
    /** The known parts of the open tab. */
    private final List<FocusNode> parts = new ArrayList<>();
    /** The part taken from the list with the button still down, and whether it has left its row. */
    @Nullable
    private FocusNode heldPart;
    private boolean dragging;
    private boolean panning;
    private float panX;
    private float panY;

    /** Where each node is, in tree pixels, the root at 0, 0. */
    private final Map<Integer, int[]> places = new HashMap<>();
    private float zoom = 1.0f;

    private int totalComplexity;
    private int maxComplexity;
    private int costXp;
    private int costVis;
    private float costCast;
    private final List<ItemStack> crystals = new ArrayList<>();
    /** Why the focus cannot be crafted yet, already translated. Null when it can. */
    @Nullable
    private String missing;

    public GuiFocalManipulator(ContainerFocalManipulator menu, Inventory inv, Component title) {
        super(menu, inv, title);
        table = menu.getTile();
        imageWidth = 456;
        imageHeight = 262;
        hadFocus = hasFocus();
        setBackpack(!hadFocus);
    }

    @Override
    protected void init() {
        super.init();
        fit = Math.min(1.0f, Math.min(width / (float) (imageWidth + 4), height / (float) (imageHeight + 4)));
        leftPos = (int) ((width / fit - imageWidth) / 2);
        topPos = (int) ((height / fit - imageHeight) / 2);
        nameField = new EditBox(font, leftPos + NAME_X + 7, topPos + 22, NAME_WIDTH - 14, 12, Component.empty());
        nameField.setTextColor(-1);
        nameField.setTextColorUneditable(-1);
        nameField.setBordered(false);
        nameField.setMaxLength(50);
        if (selectedNode < 0) selectNextEmpty();
        refresh(false);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!hasFocus()) {
            table.doGuiReset = false;
            if (!table.data.isEmpty() || !table.focusName.isEmpty()) {
                table.data.clear();
                table.focusName = "";
            }
            selectedNode = -1;
        } else if (table.doGuiReset || table.data.isEmpty() && table.vis <= 0.0f && !isDone()) {
            table.doGuiReset = false;
            startSpell();
        }
        if (hasFocus() != hadFocus) {
            hadFocus = !hadFocus;
            setBackpack(!hadFocus);
        }
        // Crystals and levels can change while the screen is open.
        refresh(false);
    }

    private boolean hasFocus() {
        return table.getItem(0).getItem() instanceof ItemFocus;
    }

    /** A focus that already carries a spell, with no new one started: the table has just crafted it. */
    private boolean isDone() {
        return hasFocus() && table.data.isEmpty() && ItemFocus.getPackage(table.getItem(0)) != null;
    }

    /** False while there is nothing to edit, or while the table is draining the vis of a craft. */
    private boolean canEdit() {
        return hasFocus() && !table.data.isEmpty() && table.vis <= 0.0f;
    }

    private void setBackpack(boolean open) {
        backpack = open;
        menu.showInventory = open;
    }

    private void setTab(EnumUnitType type) {
        if (tab != type) firstRow = 0;
        tab = type;
    }

    private static String text(String key, Object... args) {
        return I18n.get(LANG + key, args);
    }

    // ---- the spell ----

    private void startSpell() {
        table.data.clear();
        FocusElementNode root = new FocusElementNode();
        root.node = new FocusMediumRoot();
        root.target = true;
        root.trajectory = true;
        table.data.put(root.id, root);
        root.children = new int[]{addEmpty(root.id)};
        table.focusName = table.getItem(0).getHoverName().getString();
        panX = 0;
        panY = 0;
        selectNextEmpty();
        refresh(true);
    }

    private int nextId() {
        int id = 0;
        while (table.data.containsKey(id)) {
            ++id;
        }
        return id;
    }

    private int addEmpty(int parent) {
        FocusElementNode empty = new FocusElementNode();
        empty.id = nextId();
        empty.parent = parent;
        table.data.put(empty.id, empty);
        return empty.id;
    }

    /** The node and everything under it. */
    private List<FocusElementNode> branch(int id) {
        List<FocusElementNode> out = new ArrayList<>();
        FocusElementNode fn = table.data.get(id);
        if (fn != null) {
            out.add(fn);
            for (int child : fn.children) {
                out.addAll(branch(child));
            }
        }
        return out;
    }

    private void removeBranch(int id) {
        for (FocusElementNode fn : branch(id)) {
            table.data.remove(fn.id);
        }
    }

    private void replaceChild(int parent, int from, int to) {
        int[] children = table.data.get(parent).children;
        for (int i = 0; i < children.length; ++i) {
            if (children[i] == from) children[i] = to;
        }
        table.data.get(to).parent = parent;
    }

    private static boolean supplies(FocusNode parent, FocusNode part) {
        if (part.mustBeSupplied() == null) return false;
        for (FocusNode.EnumSupplyType type : part.mustBeSupplied()) {
            if (parent.canSupply(type)) return true;
        }
        return false;
    }

    /** Whether two parts cannot be in the same spell: an exclusive medium with any other, or an exclusive part twice. */
    private static boolean clash(FocusNode a, FocusNode b) {
        if (a instanceof FocusMediumRoot || b instanceof FocusMediumRoot) return false;
        if (!a.isExclusive() && !b.isExclusive()) return false;
        return a.getType() == EnumUnitType.MEDIUM && b.getType() == EnumUnitType.MEDIUM || a.getKey().equals(b.getKey());
    }

    /** Why a part cannot go in a place, already translated, or null when it can. */
    @Nullable
    private String blocked(FocusNode part, int id) {
        FocusElementNode place = table.data.get(id);
        if (place == null || place.parent < 0) return text("block.select");
        FocusNode parent = table.data.get(place.parent).node;
        if (!supplies(parent, part)) {
            return text(part.mustBeSupplied()[0] == FocusNode.EnumSupplyType.TARGET ? "block.target" : "block.trajectory");
        }
        List<FocusElementNode> replaced = branch(id);
        for (FocusElementNode fn : table.data.values()) {
            if (fn.node != null && !replaced.contains(fn) && clash(part, fn.node)) {
                return text("block.clash", I18n.get(fn.node.getUnlocalizedName()));
            }
        }
        return null;
    }

    /** Whether a branch still works under another part. */
    private boolean fits(FocusNode parent, int child) {
        FocusElementNode first = table.data.get(child);
        if (first.node != null && !supplies(parent, first.node)) return false;
        for (FocusElementNode fn : branch(child)) {
            if (fn.node != null && clash(parent, fn.node)) return false;
        }
        return true;
    }

    /**
     * Puts a part in a place of the tree. What hung from the old part stays if it still fits, and a modifier put on a
     * medium or an effect goes before it. The original always dropped the rest of the branch.
     */
    private void place(String key, int id) {
        FocusNode node = (FocusNode) FocusEngine.getElement(key);
        if (!canEdit() || node == null) return;
        if (blocked(node, id) != null) {
            minecraft.player.playSound(SoundsTC.CRAFTFAIL.get(), 0.33f, 1.0f);
            return;
        }
        FocusElementNode old = table.data.get(id);
        if (old.node != null && old.node.getKey().equals(key)) {
            selectedNode = id;
            return;
        }
        FocusElementNode fn = new FocusElementNode();
        fn.id = nextId();
        fn.node = node;
        fn.target = node.canSupply(FocusNode.EnumSupplyType.TARGET);
        fn.trajectory = node.canSupply(FocusNode.EnumSupplyType.TRAJECTORY);
        table.data.put(fn.id, fn);
        replaceChild(old.parent, id, fn.id);
        int[] hanging;
        if (old.node != null && node.getType() == EnumUnitType.MOD && old.node.getType() != EnumUnitType.MOD) {
            hanging = new int[]{id};
        } else {
            hanging = old.children;
            table.data.remove(id);
        }
        fn.children = new int[node instanceof FocusModSplit ? 2 : fn.target || fn.trajectory ? 1 : 0];
        for (int i = 0; i < Math.max(hanging.length, fn.children.length); ++i) {
            boolean keep = i < hanging.length && i < fn.children.length && fits(node, hanging[i]);
            if (i < hanging.length && !keep) removeBranch(hanging[i]);
            if (i >= fn.children.length) continue;
            fn.children[i] = keep ? hanging[i] : addEmpty(fn.id);
            table.data.get(fn.children[i]).parent = fn.id;
        }
        selectedNode = fn.id;
        selectNextEmpty();
        playButtonClick();
        refresh(true);
    }

    /** Empties a place. What was after a modifier moves up to it; the rest of the branch goes. */
    private void remove(int id) {
        FocusElementNode old = table.data.get(id);
        if (!canEdit() || old == null || old.parent < 0 || old.node == null) return;
        int next = -1;
        if (old.node.getType() == EnumUnitType.MOD) {
            FocusNode parent = table.data.get(old.parent).node;
            for (int child : old.children) {
                if (next < 0 && table.data.get(child).node != null && supplies(parent, table.data.get(child).node)) next = child;
            }
        }
        for (int child : old.children) {
            if (child != next) removeBranch(child);
        }
        if (next < 0) next = addEmpty(old.parent);
        replaceChild(old.parent, id, next);
        table.data.remove(id);
        select(next);
        playButtonClick();
        refresh(true);
    }

    private void select(int id) {
        selectedNode = id;
        FocusElementNode fn = table.data.get(id);
        if (fn == null || fn.parent < 0) return;
        if (fn.node != null) {
            setTab(fn.node.getType());
        } else {
            // The root gives the caster as a target, so an effect fits there too, but it is rarely what is wanted.
            FocusElementNode parent = table.data.get(fn.parent);
            setTab(parent.target && parent.parent >= 0 ? EnumUnitType.EFFECT : EnumUnitType.MEDIUM);
        }
    }

    private void selectNextEmpty() {
        for (FocusElementNode fn : branch(0)) {
            if (fn.node == null) {
                select(fn.id);
                return;
            }
        }
        if (selectedNode >= 0) select(selectedNode);
    }

    /** Works out the costs and what is missing, and with sync sends the spell to the server. */
    private void refresh(boolean sync) {
        if (selectedNode >= 0 && !table.data.containsKey(selectedNode)) selectedNode = -1;
        gatherParts();
        totalComplexity = 0;
        maxComplexity = table.getItem(0).getItem() instanceof ItemFocus focus ? focus.getMaxComplexity() : 0;
        crystals.clear();
        FocusElementNode empty = null;
        AspectList aspects = new AspectList();
        Map<String, Integer> count = new HashMap<>();
        for (FocusElementNode fn : table.data.values()) {
            if (fn.node == null) {
                empty = fn;
                continue;
            }
            int same = count.merge(fn.node.getKey(), 1, Integer::sum);
            fn.complexityMultiplier = 0.5f * (same + 1);
            totalComplexity += (int) (fn.node.getComplexity() * fn.complexityMultiplier);
            if (fn.node.getAspect() != null) aspects.add(fn.node.getAspect(), 1);
        }
        costCast = totalComplexity / 5.0f;
        costVis = totalComplexity * 10 + maxComplexity / 5;
        costXp = (int) Math.max(1L, Math.round(Math.sqrt(totalComplexity)));
        boolean carried = true;
        for (Aspect aspect : aspects.getAspects()) {
            if (aspect == null) continue;
            ItemStack crystal = ConfigItems.crystalEssence.get().makeCrystal(aspect, aspects.getAmount(aspect));
            crystals.add(crystal);
            carried &= InventoryUtils.isPlayerCarryingAmount(minecraft.player, crystal);
        }
        if (!hasFocus() || table.data.isEmpty()) {
            missing = text("missing.focus");
        } else if (empty != null) {
            FocusElementNode parent = table.data.get(empty.parent);
            missing = text(parent.target && parent.parent >= 0 ? "missing.effect" : "missing.medium");
        } else if (totalComplexity > maxComplexity) {
            missing = text("missing.complexity");
        } else if (!canPayXp()) {
            missing = text("missing.xp");
        } else if (!carried || crystals.isEmpty()) {
            missing = text("missing.crystals");
        } else {
            missing = null;
        }
        if (nameField != null && !nameField.getValue().equals(table.focusName)) nameField.setValue(table.focusName);
        if (sync) {
            PacketDistributor.sendToServer(new PacketFocusNodesToServer(table.getBlockPos(), table.data, table.focusName));
        }
    }

    private boolean canPayXp() {
        return costXp <= minecraft.player.experienceLevel || minecraft.player.getAbilities().instabuild;
    }

    private void gatherParts() {
        parts.clear();
        for (String key : FocusEngine.elements.keySet()) {
            if (FocusEngine.getElement(key) instanceof FocusNode node && !(node instanceof FocusMediumRoot) && node.getType() == tab
                    && node.mustBeSupplied() != null && ThaumcraftCapabilities.knowsResearchStrict(minecraft.player, node.getResearch())) {
                parts.add(node);
            }
        }
        firstRow = Mth.clamp(firstRow, 0, Math.max(0, parts.size() - LIST_ROWS));
    }

    /** What a part would add to the complexity in the selected place: repeated parts cost more. */
    private int addedComplexity(FocusNode part) {
        int same = 0;
        for (FocusElementNode fn : table.data.values()) {
            if (fn.id != selectedNode && fn.node != null && fn.node.getKey().equals(part.getKey())) ++same;
        }
        return (int) (part.getComplexity() * 0.5f * (same + 2));
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        int mx = (int) (mouseX / fit);
        int my = (int) (mouseY / fit);
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1);
        super.render(g, mx, my, partialTicks);
        if (heldPart != null && dragging) drawPart(g, heldPart, mx, my, partScale(heldPart, 20), 220, false, 300);
        g.pose().popPose();
        // Tooltips keep their normal size.
        List<String> tip = tooltipAt(mx, my);
        if (heldPart == null && !tip.isEmpty()) UtilsFX.drawCustomTooltip(g, font, tip, mouseX, mouseY, -99);
        ItemStack crystal = crystalAt(mx, my);
        if (crystal != null) g.renderTooltip(font, crystal, mouseX, mouseY);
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

    /** The panels draw their own titles. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        UtilsFX.quad(g, BENCH, x, y, x + imageWidth, y + imageHeight, 0, imageWidth / 512f, 0, imageHeight / 512f);
        drawTop(g, x, y, mx, my, partialTicks);
        drawList(g, x, y, mx, my);
        if (backpack) {
            drawBackpack(g, x, y);
        } else {
            drawTree(g, x, y, mx, my);
        }
        FocusNode hovered = heldPart != null ? heldPart : partAt(mx, my);
        FocusElementNode selected = table.data.get(selectedNode);
        boolean current = hovered != null && selected != null && selected.node != null && selected.node.getKey().equals(hovered.getKey());
        if (hovered != null && !current) {
            drawPartInfo(g, hovered, x + INFO_X, y + PANEL_Y);
        } else {
            drawNodeInfo(g, x + INFO_X, y + PANEL_Y, mx, my);
        }
        drawCosts(g, x, y, mx, my);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void drawTop(GuiGraphics g, int x, int y, int mx, int my, float partialTicks) {
        if (!table.data.isEmpty()) {
            nameField.render(g, mx, my, partialTicks);
            String hint = text("rename");
            if (canEdit() && !nameField.isFocused() && font.width(nameField.getValue()) + font.width(hint) + 24 < NAME_WIDTH) {
                right(g, hint, x + NAME_X + NAME_WIDTH - 6, y + 22, DIM);
            }
        }
        boolean over = overBackpack(mx, my);
        if (backpack || over) frame(g, x + BACKPACK_X, y + 16, BACKPACK_WIDTH, 20, backpack ? 0x998A5A1E : 0x40FFFFFF, backpack ? 0xFFFFD477 : 0xFF9FB3B4);
        g.renderItem(new ItemStack(Items.CHEST), x + BACKPACK_X + 4, y + 18);
        g.drawString(font, cut(text("backpack"), BACKPACK_WIDTH - 28), x + BACKPACK_X + 24, y + 22, LIGHT, true);
    }

    private void drawList(GuiGraphics g, int x, int y, int mx, int my) {
        for (int i = 0; i < TABS.length; ++i) {
            int tx = x + LIST_X + 1 + i * TAB_WIDTH;
            boolean open = TABS[i] == tab;
            g.fill(tx, y + PANEL_Y + 1, tx + TAB_WIDTH - 1, y + PANEL_Y + 15, open ? 0xFF8A5A1E : tabAt(mx, my) == TABS[i] ? 0xC05A7274 : 0x8C3C4C4E);
            g.fill(tx, y + PANEL_Y + 14, tx + TAB_WIDTH - 1, y + PANEL_Y + 15, open ? 0xFFFFD477 : 0xFF0A0D0E);
            centered(g, cut(text("tab." + tabName(TABS[i])), TAB_WIDTH - 3), tx + (TAB_WIDTH - 1) / 2, y + PANEL_Y + 4, open ? WHITE : DIM);
        }
        FocusNode over = partAt(mx, my);
        FocusElementNode selected = table.data.get(selectedNode);
        for (int i = 0; i < LIST_ROWS && firstRow + i < parts.size(); ++i) {
            FocusNode part = parts.get(firstRow + i);
            int ry = y + ROWS_Y + i * ROW_HEIGHT;
            boolean current = selected != null && selected.node != null && selected.node.getKey().equals(part.getKey());
            boolean usable = current || canEdit() && blocked(part, selectedNode) == null;
            if (current) {
                frame(g, x + LIST_X + 2, ry, LIST_WIDTH - 4, ROW_HEIGHT, 0x998A5A1E, 0xFFFFD477);
            } else if (part == over) {
                frame(g, x + LIST_X + 2, ry, LIST_WIDTH - 4, ROW_HEIGHT, 0x30FFFFFF, usable ? 0xFF9FB3B4 : 0xFF4A5557);
            }
            drawPart(g, part, x + LIST_X + 11, ry + 7, partScale(part, 13), usable ? 220 : 80, false);
            String cost = "+" + addedComplexity(part);
            g.drawString(font, cut(I18n.get(part.getUnlocalizedName()), LIST_WIDTH - 30 - font.width(cost)), x + LIST_X + 22, ry + 4, usable ? LIGHT : 0x66706F, true);
            if (!current) right(g, cost, x + LIST_X + LIST_WIDTH - 6, ry + 4, usable ? GOLD : 0x66706F);
        }
        if (parts.isEmpty()) paragraph(g, text("none"), x + LIST_X + 6, y + ROWS_Y + 4, LIST_WIDTH - 12, 6, DIM);
        if (parts.size() > LIST_ROWS) {
            int h = LIST_ROWS * ROW_HEIGHT;
            int knob = h * LIST_ROWS / parts.size();
            int ky = y + ROWS_Y + (h - knob) * firstRow / (parts.size() - LIST_ROWS);
            g.fill(x + LIST_X + LIST_WIDTH - 3, ky, x + LIST_X + LIST_WIDTH - 1, ky + knob, 0xFFC9973F);
        }
    }

    private void drawBackpack(GuiGraphics g, int x, int y) {
        int cx = x + TREE_X + TREE_WIDTH / 2;
        if (!hasFocus()) {
            centered(g, text("insert.0"), cx, y + PANEL_Y + 18, GREEN);
            centered(g, text("insert.1"), cx, y + PANEL_Y + 30, DIM);
            // Points at the focus slot.
            frame(g, x + 16, y + 16, 20, 20, 0x3078DC64, 0xFF9BE27F);
        } else {
            centered(g, text("backpack"), cx, y + PANEL_Y + 24, LIGHT);
        }
        for (Slot slot : menu.slots) {
            if (slot.index > 0) frame(g, x + slot.x - 1, y + slot.y - 1, 18, 18, 0xFF2A3638, 0xFF55696A);
        }
    }

    /** Places the branch from the left, each parent over the middle of its children. Returns the x of its top. */
    private int layout(int id, int depth, int[] nextLeaf) {
        FocusElementNode fn = table.data.get(id);
        int px;
        if (fn.children.length == 0) {
            px = nextLeaf[0];
            nextLeaf[0] += LEAF_GAP;
        } else {
            int sum = 0;
            for (int child : fn.children) {
                sum += layout(child, depth + 1, nextLeaf);
            }
            px = sum / fn.children.length;
        }
        places.put(id, new int[]{px, depth * LEVEL_GAP});
        return px;
    }

    /** Lays the tree out and picks the zoom that shows all of it, down to half size. */
    private void layoutTree() {
        places.clear();
        int rootX = layout(0, 0, new int[1]);
        int side = 78;
        int deep = 0;
        for (Map.Entry<Integer, int[]> e : places.entrySet()) {
            int[] at = e.getValue();
            at[0] -= rootX;
            side = Math.max(side, Math.abs(at[0]) + 38);
            deep = Math.max(deep, at[1]);
            // Kept for the tile, which stores the grid.
            table.data.get(e.getKey()).x = Math.round(at[0] / (LEAF_GAP / 2.0f));
            table.data.get(e.getKey()).y = at[1] / LEVEL_GAP;
        }
        float fitting = Math.min((TREE_WIDTH / 2.0f - 4) / side, treeHeight() / (deep + 40.0f));
        zoom = Mth.clamp(fitting, MIN_ZOOM, 1.0f);
        float overX = Math.max(0, side * zoom - TREE_WIDTH / 2.0f + 4);
        float overY = Math.max(0, (deep + 40) * zoom - treeHeight());
        panX = Mth.clamp(panX, -overX, overX);
        panY = Mth.clamp(panY, -overY, 0);
    }

    /** The space for the tree: the hint takes the bottom of the panel while something is missing. */
    private int treeHeight() {
        return PANEL_HEIGHT - 6 - (hasEmpty() ? 24 : 0);
    }

    private boolean hasEmpty() {
        return table.data.values().stream().anyMatch(fn -> fn.node == null);
    }

    private float treeOriginX() {
        return leftPos + TREE_X + TREE_WIDTH / 2.0f + panX;
    }

    private float treeOriginY() {
        return topPos + PANEL_Y + 4 + 15 * zoom + panY;
    }

    private void drawTree(GuiGraphics g, int x, int y, int mx, int my) {
        if (table.data.isEmpty()) {
            if (isDone()) {
                int cx = x + TREE_X + TREE_WIDTH / 2;
                g.pose().pushPose();
                g.pose().translate(cx - 24, y + PANEL_Y + 36, 0);
                g.pose().scale(3, 3, 1);
                g.renderItem(table.getItem(0), 0, 0);
                g.pose().popPose();
                centered(g, cut(table.getItem(0).getHoverName().getString(), TREE_WIDTH - 8), cx, y + PANEL_Y + 96, WHITE);
                centered(g, text("done"), cx, y + PANEL_Y + 110, GREEN);
            }
            return;
        }
        layoutTree();
        g.enableScissor((int) ((x + TREE_X + 1) * fit), (int) ((y + PANEL_Y + 1) * fit),
                (int) ((x + TREE_X + TREE_WIDTH - 1) * fit), (int) ((y + PANEL_Y + PANEL_HEIGHT - 1) * fit));
        int hover = nodeAt(mx, my);
        g.pose().pushPose();
        g.pose().translate(treeOriginX(), treeOriginY(), 0);
        g.pose().scale(zoom, zoom, 1);
        for (FocusElementNode fn : table.data.values()) {
            int[] at = places.get(fn.id);
            if (at == null) continue;
            int bottom = at[1] + (fn.children.length > 1 ? 20 : LEVEL_GAP - 14);
            if (fn.children.length > 0) g.fill(at[0] - 1, at[1] + 13, at[0] + 1, bottom, 0xFFC9973F);
            if (fn.children.length > 1) {
                int left = places.get(fn.children[0])[0];
                int right = places.get(fn.children[fn.children.length - 1])[0];
                g.fill(left - 1, bottom, right + 1, bottom + 2, 0xFFC9973F);
                for (int child : fn.children) {
                    int cx = places.get(child)[0];
                    g.fill(cx - 1, bottom, cx + 1, at[1] + LEVEL_GAP - 14, 0xFFC9973F);
                }
            }
        }
        for (FocusElementNode fn : table.data.values()) {
            int[] at = places.get(fn.id);
            if (at != null) drawNode(g, fn, at[0], at[1], fn.id == hover);
        }
        g.pose().popPose();
        g.disableScissor();
        FocusElementNode selected = table.data.get(selectedNode);
        if (hasEmpty() && canEdit()) {
            int cx = x + TREE_X + TREE_WIDTH / 2;
            int hy = y + PANEL_Y + PANEL_HEIGHT - 23;
            if (selected != null && selected.node == null) {
                centered(g, text("drop." + tabName(tab)), cx, hy, GREEN);
                centered(g, text("drop.click"), cx, hy + 11, DIM);
            } else {
                centered(g, missing == null ? "" : missing, cx, hy + 6, GREEN);
            }
        }
    }

    private void drawNode(GuiGraphics g, FocusElementNode fn, int cx, int cy, boolean hover) {
        boolean selected = fn.id == selectedNode;
        if (fn.node == null) {
            boolean bad = hover && heldPart != null && blocked(heldPart, fn.id) != null;
            int color = bad ? 0xFFFF8F7A : 0xFF9BE27F;
            g.fill(cx - 14, cy - 14, cx + 14, cy + 14, bad ? 0x40DC5040 : selected || hover ? 0x5078DC64 : 0x2078DC64);
            for (int i = -14; i < 14; i += 4) {
                g.fill(cx + i, cy - 14, cx + i + 2, cy - 13, color);
                g.fill(cx + i, cy + 13, cx + i + 2, cy + 14, color);
                g.fill(cx - 14, cy + i, cx - 13, cy + i + 2, color);
                g.fill(cx + 13, cy + i, cx + 14, cy + i + 2, color);
            }
            // What the part above gives: a target, a trajectory or both.
            FocusElementNode parent = table.data.get(fn.parent);
            int apart = parent.target && parent.trajectory ? 5 : 0;
            if (parent.target) symbol(g, cx - apart, cy, 152);
            if (parent.trajectory) symbol(g, cx + apart, cy, 168);
            return;
        }
        if (selected || hover && fn.parent >= 0) {
            boolean bad = hover && heldPart != null && blocked(heldPart, fn.id) != null;
            frame(g, cx - 15, cy - 15, 30, 30, selected ? 0x30FFD477 : 0x20FFFFFF, bad ? 0xFFFF8F7A : selected ? 0xFFFFD477 : 0xFF9FB3B4);
        }
        drawPart(g, fn.node, cx, cy, partScale(fn.node, 24), 220, false);
        String name = fn.parent < 0 ? text("you") : I18n.get(fn.node.getUnlocalizedName());
        if (places.values().stream().filter(at -> at[1] == cy).count() > 1) {
            if (fn.children.length == 0) centered(g, cut(name, LEAF_GAP - 4), cx, cy + 16, WHITE);
            return;
        }
        List<String> lines = UtilsFX.wrap(font, name, 64);
        if (lines.size() > 1) {
            g.drawString(font, lines.get(0), cx + 18, cy - 9, WHITE, true);
            g.drawString(font, cut(String.join(" ", lines.subList(1, lines.size())), 64), cx + 18, cy + 1, WHITE, true);
        } else {
            String note = fn.parent < 0 ? "" : fn.node instanceof FocusEffect ? strength(fn.node, fn)
                    : fn.node.getPowerMultiplier() == 1.0f ? "" : "x" + DECIMALFORMAT.format(fn.node.getPowerMultiplier());
            g.drawString(font, name, cx + 18, note.isEmpty() ? cy - 4 : cy - 9, WHITE, true);
            g.drawString(font, note, cx + 18, cy + 1, DIM, true);
        }
    }

    /** The damage or healing of an effect, or how much a part changes the effects under it. */
    private String strength(FocusNode node, @Nullable FocusElementNode placed) {
        float power = placed == null ? 1.0f : placed.getPower(table.data);
        if (node instanceof FocusEffect effect) {
            float damage = effect.getDamageForDisplay(power);
            if (damage > 0.0f) return text("damage", DECIMALFORMAT.format(damage));
            if (damage < 0.0f) return text("heal", DECIMALFORMAT.format(-damage));
            return power == 1.0f ? "" : text("power", DECIMALFORMAT.format(power));
        }
        return node.getPowerMultiplier() == 1.0f ? "" : text("power", DECIMALFORMAT.format(node.getPowerMultiplier()));
    }

    /** The part under the mouse in the list: what it does and what it costs. */
    private void drawPartInfo(GuiGraphics g, FocusNode part, int x, int y) {
        drawInfoTitle(g, part, text("type." + tabName(part.getType())), DIM, x, y);
        int ty = paragraph(g, I18n.get(part.getUnlocalizedText()), x, y + 34, INFO_WIDTH, 7, LIGHT) + 4;
        String strength = strength(part, null);
        if (!strength.isEmpty()) {
            g.drawString(font, strength, x, ty, RED, true);
            ty += 11;
        }
        g.drawString(font, text("adds", addedComplexity(part)), x, ty, GOLD, true);
        ty += 11;
        if (part.getAspect() != null) {
            g.drawString(font, cut(text("crystal", part.getAspect().getName()), INFO_WIDTH), x, ty, LIGHT, true);
            ty += 11;
        }
        String why = canEdit() ? blocked(part, selectedNode) : null;
        if (why != null) paragraph(g, why, x, ty + 2, INFO_WIDTH, Math.max(1, (y + PANEL_HEIGHT - 4 - ty) / 10), RED);
    }

    private void drawInfoTitle(GuiGraphics g, FocusNode part, String under, int color, int x, int y) {
        drawPart(g, part, x + 10, y + 15, partScale(part, 20), 220, false);
        List<String> lines = UtilsFX.wrap(font, I18n.get(part.getUnlocalizedName()), INFO_WIDTH - 24);
        g.drawString(font, cut(lines.get(0), INFO_WIDTH - 24), x + 24, y + 7, WHITE, true);
        if (lines.size() > 1) {
            g.drawString(font, cut(String.join(" ", lines.subList(1, lines.size())), INFO_WIDTH - 24), x + 24, y + 17, WHITE, true);
        } else {
            g.drawString(font, cut(under, INFO_WIDTH - 24), x + 24, y + 18, color, true);
        }
    }

    private List<NodeSetting> settings() {
        List<NodeSetting> out = new ArrayList<>();
        FocusElementNode fn = table.data.get(selectedNode);
        if (fn == null || fn.node == null) return out;
        for (String key : fn.node.getSettingList()) {
            NodeSetting setting = fn.node.getSetting(key);
            if (setting.getResearch() == null || ThaumcraftCapabilities.knowsResearchStrict(minecraft.player, setting.getResearch())) {
                out.add(setting);
            }
        }
        return out;
    }

    /** The selected node: its settings, what it does if there is room, and the button to remove it. */
    private void drawNodeInfo(GuiGraphics g, int x, int y, int mx, int my) {
        FocusElementNode fn = table.data.get(selectedNode);
        if (fn == null || fn.node == null) {
            paragraph(g, text(isDone() ? "help.done" : table.data.isEmpty() ? "help.focus" : "help.empty"), x, y + 8, INFO_WIDTH, 14, DIM);
            return;
        }
        String strength = strength(fn.node, fn);
        boolean type = strength.isEmpty();
        drawInfoTitle(g, fn.node, type ? text("type." + tabName(fn.node.getType())) : strength, type ? DIM : RED, x, y);
        int ty = y + 34;
        for (NodeSetting setting : settings()) {
            g.drawString(font, cut(setting.getLocalizedName(), INFO_WIDTH), x, ty, LIGHT, true);
            drawSetting(g, setting, x, ty + 11, mx, my);
            ty += SETTING_HEIGHT;
        }
        int room = (topPos + REMOVE_Y - 4 - ty) / 10;
        if (room > 0) paragraph(g, I18n.get(fn.node.getUnlocalizedText()), x, ty + 2, INFO_WIDTH, room, DIM);
        if (canEdit()) {
            boolean over = overRemove(mx, my);
            frame(g, x, topPos + REMOVE_Y, INFO_WIDTH, 18, over ? 0xFF8A382E : 0xFF6B2A22, 0xFFD9766A);
            centered(g, text("remove"), x + INFO_WIDTH / 2, topPos + REMOVE_Y + 5, 0xFFD9D2);
        }
    }

    private void drawSetting(GuiGraphics g, NodeSetting setting, int x, int y, int mx, int my) {
        for (int side = 0; side < 2; ++side) {
            int bx = x + side * (INFO_WIDTH - 14);
            boolean over = inside(mx, my, bx, y, 14, 13);
            frame(g, bx, y, 14, 13, over ? 0xFF66807F : 0xFF4A5C5E, 0xFF9FB3B4);
            g.fill(bx + 4, y + 6, bx + 10, y + 7, 0xFFFFFFFF);
            if (side == 1) g.fill(bx + 6, y + 4, bx + 8, y + 9, 0xFFFFFFFF);
        }
        String value = setting.getValueText();
        if (!(setting.getType() instanceof NodeSetting.NodeSettingIntRange range)) {
            centered(g, cut(value, INFO_WIDTH - 32), x + INFO_WIDTH / 2, y + 3, GOLD);
            return;
        }
        int steps = range.getMax() - range.getMin();
        int barX = x + 18;
        int barW = INFO_WIDTH - 54;
        right(g, value, x + INFO_WIDTH - 18, y + 3, GOLD);
        if (range.getMax() <= 5) {
            for (int i = 0; i < range.getMax(); ++i) {
                frame(g, barX + i * 10, y + 3, 8, 7, i < setting.getValue() ? 0xFFFFD477 : 0xFF1A2122, 0xFF8F7A45);
            }
        } else {
            frame(g, barX, y + 3, barW, 7, 0xFF1A2122, 0xFF8F7A45);
            int fill = Math.round((barW - 2) * (setting.getValue() - range.getMin()) / (float) steps);
            g.fill(barX + 1, y + 4, barX + 1 + Math.max(2, fill), y + 9, 0xFFFFD477);
        }
    }

    private void drawCosts(GuiGraphics g, int x, int y, int mx, int my) {
        int cy = y + COST_Y;
        boolean tooComplex = totalComplexity > maxComplexity;
        if (maxComplexity > 0 && !table.data.isEmpty()) {
            String amount = totalComplexity + "/" + maxComplexity;
            g.drawString(font, cut(text("complexity"), 104 - font.width(amount)), x + 22, cy + 5, LIGHT, true);
            right(g, amount, x + 128, cy + 5, tooComplex ? RED : GOLD);
            frame(g, x + 22, cy + 16, 106, 6, 0xFF1B120C, 0xFFB08A4C);
            g.fill(x + 23, cy + 17, x + 23 + 104 * Math.min(totalComplexity, maxComplexity) / maxComplexity, cy + 21, tooComplex ? 0xFFD9402C : 0xFFE0982C);
            RenderSystem.enableBlend();
            g.blit(ICON_XP, x + 134, cy + 6, 0, 0, 16, 16, 16, 16);
            g.drawString(font, "" + costXp, x + 151, cy + 10, canPayXp() ? 0xB6FF6A : RED, true);
            g.blit(ICON_VIS, x + 162, cy + 6, 0, 0, 16, 16, 16, 16);
            g.drawString(font, "" + (table.vis > 0.0f ? (int) table.vis : costVis), x + 179, cy + 10, 0x77FFFF, true);
        }
        for (int i = 0; i < crystals.size(); ++i) {
            ItemStack crystal = crystals.get(i);
            int ix = x + CRYSTALS_X + i * crystalGap();
            g.renderItem(crystal, ix, cy + 6);
            g.renderItemDecorations(font, crystal, ix, cy + 6);
            // While crafting they are already paid.
            if (table.vis <= 0.0f) mark(g, ix + 12, cy + 4, InventoryUtils.isPlayerCarryingAmount(minecraft.player, crystal));
        }
        int bx = x + CRAFT_X;
        int by = cy + 2;
        int mid = bx + CRAFT_WIDTH / 2;
        if (table.vis > 0.0f) {
            frame(g, bx, by, CRAFT_WIDTH, 24, 0xFF23323A, 0xFF77D8E8);
            float done = costVis <= 0 ? 0 : 1.0f - Mth.clamp(table.vis / costVis, 0.0f, 1.0f);
            g.fill(bx + 1, by + 1, bx + 1 + (int) ((CRAFT_WIDTH - 2) * done), by + 23, 0xFF2F6F80);
            centered(g, text("crafting"), mid, by + 8, WHITE);
        } else if (missing == null || isDone()) {
            frame(g, bx, by, CRAFT_WIDTH, 24, overCraft(mx, my) ? 0xFF3F8A3B : 0xFF2F6B2C, 0xFF9BE27F);
            centered(g, text(isDone() ? "again" : "craft"), mid, by + 8, WHITE);
        } else {
            frame(g, bx, by, CRAFT_WIDTH, 24, 0xFF3A3F40, 0xFF59605F);
            centered(g, text("craft"), mid, by + 3, 0x8B9190);
            centered(g, cut(missing, CRAFT_WIDTH - 4), mid, by + 13, RED);
        }
    }

    private int crystalGap() {
        return Math.min(24, (CRYSTALS_WIDTH - 26) / Math.max(1, crystals.size() - 1));
    }

    // ---- drawing helpers ----

    private static String tabName(EnumUnitType type) {
        return switch (type) {
            case MEDIUM -> "medium";
            case MOD -> "mod";
            default -> "effect";
        };
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, fill);
        g.renderOutline(x, y, w, h, border);
    }

    private String cut(String s, int max) {
        return font.width(s) <= max ? s : font.plainSubstrByWidth(s, max - font.width("...")).stripTrailing() + "...";
    }

    private void centered(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x - font.width(s) / 2, y, color, true);
    }

    private void right(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x - font.width(s), y, color, true);
    }

    /** Wrapped text, cut to a number of lines. Returns the y under it. */
    private int paragraph(GuiGraphics g, String s, int x, int y, int width, int maxLines, int color) {
        List<String> lines = UtilsFX.wrap(font, s, width);
        for (int i = 0; i < Math.min(lines.size(), maxLines); ++i) {
            boolean cut = i == maxLines - 1 && lines.size() > maxLines;
            g.drawString(font, cut ? cut(lines.get(i) + " " + lines.get(i + 1), width) : lines.get(i), x, y, color, true);
            y += 10;
        }
        return y;
    }

    /** One of the 16px symbols of the original texture (152 target, 168 trajectory), at half size. */
    private static void symbol(GuiGraphics g, int cx, int cy, int u) {
        UtilsFX.quad(g, SYMBOLS, cx - 4, cy - 4, cx + 4, cy + 4, u / 256f, (u + 16) / 256f, 240 / 256f, 1.0f);
    }

    /** A small tick or cross, over items. */
    private static void mark(GuiGraphics g, int x, int y, boolean ok) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        int color = ok ? 0xFF5FE050 : 0xFFFF5040;
        g.fill(x - 1, y - 1, x + 7, y + 6, 0xC0101416);
        for (int i = 0; i < 5; ++i) {
            if (ok) {
                int ty = i < 2 ? y + 2 + i : y + 5 - i;
                g.fill(x + i, ty - 1, x + i + 1, ty + 1, color);
            } else {
                g.fill(x + i, y + i, x + i + 1, y + i + 1, color);
                g.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, color);
            }
        }
        g.pose().popPose();
    }

    /** The scale that makes drawPart draw a part about size pixels wide. */
    private static float partScale(FocusNode part, int size) {
        return part.getType() == EnumUnitType.MOD ? size * 0.85f : size / 0.9f;
    }

    private static void drawPart(GuiGraphics g, FocusNode node, int x, int y, float scale, int bright, boolean mouseover, int z) {
        g.pose().pushPose();
        g.pose().translate(0, 0, z);
        drawPart(g, node, x, y, scale, bright, mouseover);
        g.pose().popPose();
    }

    /**
     * A focus part: its colored frame (medium or effect) and its icon on top.
     * bright dims the part (the research browser passes 50 for unknown research).
     */
    public static void drawPart(GuiGraphics g, FocusNode node, int x, int y, float scale, int bright, boolean mouseover) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0f);
        // As in the original this never matches (the root key is "ROOT"), so the root is drawn like any medium.
        boolean root = node.getType() == IFocusElement.EnumUnitType.MOD || node.getKey().equals("thaumcraft.ROOT");
        if (root) {
            scale *= 2.0f;
        }
        Color color = new Color(FocusEngine.getElementColor(node.getKey()));
        float r = color.getRed() / 255.0f;
        float gr = color.getGreen() / 255.0f;
        float b = color.getBlue() / 255.0f;
        switch (node.getType()) {
            case EFFECT -> UtilsFX.renderQuadCentered(g, iEffect, 1, 1, 0, (float) (scale * 0.9 + (mouseover ? 2 : 0)), r, gr, b, false, 1.0f);
            case MEDIUM -> {
                if (!root) {
                    UtilsFX.renderQuadCentered(g, iMedium, 1, 1, 0, (float) (scale * 0.9 + (mouseover ? 2 : 0)), r, gr, b, false, 1.0f);
                }
            }
            default -> {
            }
        }
        g.pose().translate(0.0f, 0.0f, 1.0f);
        float br = Math.min(1.0f, bright / 220.0f);
        ResourceLocation icon = FocusEngine.getElementIcon(node.getKey());
        if (icon != null) {
            UtilsFX.renderQuadCentered(g, icon, 1, 1, 0, scale / 2.0f + (mouseover ? 2 : 0), br, br, br, false, 1.0f);
        }
        g.pose().popPose();
    }

    // ---- what is under the mouse ----

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    private boolean overBackpack(int mx, int my) {
        return inside(mx, my, leftPos + BACKPACK_X, topPos + 16, BACKPACK_WIDTH, 20);
    }

    private boolean overCraft(int mx, int my) {
        return inside(mx, my, leftPos + CRAFT_X, topPos + COST_Y + 2, CRAFT_WIDTH, 24);
    }

    private boolean overRemove(int mx, int my) {
        return inside(mx, my, leftPos + INFO_X, topPos + REMOVE_Y, INFO_WIDTH, 18);
    }

    private boolean overTree(int mx, int my) {
        return !backpack && inside(mx, my, leftPos + TREE_X, topPos + PANEL_Y, TREE_WIDTH, PANEL_HEIGHT);
    }

    @Nullable
    private EnumUnitType tabAt(int mx, int my) {
        for (int i = 0; i < TABS.length; ++i) {
            if (inside(mx, my, leftPos + LIST_X + 1 + i * TAB_WIDTH, topPos + PANEL_Y + 1, TAB_WIDTH, 14)) return TABS[i];
        }
        return null;
    }

    @Nullable
    private FocusNode partAt(int mx, int my) {
        if (!inside(mx, my, leftPos + LIST_X + 1, topPos + ROWS_Y, LIST_WIDTH - 2, LIST_ROWS * ROW_HEIGHT)) return null;
        int i = firstRow + (my - topPos - ROWS_Y) / ROW_HEIGHT;
        return i < parts.size() ? parts.get(i) : null;
    }

    /** The place of the tree under the mouse, or -1. The root cannot be changed. */
    private int nodeAt(int mx, int my) {
        if (!overTree(mx, my)) return -1;
        float tx = (mx - treeOriginX()) / zoom;
        float ty = (my - treeOriginY()) / zoom;
        for (Map.Entry<Integer, int[]> e : places.entrySet()) {
            FocusElementNode fn = table.data.get(e.getKey());
            int[] at = e.getValue();
            if (fn != null && fn.parent >= 0 && Math.abs(tx - at[0]) <= 15 && Math.abs(ty - at[1]) <= 15) return fn.id;
        }
        return -1;
    }

    @Nullable
    private ItemStack crystalAt(int mx, int my) {
        for (int i = crystals.size() - 1; i >= 0; --i) {
            if (inside(mx, my, leftPos + CRYSTALS_X + i * crystalGap(), topPos + COST_Y + 6, 16, 16)) return crystals.get(i);
        }
        return null;
    }

    private List<String> tooltipAt(int mx, int my) {
        EnumUnitType overTab = tabAt(mx, my);
        if (overTab != null) return List.of(text("type." + tabName(overTab)), "\u00a77" + text("tab." + tabName(overTab) + ".help"));
        int cy = topPos + COST_Y;
        if (maxComplexity > 0 && !table.data.isEmpty()) {
            if (inside(mx, my, leftPos + 20, cy + 2, 110, 24)) return List.of(I18n.get("wandtable.text5"), "\u00a77" + text("complexity.help"));
            if (inside(mx, my, leftPos + 134, cy + 4, 27, 20)) return List.of(I18n.get("wandtable.text2"));
            if (inside(mx, my, leftPos + 162, cy + 4, 38, 20)) {
                return List.of(I18n.get("wandtable.text1"), "\u00a77" + I18n.get("item.Focus.cost1") + ": " + DECIMALFORMAT.format(costCast));
            }
        }
        FocusElementNode fn = table.data.get(nodeAt(mx, my));
        if (fn != null && fn.node != null && fn.id != selectedNode) {
            List<String> out = new ArrayList<>(List.of(I18n.get(fn.node.getUnlocalizedName())));
            String strength = strength(fn.node, fn);
            if (!strength.isEmpty()) out.add("\u00a7c" + strength);
            out.add("\u00a76" + I18n.get("focuspart.com") + (fn.complexityMultiplier > 1.0f ? "\u00a7c" : "") + " "
                    + (int) (fn.node.getComplexity() * fn.complexityMultiplier));
            return out;
        }
        FocusElementNode selected = table.data.get(selectedNode);
        if (selected != null && selected.node != null && partAt(mx, my) == null) {
            if (inside(mx, my, leftPos + INFO_X, topPos + PANEL_Y + 4, INFO_WIDTH, 26)) {
                return List.of(I18n.get(selected.node.getUnlocalizedName()), "\u00a77" + I18n.get(selected.node.getUnlocalizedText()));
            }
            List<NodeSetting> settings = settings();
            for (int i = 0; i < settings.size(); ++i) {
                String name = settings.get(i).getLocalizedName();
                if (font.width(name) > INFO_WIDTH && inside(mx, my, leftPos + INFO_X, topPos + PANEL_Y + 34 + i * SETTING_HEIGHT, INFO_WIDTH, 10)) return List.of(name);
            }
        }
        return List.of();
    }

    // ---- mouse ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double sx = mouseX / fit;
        double sy = mouseY / fit;
        int mx = (int) sx;
        int my = (int) sy;
        boolean named = !table.data.isEmpty() && inside(mx, my, leftPos + NAME_X, topPos + 16, NAME_WIDTH, 20) && table.vis <= 0.0f;
        nameField.setFocused(named);
        if (named) {
            nameField.mouseClicked(sx, Mth.clamp(sy, nameField.getY(), nameField.getY() + 8), button);
            return true;
        }
        if (button == 0 && overBackpack(mx, my)) {
            setBackpack(!backpack);
            playPress();
            return true;
        }
        int node = nodeAt(mx, my);
        if (node >= 0 && canEdit()) {
            if (button == 1) {
                remove(node);
            } else {
                select(node);
                refresh(false);
                playButtonClick();
            }
            return true;
        }
        if (button == 0) {
            EnumUnitType overTab = tabAt(mx, my);
            if (overTab != null) {
                setTab(overTab);
                refresh(false);
                playPress();
                return true;
            }
            FocusNode part = partAt(mx, my);
            if (part != null && canEdit()) {
                heldPart = part;
                dragging = false;
                return true;
            }
            if (canEdit() && partAt(mx, my) == null && clickInfo(mx, my)) return true;
            if (overCraft(mx, my) && isDone() && table.vis <= 0.0f) {
                playPress();
                startSpell();
                return true;
            }
            if (overCraft(mx, my) && missing == null && table.vis <= 0.0f) {
                playPress();
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                return true;
            }
            if (overTree(mx, my)) {
                panning = true;
                return true;
            }
        }
        return super.mouseClicked(sx, sy, button);
    }

    private boolean clickInfo(int mx, int my) {
        FocusElementNode fn = table.data.get(selectedNode);
        if (fn == null || fn.node == null) return false;
        if (overRemove(mx, my)) {
            remove(selectedNode);
            return true;
        }
        List<NodeSetting> settings = settings();
        for (int i = 0; i < settings.size(); ++i) {
            NodeSetting setting = settings.get(i);
            int x = leftPos + INFO_X;
            int y = topPos + PANEL_Y + 34 + i * SETTING_HEIGHT + 11;
            if (!inside(mx, my, x, y, INFO_WIDTH, 13)) continue;
            int before = setting.getValue();
            if (mx < x + 14) {
                setting.decrement();
            } else if (mx >= x + INFO_WIDTH - 14) {
                setting.increment();
            } else if (setting.getType() instanceof NodeSetting.NodeSettingIntRange range) {
                int at = mx - x - 18;
                int barW = INFO_WIDTH - 54;
                if (at < 0 || at >= barW) return true;
                setting.setValue(range.getMax() <= 5 ? Mth.clamp(at / 10 + 1, range.getMin(), range.getMax())
                        : range.getMin() + Math.round((range.getMax() - range.getMin()) * at / (barW - 1.0f)));
            }
            if (setting.getValue() != before) {
                playPress();
                refresh(true);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (heldPart != null) {
            if (partAt((int) (mouseX / fit), (int) (mouseY / fit)) != heldPart) dragging = true;
            return true;
        }
        if (panning) {
            panX += (float) (dragX / fit);
            panY += (float) (dragY / fit);
            return true;
        }
        return super.mouseDragged(mouseX / fit, mouseY / fit, button, dragX / fit, dragY / fit);
    }

    /** A part let go on its own row was a click, and goes to the selected place. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        int mx = (int) (mouseX / fit);
        int my = (int) (mouseY / fit);
        panning = false;
        if (heldPart != null) {
            FocusNode part = heldPart;
            heldPart = null;
            int to = dragging ? nodeAt(mx, my) : selectedNode;
            dragging = false;
            if (to >= 0) {
                // From the backpack view there is no tree to look at.
                setBackpack(false);
                place(part.getKey(), to);
            }
            return true;
        }
        return super.mouseReleased(mouseX / fit, mouseY / fit, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int mx = (int) (mouseX / fit);
        int my = (int) (mouseY / fit);
        if (inside(mx, my, leftPos + LIST_X, topPos + PANEL_Y, LIST_WIDTH, PANEL_HEIGHT)) {
            firstRow = Mth.clamp(firstRow - (int) Math.signum(scrollY), 0, Math.max(0, parts.size() - LIST_ROWS));
            return true;
        }
        return super.mouseScrolled(mouseX / fit, mouseY / fit, scrollX, scrollY);
    }

    // ---- keyboard: the name field takes every key while it has focus, so the inventory key does not close the GUI ----

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameField != null && nameField.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                nameField.setFocused(false);
                return true;
            }
            nameField.keyPressed(keyCode, scanCode, modifiers);
            nameChanged();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DELETE && !backpack) {
            remove(selectedNode);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (nameField != null && nameField.isFocused()) {
            nameField.charTyped(codePoint, modifiers);
            nameChanged();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void nameChanged() {
        if (!table.focusName.equals(nameField.getValue())) {
            table.focusName = nameField.getValue();
            PacketDistributor.sendToServer(new PacketFocusNameToServer(table.getBlockPos(), table.focusName));
        }
    }

    private void playButtonClick() {
        minecraft.player.playSound(SoundsTC.CLACK.get(), 0.4f, 1.0f);
    }

    private void playPress() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }
}
