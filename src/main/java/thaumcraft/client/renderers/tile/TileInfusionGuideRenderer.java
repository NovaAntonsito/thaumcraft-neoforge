package thaumcraft.client.renderers.tile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.common.blocks.crafting.BlockInfusionGuide;
import thaumcraft.common.tiles.crafting.TileInfusionGuide;

/**
 * The infusion guide: the two halves of the small runic matrix with the open book between them, the ingredients on
 * their way to the pedestals, and the marks on the altar: what is missing over its pedestal and what the recipe needs
 * of each aspect over the jars. The base is the block model. Not in Thaumcraft.
 */
public class TileInfusionGuideRenderer implements BlockEntityRenderer<TileInfusionGuide> {
    private static final ResourceLocation BOOK = Thaumcraft.id("textures/blocks/infusion_guide_book.png");
    /** The aspects that circle the book when no recipe is set. */
    private static final List<Aspect> IDLE = List.of(Aspect.CRAFT, Aspect.MAGIC, Aspect.ENERGY);
    private static final int ENOUGH = 0xFF7CFF6B;
    private static final int LESS = 0xFFFF6A5C;
    private static final float TEXT_SCALE = 0.025f;

    private final BookModel book;
    private final ModelPart cube = TileInfusionMatrixRenderer.cube(0);
    private final ModelPart cubeOver = TileInfusionMatrixRenderer.cube(32);
    private final ItemRenderer items;
    private final Font font;

    public TileInfusionGuideRenderer(BlockEntityRendererProvider.Context context) {
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
        items = context.getItemRenderer();
        font = context.getFont();
    }

    @Override
    public void render(TileInfusionGuide tile, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = tile.getLevel();
        if (level == null) return;
        // Wrapped, because a float cannot hold the ticks of an old world and their fraction.
        float ticks = level.getGameTime() % 720000L + partialTick;
        drawCubes(pose, buffers, ticks, light, overlay);
        drawBook(tile, pose, buffers, ticks, light, overlay);
        drawAspects(tile, pose, buffers, ticks);

        BlockPos origin = tile.getBlockPos();
        for (TileInfusionGuide.Flying f : tile.flying) {
            float k = (level.getGameTime() - f.start() + partialTick) / TileInfusionGuide.FLIGHT;
            // Until the client knows it is on the pedestal.
            if (k >= 0.0f && (k < 1.0f || k < 1.2f && TileInfusionGuide.onPedestal(level, f.to()).isEmpty())) {
                drawFlying(tile, f, Math.min(k, 1.0f), pose, buffers, partialTick, light);
            }
        }
        for (TileInfusionGuide.Missing m : tile.missing) {
            if (TileInfusionGuide.onPedestal(level, m.pos()).isEmpty()) drawMissing(m, origin, level, pose, buffers, ticks, partialTick);
        }
        drawLabels(tile, pose, buffers);
    }

    private void drawCubes(PoseStack pose, MultiBufferSource buffers, float ticks, int light, int overlay) {
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1;
            VertexConsumer vc = buffers.getBuffer(glow ? RenderType.eyes(TileInfusionMatrixRenderer.TEX1) : RenderType.entitySolid(TileInfusionMatrixRenderer.TEX1));
            for (int i = 0; i < 8; i++) {
                pose.pushPose();
                float size;
                if (i < 4) {
                    // The lower half, resting on the plate.
                    size = 4.6f;
                    pose.translate(0.5f + (i % 2 == 0 ? -2.95f : 2.95f) / 16.0f, 10.9f / 16.0f, 0.5f + (i / 2 == 0 ? -2.95f : 2.95f) / 16.0f);
                    pose.mulPose(Axis.YP.rotationDegrees(90.0f * i));
                } else {
                    // The upper half, around the book.
                    size = 3.1f;
                    float angle = ticks * 0.04f + i * Mth.HALF_PI + Mth.HALF_PI / 2;
                    pose.translate(0.5f + 0.7f * Mth.cos(angle), (17.6f + 0.8f * Mth.sin(ticks * 0.085f + i * 2)) / 16.0f, 0.5f + 0.7f * Mth.sin(angle));
                    pose.mulPose(Axis.XP.rotation(ticks * 0.035f + i));
                    pose.mulPose(Axis.YP.rotation(ticks * 0.05f + i));
                }
                float scale = size / 16.0f;
                pose.scale(scale, scale, scale);
                if (glow) {
                    // Additive, like the matrix.
                    float a = 0.4f + 0.15f * Mth.sin(ticks * 0.15f + i);
                    cubeOver.render(pose, vc, LightTexture.FULL_BRIGHT, overlay, FastColor.ARGB32.colorFromFloat(1.0f, 0.8f * a, 0.1f * a, a));
                } else {
                    cube.render(pose, vc, light, overlay);
                }
                pose.popPose();
            }
        }
    }

    /** The pages turn while the ingredients fly. */
    private void drawBook(TileInfusionGuide tile, PoseStack pose, MultiBufferSource buffers, float ticks, int light, int overlay) {
        float flip = tile.flying.isEmpty() ? 0.0f : ticks * 0.08f % 1.0f;
        pose.pushPose();
        pose.translate(0.5f, (20.0f + 0.7f * Mth.sin(ticks * 0.1f)) / 16.0f, 0.5f);
        // The model is read from +X.
        pose.mulPose(Axis.YP.rotationDegrees(270.0f - tile.getBlockState().getValue(BlockInfusionGuide.FACING).toYRot() + 6.0f * Mth.sin(ticks * 0.045f)));
        pose.mulPose(Axis.ZP.rotationDegrees(62.0f));
        pose.scale(1.1f, 1.1f, 1.1f);
        book.setupAnim(ticks, Mth.clamp(flip * 1.4f, 0.0f, 1.0f), 0.92f, 1.0f);
        book.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BOOK)), light, overlay, -1);
        pose.popPose();
    }

    /** The aspects of the recipe, or three others, around the book. */
    private void drawAspects(TileInfusionGuide tile, PoseStack pose, MultiBufferSource buffers, float ticks) {
        List<Aspect> aspects = tile.essentia.isEmpty() ? IDLE : tile.essentia.stream().map(TileInfusionGuide.Essentia::aspect).toList();
        for (int i = 0; i < aspects.size(); i++) {
            float angle = -ticks * 0.035f + i * Mth.TWO_PI / aspects.size();
            pose.pushPose();
            pose.translate(0.5f + 0.62f * Mth.cos(angle), 1.72f + 0.04f * Mth.sin(ticks * 0.1f + i), 0.5f + 0.62f * Mth.sin(angle));
            faceCamera(pose);
            drawIcon(pose, buffers, aspects.get(i), 0.22f);
            pose.popPose();
        }
    }

    private void drawFlying(TileInfusionGuide tile, TileInfusionGuide.Flying f, float k, PoseStack pose, MultiBufferSource buffers, float partialTick, int light) {
        Vec3 p = tile.flightPoint(f, k).subtract(Vec3.atLowerCornerOf(tile.getBlockPos()));
        // It leaves small, so it does not cover the player's view, and arrives at the size and turn the pedestal shows it at.
        float scale = 1.25f * (k < 0.6f ? Mth.lerp(Math.min(1.0f, k / 0.2f), 0.15f, 0.65f) : Mth.lerp((k - 0.6f) / 0.4f, 0.65f, 1.0f));
        pose.pushPose();
        pose.translate(p.x, p.y, p.z);
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees((tile.getLevel().getGameTime() + partialTick) % 360.0f + (1.0f - k) * 540.0f));
        pose.translate(0.0f, 0.225f, 0.0f);
        items.renderStatic(f.stack(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), 0);
        pose.popPose();
    }

    /** A see-through copy of the item and a red outline on the pedestal it goes on. */
    private void drawMissing(TileInfusionGuide.Missing m, BlockPos origin, Level level, PoseStack pose, MultiBufferSource buffers, float ticks, float partialTick) {
        float pulse = 0.65f + 0.15f * Mth.sin(ticks * 0.15f);
        ItemStack stack = m.stack();
        pose.pushPose();
        pose.translate(m.pos().getX() - origin.getX(), m.pos().getY() - origin.getY(), m.pos().getZ() - origin.getZ());
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), 0.12, 0.74, 0.12, 0.88, 1.01, 0.88, 1.0f, 0.3f, 0.25f, 0.2f + pulse);
        pose.translate(0.5f, 0.75f, 0.5f);
        pose.scale(1.25f, 1.25f, 1.25f);
        pose.mulPose(Axis.YP.rotationDegrees((level.getGameTime() + partialTick) % 360.0f));
        pose.translate(0.0f, 0.225f, 0.0f);
        // Items drawn by code have their own textures, so they are only drawn smaller.
        boolean byCode = items.getModel(stack, level, null, 0).isCustomRenderer();
        if (byCode) pose.scale(0.7f, 0.7f, 0.7f);
        MultiBufferSource ghost = byCode ? buffers
                : type -> new Faded(buffers.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)), pulse);
        items.renderStatic(stack, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, ghost, level, 0);
        pose.popPose();
    }

    /**
     * Over the nearest jar of each aspect, or over the book when there is none. Labels that would cover each other on
     * the screen are spread in a row, in the order they are seen.
     */
    private void drawLabels(TileInfusionGuide tile, PoseStack pose, MultiBufferSource buffers) {
        List<Label> labels = new ArrayList<>();
        for (TileInfusionGuide.Essentia e : tile.essentia) {
            if (e.source() == null && e.have() >= e.need()) continue;
            Label label = new Label(e, tile.getBlockPos());
            if (label.depth > 0.1f) labels.add(label);
        }
        spread(labels);
        Vec3 origin = Vec3.atLowerCornerOf(tile.getBlockPos());
        for (Label l : labels) {
            pose.pushPose();
            Vec3 d = l.at.subtract(origin);
            pose.translate(d.x, d.y, d.z);
            faceCamera(pose);
            pose.translate((l.x - l.seenX) * l.depth, (l.y - l.seenY) * l.depth, 0.0f);
            pose.scale(l.scale, l.scale, l.scale);
            boolean enough = l.essentia.have() >= l.essentia.need();
            pose.pushPose();
            pose.translate(0.0f, 0.28f, 0.0f);
            drawIcon(pose, buffers, l.essentia.aspect(), 0.34f);
            pose.popPose();
            text(pose, buffers, l.text, 0.0f, enough ? ENOUGH : LESS);
            if (!enough) text(pose, buffers, "-" + (l.essentia.need() - l.essentia.have()), -0.23f, LESS);
            pose.popPose();
        }
    }

    /** Joins the labels that overlap in rows until none does. */
    private static void spread(List<Label> labels) {
        List<List<Label>> rows = new ArrayList<>();
        for (Label l : labels) rows.add(new ArrayList<>(List.of(l)));
        for (int i = 0; i < rows.size(); i++) {
            for (int j = i + 1; j < rows.size(); j++) {
                List<Label> a = rows.get(i);
                List<Label> b = rows.get(j);
                if (a.stream().noneMatch(l -> b.stream().anyMatch(l::overlaps))) continue;
                a.addAll(b);
                rows.remove(j);
                arrangeRow(a);
                // The row grew, so it may reach others now.
                i = -1;
                break;
            }
        }
    }

    private static void arrangeRow(List<Label> row) {
        row.sort(Comparator.comparingDouble(l -> l.seenX));
        float x = 0.0f;
        float y = 0.0f;
        float width = 0.0f;
        for (Label l : row) {
            x += l.seenX / row.size();
            y += l.seenY / row.size();
            width += 2.0f * l.halfWidth;
        }
        x -= width / 2.0f;
        for (Label l : row) {
            l.x = x + l.halfWidth;
            l.y = y;
            x += 2.0f * l.halfWidth;
        }
    }

    /** What the recipe needs of an aspect, with its place on the screen: right and up from the center, per block of depth. */
    private class Label {
        final TileInfusionGuide.Essentia essentia;
        final String text;
        final Vec3 at;
        final float scale;
        final float depth;
        final float seenX;
        final float seenY;
        final float halfWidth;
        float x;
        float y;

        Label(TileInfusionGuide.Essentia essentia, BlockPos guide) {
            this.essentia = essentia;
            text = essentia.have() + "/" + essentia.need();
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            BlockPos pos = essentia.source() == null ? guide : essentia.source();
            // Bigger from afar, so the numbers can be read from the other side of the altar.
            scale = Mth.clamp((float) camera.getPosition().distanceTo(Vec3.atCenterOf(pos)) / 5.0f, 1.0f, 2.2f);
            // It grows upwards, so it never reaches down to the jar.
            at = Vec3.atLowerCornerWithOffset(pos, 0.5, (essentia.source() == null ? 1.95 : 1.0) + 0.4 * scale, 0.5);
            Vector3f seen = at.subtract(camera.getPosition()).toVector3f().rotate(camera.rotation().conjugate(new Quaternionf()));
            depth = -seen.z;
            seenX = x = seen.x / depth;
            seenY = y = seen.y / depth;
            halfWidth = (font.width(text) / 2.0f + 3.0f) * TEXT_SCALE * scale / depth;
        }

        boolean overlaps(Label o) {
            return Math.abs(x - o.x) < halfWidth + o.halfWidth - 1.0e-4f && bottom() < o.top() && o.bottom() < top();
        }

        private float top() {
            return y + 0.45f * scale / depth;
        }

        private float bottom() {
            return y - 0.36f * scale / depth;
        }
    }

    /** From here, +X is right and +Y is up for whoever looks, and +Z comes towards them. */
    private static void faceCamera(PoseStack pose) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        pose.mulPose(camera.rotation());
    }

    private static void drawIcon(PoseStack pose, MultiBufferSource buffers, Aspect aspect, float size) {
        pose.pushPose();
        // The icon faces -Z.
        pose.mulPose(Axis.YP.rotationDegrees(180.0f));
        int c = UtilsFX.legibleColor(aspect);
        UtilsFX.renderQuadCentered(pose, buffers, aspect.getImage(), size,
                ((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, 1.0f, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private void text(PoseStack pose, MultiBufferSource buffers, String text, float y, int color) {
        pose.pushPose();
        pose.translate(0.0f, y, 0.0f);
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        // The background goes in a batch of its own: the text's batch is sorted by distance, which would put it over some letters.
        float w = font.width(text) / 2.0f;
        VertexConsumer back = buffers.getBuffer(RenderType.textBackgroundSeeThrough());
        for (float[] c : new float[][] {{-w - 1, -5}, {-w - 1, 5}, {w + 1, 5}, {w + 1, -5}}) {
            back.addVertex(pose.last().pose(), c[0], c[1], 0.0f).setColor(0xB0100818).setLight(LightTexture.FULL_BRIGHT);
        }
        font.drawInBatch(text, -w, -4.0f, color, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(TileInfusionGuide tile) {
        return true;
    }

    /** The marks reach as far as the jars of the matrix. */
    @Override
    public AABB getRenderBoundingBox(TileInfusionGuide tile) {
        return new AABB(tile.getBlockPos()).inflate(24.0);
    }

    /** Draws with less alpha. */
    private record Faded(VertexConsumer to, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, (int) (a * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
