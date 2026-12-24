package thaumcraft.client.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;

/**
 * Port of GuiArcaneWorkbench: shows the vis available and the cost, and makes the needed crystal slots glow.
 * The recipe book is not in the original.
 */
public class GuiArcaneWorkbench extends AbstractContainerScreen<ContainerArcaneWorkbench> implements RecipeUpdateListener {
    private static final ResourceLocation TEX = Thaumcraft.id("textures/gui/arcaneworkbench.png");
    private static final int BUTTON_X = 158;
    private static final int BUTTON_Y = 105;
    private final TileArcaneWorkbench tileEntity;
    private final ArcaneRecipeBook recipeBook = new ArcaneRecipeBook();
    private ImageButton bookButton;
    private boolean narrow;

    public GuiArcaneWorkbench(ContainerArcaneWorkbench menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        tileEntity = menu.getTile();
        imageHeight = 234;
        imageWidth = 190;
    }

    @Override
    protected void init() {
        super.init();
        narrow = width < ArcaneRecipeBook.minWidth(imageWidth);
        recipeBook.init(width, height, minecraft, narrow, menu);
        bookButton = addRenderableWidget(new ImageButton(0, 0, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, b -> {
            recipeBook.toggleVisibility();
            place();
        }));
        addWidget(recipeBook);
        place();
    }

    /** Makes room for the recipe book, which may have been opened, closed or turned to the Thaumcraft page. */
    private void place() {
        leftPos = recipeBook.updateScreenPosition(width, imageWidth);
        bookButton.setPosition(leftPos + BUTTON_X, topPos + BUTTON_Y);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        recipeBook.tick();
    }

    private boolean isCovered() {
        return narrow && recipeBook.isVisible();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (isCovered()) {
            renderBackground(graphics, mouseX, mouseY, partialTicks);
            recipeBook.render(graphics, mouseX, mouseY, partialTicks);
        } else {
            super.render(graphics, mouseX, mouseY, partialTicks);
            recipeBook.render(graphics, mouseX, mouseY, partialTicks);
            recipeBook.renderGhostRecipe(graphics, leftPos, topPos, true, partialTicks);
        }
        renderTooltip(graphics, mouseX, mouseY);
        recipeBook.renderTooltip(graphics, leftPos, topPos, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (recipeBook.mouseClicked(mouseX, mouseY, button)) {
            setFocused(recipeBook);
            place();
            return true;
        }
        return isCovered() || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return recipeBook.mouseScrolled(mouseX, mouseY, scrollX, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (recipeBook.keyPressed(keyCode, scanCode, modifiers)) {
            place();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return recipeBook.charTyped(codePoint, modifiers) || super.charTyped(codePoint, modifiers);
    }

    @Override
    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return !isCovered() && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button)
                && recipeBook.hasClickedOutside(mouseX, mouseY, left, top, imageWidth, imageHeight, button);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
        super.slotClicked(slot, slotId, button, type);
        recipeBook.slotClicked(slot);
    }

    @Override
    public void recipesUpdated() {
        recipeBook.recipesUpdated();
    }

    @Override
    public ArcaneRecipeBook getRecipeBookComponent() {
        return recipeBook;
    }

    /** The original drew no titles. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int var5 = leftPos;
        int var6 = topPos;
        RenderSystem.enableBlend();
        graphics.blit(TEX, var5, var6, 0, 0, imageWidth, imageHeight);
        int cost = 0;
        // What is in the grid, or else the recipe chosen in the book, still incomplete.
        IArcaneRecipe complete = menu.currentArcaneRecipe();
        IArcaneRecipe result = complete != null ? complete : recipeBook.selectedRecipe();
        AspectList crystals = null;
        // TODO: vis discount from casters and robes (CasterManager.getTotalVisDiscount).
        if (result != null) {
            cost = thaumcraft.common.anomaly.AnomalyModifiers.arcaneVis(minecraft != null ? minecraft.level : null, result.getVis());
            crystals = result.getCrystals();
        }
        if (crystals != null) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            int ticks = minecraft != null && minecraft.player != null ? minecraft.player.tickCount : 0;
            for (Aspect a : crystals.getAspects()) {
                int id = crystalSlot(a);
                if (id < 0) continue;
                boolean missing = menu.getSlot(10 + id).getItem().getCount() < crystals.getAmount(a);
                int col = missing ? 0xFF3C2C : a.getColor();
                graphics.setColor((col >> 16 & 255) / 255.0f, (col >> 8 & 255) / 255.0f, (col & 255) / 255.0f, missing ? 0.9f : 0.33f);
                graphics.pose().pushPose();
                graphics.pose().translate(var5 + ContainerArcaneWorkbench.xx[id] + 7.5f, var6 + ContainerArcaneWorkbench.yy[id] + 8.0f, 0.0f);
                graphics.pose().mulPose(Axis.ZP.rotationDegrees(id * 60 + ticks % 360 + partialTicks));
                graphics.pose().scale(0.5f, 0.5f, 1.0f);
                graphics.blit(TEX, -32, -32, 192, 0, 64, 64);
                graphics.pose().popPose();
            }
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.disableBlend();
        int vis = tileEntity.auraVisClient;
        graphics.drawCenteredString(font, cost > 0 ? vis + "/" + cost : String.valueOf(vis), var5 + 168, var6 + 38,
                cost > 0 ? ArcaneRecipeBook.lightColor(vis, cost) : 0xFFA9A9FF);
        if (complete != null && vis < cost && complete != recipeBook.selectedRecipe() && minecraft != null && minecraft.level != null) {
            // The result it would make, greyed out. The book draws the one of its own recipe.
            ItemStack ghost = complete.getResultItem(minecraft.level.registryAccess());
            graphics.renderItem(ghost, var5 + 160, var6 + 64);
            graphics.renderItemDecorations(font, ghost, var5 + 160, var6 + 64, "");
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.fill(var5 + 160, var6 + 64, var5 + 176, var6 + 80, 0xA8545454);
            graphics.pose().popPose();
        }
    }

    private static int crystalSlot(Aspect aspect) {
        for (int i = 0; i < ContainerArcaneWorkbench.CRYSTALS.length; i++) {
            if (ContainerArcaneWorkbench.CRYSTALS[i] == aspect) return i;
        }
        return -1;
    }
}
