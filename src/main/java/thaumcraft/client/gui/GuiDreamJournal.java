package thaumcraft.client.gui;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.lib.SoundsTC;

/**
 * The dream journal, drawn on the pages of the thaumonomicon: the dream next to the recipe of salis mundus, then
 * what the dream did with the dust.
 */
public class GuiDreamJournal extends Screen {
    private static final float SCALE = 1.3f;
    private static final int BOOK_WIDTH = (int) (256 * SCALE);
    private static final int BOOK_HEIGHT = (int) (181 * SCALE);
    private static final int TEXT_WIDTH = 138;
    private static final int BLACK = 0x000000;
    private static final int GRAY = 0x505050;
    private static final int RED = 0x6E1414;
    private static final int ARROW_Y = 212;
    private static final int PREV_X = 20;
    private static final int NEXT_X = 300;

    private boolean secondSpread = false;
    private ItemStack hovered = ItemStack.EMPTY;

    public GuiDreamJournal() {
        super(Component.translatable("item.thaumcraft.dream_journal"));
    }

    private int left() {
        return (width - BOOK_WIDTH) / 2;
    }

    private int top() {
        return (height - BOOK_HEIGHT) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderTransparentBackground(g);
        hovered = ItemStack.EMPTY;
        g.pose().pushPose();
        g.pose().translate(left(), top(), 0.0f);
        g.pose().scale(SCALE, SCALE, 1.0f);
        UtilsFX.blit(g, GuiResearchPage.tex1, 0, 0, 0, 0, 256, 181);
        g.pose().popPose();

        int textX = left() + 23;
        int middle = left() + 245;
        int y = top() + 18;
        float bob = Mth.sin(minecraft.player.tickCount / 3.0f) * 0.2f + 0.1f;
        if (secondSpread) {
            drawText(g, "dream_journal.dust", textX, y + 14, BLACK);
            drawBookshelf(g, middle, y, mx, my);
            drawText(g, "dream_journal.doubt", left() + 177, y + 150, RED);
            drawArrow(g, PREV_X, 0, bob);
        } else {
            drawTitle(g, textX, y);
            drawText(g, "dream_journal.dream", textX, y + 26, BLACK);
            drawRecipe(g, middle, y, mx, my);
            drawArrow(g, NEXT_X, 12, bob);
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    private void drawTitle(GuiGraphics g, int x, int y) {
        UtilsFX.blit(g, GuiResearchPage.tex1, x + 22, y - 8, 24, 184, 96, 4);
        UtilsFX.blit(g, GuiResearchPage.tex1, x + 22, y + 10, 24, 184, 96, 4);
        drawCentered(g, title, x + 70, y, 0x202020);
    }

    /** The text, wrapped to a page. An empty line of the text is half a line high. */
    private int drawText(GuiGraphics g, String key, int x, int y, int color) {
        for (FormattedCharSequence line : font.split(Component.translatable(key), TEXT_WIDTH)) {
            if (font.width(line) == 0) {
                y += font.lineHeight / 2 + 1;
                continue;
            }
            g.drawString(font, line, x, y, color, false);
            y += font.lineHeight;
        }
        return y;
    }

    private void drawCentered(GuiGraphics g, Component text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    /** The recipe as the thaumonomicon draws a shapeless one. */
    private void drawRecipe(GuiGraphics g, int x, int y, int mx, int my) {
        int gridY = y + 106;
        g.pose().pushPose();
        g.pose().translate(x, gridY, 0.0f);
        g.pose().scale(2.0f, 2.0f, 1.0f);
        UtilsFX.blit(g, GuiResearchPage.tex2, -26, -26, 60, 15, 51, 52);
        UtilsFX.blit(g, GuiResearchPage.tex2, -8, -46, 20, 3, 16, 16);
        g.pose().popPose();
        if (GuiResearchPage.findRecipe(Thaumcraft.id("salismundus")) instanceof Recipe<?> recipe) {
            ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
            drawCentered(g, result.getHoverName(), x, y, GRAY);
            drawStack(g, result, x - 8, gridY - 84, mx, my);
            List<Ingredient> items = recipe.getIngredients();
            for (int i = 0; i < items.size() && i < 9; ++i) {
                drawStack(g, GuiResearchPage.cycle(items.get(i), i), x - 40 + i % 3 * 32, gridY - 40 + i / 3 * 32, mx, my);
            }
        }
        int noteY = y + 168;
        for (FormattedCharSequence line : font.split(Component.translatable("dream_journal.recipe"), TEXT_WIDTH)) {
            g.drawString(font, line, x - font.width(line) / 2, noteY, GRAY, false);
            noteY += font.lineHeight + 1;
        }
    }

    /** Salis mundus on a bookshelf; the dream ends before showing what comes out. */
    private void drawBookshelf(GuiGraphics g, int x, int y, int mx, int my) {
        drawScaledStack(g, new ItemStack(ConfigItems.salisMundus.get()), x - 52, y + 36, 1.5f, mx, my);
        g.pose().pushPose();
        g.pose().translate(x - 25, y + 40, 0.0f);
        UtilsFX.blit(g, GuiResearchPage.tex2, 0, 0, 98, 82, 14, 16);
        g.pose().popPose();
        drawScaledStack(g, new ItemStack(Items.BOOKSHELF), x - 8, y + 58, 3.0f, mx, my);
        g.setColor(0.24f, 0.2f, 0.18f, 1.0f);
        g.blit(GuiResearchPage.dummyResearch, x, y + 20, 32, 32, 0, 0, 32, 32, 32, 32);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void drawStack(GuiGraphics g, ItemStack stack, int x, int y, int mx, int my) {
        drawScaledStack(g, stack, x, y, 1.0f, mx, my);
    }

    private void drawScaledStack(GuiGraphics g, ItemStack stack, int x, int y, float scale, int mx, int my) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        if (mx >= x && my >= y && mx < x + 16 * scale && my < y + 16 * scale) hovered = stack;
    }

    private void drawArrow(GuiGraphics g, int x, int u, float bob) {
        g.pose().pushPose();
        g.pose().translate(left() + x + 6, top() + ARROW_Y + 4, 0.0f);
        g.pose().scale(1.0f + bob, 1.0f + bob, 1.0f);
        UtilsFX.blit(g, GuiResearchPage.tex1, -6, -4, u, 184, 12, 8);
        g.pose().popPose();
    }

    private void turnTo(boolean second) {
        if (secondSpread == second) return;
        secondSpread = second;
        minecraft.player.playSound(SoundsTC.PAGE.get(), 0.66f, 1.0f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - left() - (secondSpread ? PREV_X : NEXT_X);
        double y = mouseY - top() - ARROW_Y;
        if (button == 0 && x >= -3 && y >= -3 && x < 15 && y < 11) {
            turnTo(!secondSpread);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) turnTo(scrollY < 0);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_PAGE_UP -> turnTo(false);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_PAGE_DOWN -> turnTo(true);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
