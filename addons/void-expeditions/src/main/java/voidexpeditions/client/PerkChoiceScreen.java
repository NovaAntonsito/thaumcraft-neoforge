package voidexpeditions.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.common.lib.SoundsTC;
import voidexpeditions.network.ChoosePerkPayload;
import voidexpeditions.perk.Perk;
import voidexpeditions.perk.Perks;

/**
 * At a portal with a sigil: three gifts of the void, one to keep for the rest of the run, each in a brass ring open
 * on the horizon. They come up one after the other; the chosen one stays a moment after the rest are gone. Closing
 * the screen leaves the choice for the next time the portal is entered.
 */
public class PerkChoiceScreen extends GateScreen {
    private static final long APPEAR = 300L;
    private static final long STAGGER = 150L;
    private static final long LINGER = 450L;

    private final List<String> offered;
    private final int stage;
    private final int length;
    private final long opened = Util.getMillis();
    private int sounded;
    private int chosen = -1;
    private long chosenAt;

    public PerkChoiceScreen(List<String> offered, int stage, int length) {
        super(Component.translatable("voidexpeditions.perk.choose"));
        this.offered = List.copyOf(offered);
        this.stage = stage;
        this.length = length;
    }

    @Override
    public void tick() {
        if (chosen >= 0 && Util.getMillis() - chosenAt > LINGER) onClose();
    }

    private void choose(int i) {
        if (chosen >= 0) return;
        chosen = i;
        chosenAt = Util.getMillis();
        PacketDistributor.sendToServer(new ChoosePerkPayload(i));
        minecraft.player.playSound(SoundsTC.WAND.get(), 0.6f, 1.0f);
    }

    @Override
    protected void draw(GuiGraphics g) {
        title(g, title, W / 2, 16, GOLD);
        centered(g, Component.translatable("voidexpeditions.perk.next", stage + 1, length), W / 2, 30, PALE);

        long age = Util.getMillis() - opened;
        for (int i = 0; i < offered.size(); i++) {
            Perk perk = Perks.get(offered.get(i));
            float shown = Mth.clamp((age - i * STAGGER) / (float) APPEAR, 0.0f, 1.0f);
            if (perk == null || shown <= 0.0f || chosen >= 0 && chosen != i) continue;
            if (sounded <= i) {
                sounded = i + 1;
                minecraft.player.playSound(SoundsTC.PAGE.get(), 0.6f, 1.0f);
            }
            drawGift(g, perk, i, W / 2 + (int) ((i - (offered.size() - 1) / 2.0f) * 150.0f), shown);
        }
        drawHeld(g);
    }

    private void drawGift(GuiGraphics g, Perk perk, int i, int cx, float shown) {
        boolean ready = shown >= 1.0f && chosen < 0;
        boolean over = chosen == i || ready && area(cx - 68, 48, 136, 178, () -> choose(i));
        if (over) glow(g, cx, 96, 76);
        float size = 0.7f + 0.3f * Mth.sin(shown * Mth.HALF_PI);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, 96.0f, 0.0f);
        pose.scale(size, size, 1.0f);
        medallion(g, 0, 0);
        aspect(g, perk.aspect(), 0, 0, 48);
        pose.popPose();
        if (shown < 1.0f) return;

        part(g, Part.PLAQUE, cx - 68, 152);
        if (over) g.renderOutline(cx - 68, 152, 136, 74, 0xFF000000 | GOLD);
        title(g, name(perk), cx, 158, light(perk.category()));
        centered(g, Component.translatable("voidexpeditions.perk.category." + perk.category().name().toLowerCase(Locale.ROOT)), cx, 169, DIM);
        paragraph(g, perk.description(), cx, 182, 124, WHITE);
    }

    /** The gifts already held, with how many times each. */
    private void drawHeld(GuiGraphics g) {
        Map<Perk, Integer> held = new LinkedHashMap<>();
        run().perks.stream().map(Perks::get).filter(Objects::nonNull).forEach(p -> held.merge(p, 1, Integer::sum));
        if (held.isEmpty()) return;
        Component label = Component.translatable("voidexpeditions.perk.held");
        int x = W / 2 - (font.width(label) + 6 + held.size() * 26) / 2;
        g.drawString(font, label, x, 243, PALE);
        x += font.width(label) + 6 + 13;
        for (Map.Entry<Perk, Integer> e : held.entrySet()) {
            slot(g, x - 11, 236, 22, 22, false, false);
            aspect(g, e.getKey().aspect(), x, 247, 16);
            if (e.getValue() > 1) g.drawString(font, "×" + e.getValue(), x + 1, 250, GOLD);
            tooltipOver(x - 11, 236, 22, 22, name(e.getKey()));
            x += 26;
        }
    }
}
