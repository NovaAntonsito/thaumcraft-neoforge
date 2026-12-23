package voidexpeditions.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.network.BuyPayload;
import voidexpeditions.network.ConfigureTerminalPayload;
import voidexpeditions.perk.Perk;
import voidexpeditions.perk.Perks;
import voidexpeditions.run.Difficulty;
import voidexpeditions.run.Expeditions;
import voidexpeditions.run.RunLength;
import voidexpeditions.run.RunState;
import voidexpeditions.shop.Shop;

/**
 * The expedition terminal, as the void gate seen from the front: each of its sixteen segments is a gift the next run
 * can start with, and the horizon tells about the one lit. The difficulty and length are on the left; the shards, what
 * is already bought and the way to the {@link ShopScreen} on the right.
 */
public class TerminalScreen extends GateScreen {
    private static final ResourceLocation RING = VoidExpeditions.id("textures/gui/gate_ring.png");
    private static final ResourceLocation[] DIFFICULTY_ICONS = {
            Thaumcraft.id("textures/research/r_eldritchminor.png"),
            Thaumcraft.id("textures/research/r_fluxrift.png"),
            Thaumcraft.id("textures/research/r_eldritchmajor.png")};
    /** The segments painted on the ring. */
    private static final int SEGMENTS = 16;
    private static final int CX = 240;
    private static final int CY = 137;
    private static final int OUTER = 124;
    private static final int INNER = 88;
    private static final int ICONS = 107;
    private static final int LEFT = 8;
    private static final int RIGHT = 370;
    private static final int PANEL_Y = 16;

    private final BlockPos pos;
    private Difficulty difficulty;
    private int length;
    private final List<Perk> startPerks = new ArrayList<>();
    private int perkIndex;

    public TerminalScreen(BlockPos pos, Difficulty difficulty, int length) {
        super(Component.translatable("voidexpeditions.terminal.title"));
        this.pos = pos;
        this.difficulty = difficulty;
        this.length = length;
        for (Perk p : Perks.all()) {
            if (Shop.canStartWith(p) && startPerks.size() < SEGMENTS) startPerks.add(p);
        }
    }

    @Override
    protected void init() {
        int bought = startPerks.indexOf(Perks.get(run().nextStartPerk));
        if (bought >= 0) perkIndex = bought;
    }

    /** The gift lit on the ring. */
    Perk selectedPerk() {
        return startPerks.get(perkIndex);
    }

    void buy(Shop.Offer offer) {
        PacketDistributor.sendToServer(new BuyPayload(pos, offer.ordinal(), selectedPerk().id()));
        clack();
    }

    private void configure(Difficulty difficulty, int length) {
        this.difficulty = difficulty;
        this.length = length;
        PacketDistributor.sendToServer(new ConfigureTerminalPayload(pos, difficulty.ordinal(), length));
        clack();
    }

    @Override
    protected void draw(GuiGraphics g) {
        drawGate(g);
        drawSettings(g);
        drawLoadout(g);
    }

    /** Whether a point is on a segment; segment 0 is on top and the rest follow clockwise. */
    private static boolean onSegment(double x, double y, int i) {
        double dx = x - CX;
        double dy = y - CY;
        double r = Math.sqrt(dx * dx + dy * dy);
        if (r < INNER || r > OUTER) return false;
        double turn = Math.toDegrees(Math.atan2(dx, -dy)) / (360.0 / SEGMENTS);
        return Math.floorMod(Math.round(turn), SEGMENTS) == i;
    }

    private void drawGate(GuiGraphics g) {
        RenderSystem.enableBlend();
        g.blit(RING, CX - 128, CY - 128, 256, 256, 0.0f, 0.0f, 512, 512, 512, 512);

        int shown = perkIndex;
        for (int i = 0; i < startPerks.size(); i++) {
            int index = i;
            if (area((x, y) -> onSegment(x, y, index), () -> {
                perkIndex = index;
                clack();
            })) {
                shown = i;
            }
        }
        lightSegment(g, perkIndex, 1.0f);
        if (shown != perkIndex) lightSegment(g, shown, 0.5f);
        for (int i = 0; i < startPerks.size(); i++) {
            double a = Math.PI * 2.0 * i / SEGMENTS;
            aspect(g, startPerks.get(i).aspect(), CX + (int) Math.round(Math.sin(a) * ICONS), CY - (int) Math.round(Math.cos(a) * ICONS), 16);
        }

        Perk perk = startPerks.get(shown);
        centered(g, Component.translatable("voidexpeditions.shop.start_perk"), CX, 74, PALE);
        glow(g, CX, 103, 32);
        part(g, Part.DISC, CX - 16, 87);
        aspect(g, perk.aspect(), CX, 103, 24);
        title(g, name(perk), CX, 125, light(perk.category()));
        paragraph(g, perk.description(), CX, 138, 140, WHITE);
        // Once a gift is bought, the others can only be read about.
        String bought = run().nextStartPerk;
        if (bought.isEmpty() || bought.equals(perk.id())) {
            buyButton(g, Shop.Offer.START_PERK, CX, 176, 76, () -> buy(Shop.Offer.START_PERK));
        }
        if (bought.isEmpty()) {
            centered(g, Component.translatable("voidexpeditions.shop.cost", Shop.START_PERK), CX, 199, PALE);
        }
    }

    private void lightSegment(GuiGraphics g, int i, float alpha) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(CX, CY, 0.0f);
        pose.mulPose(Axis.ZP.rotationDegrees(i * 360.0f / SEGMENTS));
        g.setColor(1.0f, 1.0f, 1.0f, alpha);
        part(g, Part.LIT_SEGMENT, -32, -128);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        pose.popPose();
    }

    private void drawSettings(GuiGraphics g) {
        int cx = LEFT + 51;
        part(g, Part.SIDE_PANEL, LEFT, PANEL_Y);
        centered(g, Component.translatable("voidexpeditions.terminal.difficulty"), cx, 25, GOLD);
        for (Difficulty d : Difficulty.values()) {
            String key = "voidexpeditions.difficulty." + d.name().toLowerCase(Locale.ROOT);
            int y = 38 + d.ordinal() * 27;
            boolean on = d == difficulty;
            slot(g, LEFT + 7, y, 88, 24, on, area(LEFT + 7, y, 88, 24, () -> configure(d, length)));
            picture(g, DIFFICULTY_ICONS[d.ordinal()], LEFT + 10, y + 2, 20);
            g.drawString(font, Component.translatable(key), LEFT + 33, y + 8, on ? WHITE : DIM);
            tooltipOver(LEFT + 7, y, 88, 24, Component.translatable(key + ".desc"));
        }

        centered(g, Component.translatable("voidexpeditions.terminal.length"), cx, 128, GOLD);
        for (int i = 0; i < RunLength.OPTIONS.length; i++) {
            int n = RunLength.OPTIONS[i];
            int x = LEFT + 9 + i * 29;
            boolean on = n == length;
            slot(g, x, 140, 26, 20, on, area(x, 140, 26, 20, () -> configure(difficulty, n)));
            centered(g, Component.literal(Integer.toString(n)), x + 13, 146, on ? WHITE : DIM);
        }
        tooltipOver(LEFT + 9, 140, 84, 20, Component.translatable("voidexpeditions.terminal.length.desc"));

        centered(g, Component.translatable("voidexpeditions.terminal.reward"), cx, 174, GOLD);
        shardCount(g, "×" + difficulty.shardsPerEncounter * length, cx, 190, WHITE);
        tooltipOver(LEFT + 7, 172, 88, 30, Component.translatable("voidexpeditions.terminal.reward.desc"));

        centered(g, Component.translatable("voidexpeditions.terminal.runs"), cx, 216, GOLD);
        int left = Math.max(0, run().runsLeft(minecraft.level.getDayTime() / 24000L));
        for (int i = 0; i < Expeditions.RUNS_PER_DAY; i++) {
            int x = cx - Expeditions.RUNS_PER_DAY * 9 + i * 18 + 4;
            slot(g, x, 230, 10, 10, i < left, false);
        }
        tooltipOver(LEFT + 7, 214, 88, 30, Component.translatable("voidexpeditions.terminal.hint"));
    }

    private void drawLoadout(GuiGraphics g) {
        int cx = RIGHT + 51;
        part(g, Part.SIDE_PANEL, RIGHT, PANEL_Y);
        centered(g, Component.translatable("voidexpeditions.terminal.shards"), cx, 25, GOLD);
        shardCount(g, Integer.toString(shards()), cx, 43, WHITE);

        centered(g, Component.translatable("voidexpeditions.terminal.loadout"), cx, 74, GOLD);
        RunState run = run();
        Perk gift = Perks.get(run.nextStartPerk);
        loadoutRow(g, 86, Shop.Offer.EXTRA_LIFE, Component.translatable("voidexpeditions.shop.extra_life"));
        loadoutRow(g, 112, Shop.Offer.RANDOM_FOCUS, Component.translatable("voidexpeditions.shop.focus.short"));
        loadoutRow(g, 138, Shop.Offer.START_PERK, Component.translatable("voidexpeditions.shop.start_perk.short"));
        aspect(g, Aspect.LIFE, RIGHT + 19, 98, 16);
        picture(g, FOCUS, RIGHT + 11, 116, 16);
        aspect(g, gift != null ? gift.aspect() : selectedPerk().aspect(), RIGHT + 19, 150, 16);
        if (gift != null) tooltipOver(RIGHT + 7, 138, 88, 23, name(gift));

        boolean over = area(RIGHT + 7, 178, 88, 66, () -> {
            clack();
            minecraft.setScreen(new ShopScreen(this));
        });
        slot(g, RIGHT + 7, 178, 88, 66, true, false);
        if (over) glow(g, cx, 201, 30);
        shard(g, cx - 16, 184, 32);
        title(g, Component.translatable("voidexpeditions.terminal.shop"), cx, 225, over ? WHITE : CREAM);
    }

    private void loadoutRow(GuiGraphics g, int y, Shop.Offer offer, Component label) {
        boolean owned = owned(offer);
        slot(g, RIGHT + 7, y, 88, 23, false, false);
        g.drawString(font, label, RIGHT + 30, y + 3, owned ? WHITE : DIM);
        g.drawString(font, Component.translatable(owned ? "voidexpeditions.shop.ready" : "voidexpeditions.shop.not_bought"),
                RIGHT + 30, y + 13, owned ? GREEN : 0x7A6C96);
    }
}
