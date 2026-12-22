package voidexpeditions.client.gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import voidexpeditions.block.ExpeditionTerminalBlockEntity;
import voidexpeditions.block.GateStructure;
import voidexpeditions.block.GateTimeline;
import voidexpeditions.client.gate.GateModel.Material;
import voidexpeditions.client.gate.GateModel.Part;
import voidexpeditions.registry.VEBlocks;

/**
 * Draws the terminal and, once it is linked, the whole round gate before it: the blocks of a formed gate are
 * invisible. {@link GateTimeline} says when each step of the forming happens.
 */
public class GateRenderer implements BlockEntityRenderer<ExpeditionTerminalBlockEntity> {
    /** The energy: grey with a touch of violet. */
    private static final int ENERGY = 0xA193B8;
    private static final int GLYPH = 0xD2C8DE;
    private static final Material[] MATERIALS = Material.values();

    private final BlockRenderDispatcher blocks;

    public GateRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(ExpeditionTerminalBlockEntity terminal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = terminal.getLevel();
        if (level == null) return;
        BlockPos center = terminal.getGateCenter();
        if (center == null) {
            drawBlock(terminal.getBlockState(), pose, buffers, light, 0);
            return;
        }
        // Seconds since the forming began, and seconds of the world for what moves forever.
        float t = terminal.getSecondsFormed(partialTick);
        float world = (float) ((level.getGameTime() % 1728000L + (double) partialTick) / 20.0);
        BlockPos pos = terminal.getBlockPos();
        float yaw = (float) Mth.atan2(pos.getX() - center.getX(), pos.getZ() - center.getZ());

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotation(yaw));
        terminal(terminal.getBlockState(), t, world, pose, buffers, light);
        pose.popPose();

        pose.pushPose();
        pose.translate(center.getX() - pos.getX() + 0.5, center.getY() - pos.getY() + 0.5, center.getZ() - pos.getZ() + 0.5);
        pose.mulPose(Axis.YP.rotation(yaw));
        ring(level, center, yaw, t, world, pose, buffers, LevelRenderer.getLightColor(level, center));
        horizon(t, pose, buffers);
        burst(t, pose, buffers);
        pose.popPose();
    }

    // ------------------------------------------------------------------ the ring

    private void ring(Level level, BlockPos center, float yaw, float t, float world, PoseStack pose, MultiBufferSource buffers, int light) {
        float[] formed = new float[GateModel.SEGMENTS];
        boolean blocksLeft = false;
        for (int i = 0; i < formed.length; i++) {
            float start = GateTimeline.form(i);
            formed[i] = smooth(start, start + GateTimeline.FORM_LENGTH, t);
            blocksLeft |= formed[i] < 1;
        }
        if (blocksLeft) blocks(level, center, yaw, t, formed, pose, buffers, light);

        float turn = turn(t);
        float spin = -Mth.PI * 1.5f * turn * turn * (3 - 2 * turn);
        if (t > GateTimeline.OPEN) spin -= (world * 0.12f) % Mth.TWO_PI * smooth(GateTimeline.OPEN, GateTimeline.OPEN + 2, t);

        for (Material material : MATERIALS) {
            VertexConsumer vc = null;
            for (int i = 0; i < GateModel.SEGMENTS; i++) {
                if (formed[i] <= 0) continue;
                GateMesh piece = GateModel.PIECES[i].meshes.get(material), track = GateModel.TRACK[i].meshes.get(material);
                if (piece == null && track == null) continue;
                if (vc == null) vc = buffers.getBuffer(typeOf(material));
                if (piece != null) {
                    pose.pushPose();
                    gather(pose, i, formed[i], 1);
                    draw(piece, material, pose, vc, light, shade(ENERGY, lock(i / 2, t, world)));
                    pose.popPose();
                }
                if (track != null) {
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotation(spin));
                    gather(pose, i, formed[i], 0.5f);
                    float lit = Mth.clamp(turn * 16 - (i * 0.98f), 0, 1);
                    draw(track, material, pose, vc, light, shade(GLYPH, 0.22f + 0.1f * formed[i] + 0.68f * lit));
                    pose.popPose();
                }
            }
        }
    }

    /** Segment i on its way from the block it was to its place in the circle, blown outwards and tumbling between. */
    private static void gather(PoseStack pose, int i, float formed, float depth) {
        if (formed >= 1) return;
        int[] cell = GateStructure.AROUND[i];
        float a = GateModel.angle(i), px = 3 * Mth.cos(a), py = 3 * Mth.sin(a);
        float out = (0.9f + 0.5f * scatter(i)) * Mth.sin(Mth.PI * (float) Math.pow(formed, 0.7));
        pose.translate(Mth.lerp(formed, cell[0], px) * (1 + out * 0.35f), Mth.lerp(formed, cell[1], py) * (1 + out * 0.35f),
                (scatter(i + 9) - 0.5f) * 2 * out * depth);
        pose.mulPose(Axis.ZP.rotation((scatter(i + 20) - 0.5f) * 2.5f * (1 - formed)));
        pose.scale(formed, formed, formed);
        pose.translate(-px, -py, 0);
    }

    /** The placed blocks, glowing more and more, until each has become its piece of the ring. */
    private void blocks(Level level, BlockPos center, float yaw, float t, float[] formed, PoseStack pose, MultiBufferSource buffers, int light) {
        for (int i = 0; i < formed.length; i++) {
            if (formed[i] >= 1) continue;
            int[] cell = GateStructure.AROUND[i];
            // The block itself is still there, invisible: it knows its rune.
            BlockState state = level.getBlockState(center.offset(Math.round(cell[0] * Mth.cos(yaw)), cell[1], Math.round(-cell[0] * Mth.sin(yaw))));
            if (!state.is(VEBlocks.VOID_GATE_RING.get())) state = VEBlocks.VOID_GATE_RING.get().defaultBlockState();
            float start = GateTimeline.form(i);
            float s = (1 - formed[i]) * (1 + 0.12f * Mth.sin(Mth.PI * Mth.clamp((t - start + 0.25f) / 0.35f, 0, 1)));
            pose.pushPose();
            pose.translate(cell[0], cell[1], 0);
            pose.mulPose(Axis.ZP.rotation(formed[i] * 1.2f));
            pose.scale(s, s, s);
            pose.translate(-0.5, -0.5, -0.5);
            drawBlock(state, pose, buffers, light, smooth(0.2f, start + 0.1f, t));
            pose.popPose();
        }
    }

    /** How bright pair i of the pieces is: a flash as it lights up, then a slow breath. */
    private static float lock(int i, float t, float world) {
        float since = t - GateTimeline.lock(i);
        if (since <= 0) return 0.14f;
        float on = Math.min(1, since / 0.08f);
        return 0.14f + on * (0.72f + 0.08f * Mth.sin(world * 3 + i) + 1.2f * (float) Math.exp(-since * 5));
    }

    /** How far the dialling has come, 0 to 1. */
    private static float turn(float t) {
        return Mth.clamp((t - GateTimeline.SPIN) / (GateTimeline.OPEN - GateTimeline.SPIN - 0.05f), 0, 1);
    }

    // ------------------------------------------------------------------ the void

    private static void horizon(float t, PoseStack pose, MultiBufferSource buffers) {
        float open = smooth(GateTimeline.OPEN, GateTimeline.OPEN + 0.3f, t);
        if (open <= 0) return;
        float r = 2.62f;
        if (!GateRenderTypes.hasHorizonShader()) {
            VertexConsumer vc = buffers.getBuffer(GateRenderTypes.BURST);
            disc(r * open, (x, y) -> vc.addVertex(pose.last(), x, y, 0).setColor(0xF0181320));
            return;
        }
        float x = (t - GateTimeline.OPEN - 0.32f) / 0.28f;
        float flash = 0.7f * (float) Math.exp(-x * x);
        VertexConsumer vc = buffers.getBuffer(GateRenderTypes.HORIZON);
        disc(r, (px, py) -> vc.addVertex(pose.last(), px, py, 0).setUv(px, py).setColor(open, flash, 0, 1));
    }

    private interface DiscVertex {
        void at(float x, float y);
    }

    private static void disc(float r, DiscVertex out) {
        int sides = 32;
        for (int i = 0; i < sides; i += 2) {
            out.at(0, 0);
            for (int k = 0; k <= 2; k++) {
                float a = Mth.TWO_PI * (i + k) / sides;
                out.at(r * Mth.cos(a), r * Mth.sin(a));
            }
        }
    }

    /** The void bursting towards the terminal's side as the horizon opens, and falling back into it. */
    private static void burst(float t, PoseStack pose, MultiBufferSource buffers) {
        float progress = t - GateTimeline.OPEN - 0.12f;
        if (progress <= 0 || progress >= 1) return;
        float w = 0.8f * (float) Math.pow(Mth.sin(Mth.PI * (float) Math.pow(progress, 0.55)), 1.3);
        if (w < 0.01f) return;
        int around = 48, along = 24, scroll = Mth.floor(t * 16);
        float[][][] grid = new float[along + 1][around + 1][];
        for (int j = 0; j <= along; j++) {
            float z = (float) j / along;
            float base = 2.35f * (1 - 0.62f * (float) Math.pow(z, 0.6)) * (1 - (float) Math.pow(z, 7));
            for (int i = 0; i <= around; i++) {
                float a = Mth.TWO_PI * (i % around) / around;
                float r = base + (1 - (float) Math.pow(z, 7)) * (0.22f * Mth.sin(a * 5 + z * 9 - t * 14) * z + 0.14f * Mth.sin(a * 9 - z * 13 + t * 19));
                r *= Math.min(1, 0.45f + w);
                grid[j][i] = new float[]{r * Mth.cos(a), r * Mth.sin(a), z * w * 4.2f};
            }
        }
        VertexConsumer vc = buffers.getBuffer(GateRenderTypes.BURST);
        PoseStack.Pose p = pose.last();
        float fade = smooth(0, 0.25f, w);
        for (int j = 0; j < along; j++) {
            for (int i = 0; i < around; i++) {
                float k = scatter(i * 31 + (j - scroll) * 57);
                int alpha = (int) (255 * fade * (k > 0.45f ? 0.95f : 0.6f));
                int c = alpha << 24 | (k > 0.7f ? 0xD6CFE6 : k > 0.45f ? 0x5A5270 : 0x403B50);
                float[] a = grid[j][i], b = grid[j][i + 1], d = grid[j + 1][i + 1], e = grid[j + 1][i];
                vc.addVertex(p, a[0], a[1], a[2]).setColor(c);
                vc.addVertex(p, b[0], b[1], b[2]).setColor(c);
                vc.addVertex(p, d[0], d[1], d[2]).setColor(c);
                vc.addVertex(p, e[0], e[1], e[2]).setColor(c);
            }
        }
    }

    // ------------------------------------------------------------------ the terminal

    private void terminal(BlockState state, float t, float world, PoseStack pose, MultiBufferSource buffers, int light) {
        float formed = smooth(GateTimeline.FORM, GateTimeline.FORM + GateTimeline.FORM_LENGTH, t);
        if (formed < 1) {
            float s = (1 - formed) * (1 + 0.12f * Mth.sin(Mth.PI * Mth.clamp((t - GateTimeline.FORM + 0.25f) / 0.35f, 0, 1)));
            pose.pushPose();
            pose.translate(0, 0.5, 0);
            pose.scale(s, s, s);
            pose.translate(-0.5, -0.5, -0.5);
            drawBlock(state, pose, buffers, light, smooth(0, GateTimeline.FORM + 0.1f, t));
            pose.popPose();
        }
        if (formed <= 0) return;

        float s = formed * (1 + 0.18f * Mth.sin(Mth.PI * formed));
        int energy = shade(ENERGY, 0.25f + smooth(GateTimeline.FORM + 0.6f, GateTimeline.FORM + 1.1f, t) * (0.62f + 0.1f * Mth.sin(world * 2.5f)));
        pose.pushPose();
        pose.scale(s, s, s);
        part(GateModel.TERMINAL, pose, buffers, light, energy);

        for (int q = 0; q < GateModel.LOOSE.length; q++) {
            float[] place = GateModel.LOOSE_PLACE[q];
            float a = place[0] + world * 0.35f;
            pose.pushPose();
            pose.translate(place[1] * Mth.cos(a), place[2] + 0.04f * Mth.sin(world * 2 + place[0]), place[1] * Mth.sin(a));
            pose.mulPose(Axis.XP.rotation(a));
            pose.mulPose(Axis.YP.rotation(a * 1.3f));
            part(GateModel.LOOSE[q], pose, buffers, light, energy);
            pose.popPose();
        }

        pose.translate(0, 0.93f + 0.02f * Mth.sin(world * 1.6f), 0);
        pose.mulPose(Axis.XP.rotation(0.42f));
        part(GateModel.DIAL, pose, buffers, light, energy);
        VertexConsumer keys = buffers.getBuffer(typeOf(Material.GLYPHS));
        for (int i = 0; i < GateModel.KEYS.length; i++) {
            float lit = Mth.clamp(turn(t) * 16 - i * 0.98f, 0, 1);
            GateModel.KEYS[i].glow(pose.last(), keys, shade(GLYPH, 0.38f + 0.62f * lit));
        }
        pose.translate(0, 0.3f + 0.03f * Mth.sin(world * 2), 0);
        pose.mulPose(Axis.YP.rotation((world * 1.4f) % Mth.TWO_PI));
        GateModel.CRYSTAL.glow(pose.last(), buffers.getBuffer(typeOf(Material.ENERGY)), energy);
        pose.popPose();
    }

    // ------------------------------------------------------------------ helpers

    private static void part(Part part, PoseStack pose, MultiBufferSource buffers, int light, int color) {
        part.meshes.forEach((material, mesh) -> draw(mesh, material, pose, buffers.getBuffer(typeOf(material)), light, color));
    }

    private static RenderType typeOf(Material material) {
        return glows(material) ? GateRenderTypes.glow(material.texture) : RenderType.entitySolid(material.texture);
    }

    private static boolean glows(Material material) {
        return material == Material.ENERGY || material == Material.GLYPHS;
    }

    private static void draw(GateMesh mesh, Material material, PoseStack pose, VertexConsumer vc, int light, int color) {
        if (glows(material)) mesh.glow(pose.last(), vc, color);
        else mesh.draw(pose.last(), vc, light);
    }

    /** A block's own model, with a glow of energy over it. */
    private void drawBlock(BlockState state, PoseStack pose, MultiBufferSource buffers, int light, float glow) {
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), state, blocks.getBlockModel(state),
                1, 1, 1, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        if (glow <= 0) return;
        VertexConsumer vc = buffers.getBuffer(GateRenderTypes.BURST);
        int c = (int) (215 * glow) << 24 | 0xC4BAD6;
        Matrix4f m = pose.last().pose();
        float a = -0.004f, b = 1.004f;
        float[][] sides = {{a, a, a, a, b, a, b, b, a, b, a, a}, {a, a, b, b, a, b, b, b, b, a, b, b}, {a, a, a, a, a, b, a, b, b, a, b, a},
                {b, a, a, b, b, a, b, b, b, b, a, b}, {a, a, a, b, a, a, b, a, b, a, a, b}, {a, b, a, a, b, b, b, b, b, b, b, a}};
        for (float[] q : sides) {
            for (int i = 0; i < 12; i += 3) vc.addVertex(m, q[i], q[i + 1], q[i + 2]).setColor(c);
        }
    }

    /** A colour at the given strength of light. */
    private static int shade(int rgb, float light) {
        float k = (float) Math.pow(Math.max(0, light), 1 / 2.2);
        int r = Math.min(255, (int) ((rgb >> 16 & 255) * k)), g = Math.min(255, (int) ((rgb >> 8 & 255) * k)), b = Math.min(255, (int) ((rgb & 255) * k));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static float smooth(float from, float to, float x) {
        x = Mth.clamp((x - from) / (to - from), 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** A fixed number between 0 and 1 for each i. */
    private static float scatter(int i) {
        return (float) Mth.frac(Math.sin(i * 127.1 + 3) * 43758.5453);
    }

    @Override
    public AABB getRenderBoundingBox(ExpeditionTerminalBlockEntity terminal) {
        AABB box = new AABB(terminal.getBlockPos()).inflate(0.5);
        BlockPos center = terminal.getGateCenter();
        return center == null ? box : box.minmax(AABB.ofSize(Vec3.atCenterOf(center), 9, 9, 9));
    }

    @Override
    public int getViewDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }
}
