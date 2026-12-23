package thaumcraft.client.renderers.entity;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.RiftTear;
import thaumcraft.common.entities.RiftTearState;

/**
 * Draws the rifts that are tears ({@link RiftTear}): a jagged slit in the air with a bright rim, torn flaps curling
 * out of its edges and the void inside. The giant one has claws holding it open, an eye that looks at the player and
 * the blocks it is swallowing; the void rifts of the encounters show the labyrinth instead.
 * <p>
 * Everything is worked out in "tear units", where a tear is {@link #HALF} high on each side of its middle.
 */
final class RiftTearRenderer {
    private static final ResourceLocation CLAW = Thaumcraft.id("textures/entity/rift_claw.png");
    private static final float HALF = 9.2f;
    /** Sections of the outline, from the foot to the tip. */
    private static final int N = 44;

    /** The middle line and how far the edges are from it at each section. */
    private static final class Outline {
        final float[] x = new float[N + 1], y = new float[N + 1], left = new float[N + 1], right = new float[N + 1];
        final float[] tx = new float[N + 1], ty = new float[N + 1];
    }

    private RiftTearRenderer() {
    }

    static void render(EntityFluxRift rift, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        RiftTearState state = rift.tearState();
        boolean giant = rift.isGiant();
        float size = state.size(pt);
        float h = (float) RiftTear.height(giant, size), w = (float) RiftTear.halfWidth(giant, size);
        float time = (rift.tickCount + pt) / 20.0f, tug = giant ? state.tug(pt) : 0.0f, flash = state.flash(pt);

        if (giant) blocks(rift, state, h, pt, pose, buffers, light);
        if (h < 0.05f) return;

        float unit = h * 0.5f / HALF;
        // How open the tear is against its final shape, for the parts that come out as it opens.
        float open = giant ? Mth.clamp(size / 100.0f, 0.0f, 1.0f) : Mth.clamp(size / 30.0f, 0.0f, 1.0f);
        Outline o = outline(giant, w / unit * (1.0f + 0.10f * tug), time, open);

        pose.pushPose();
        pose.translate(0.0, RiftTear.foot(giant) + h * 0.5, 0.0);
        Matrix4f world = pose.last().pose();
        Vector3f centre = world.transformPosition(new Vector3f());
        pose.mulPose(Axis.YP.rotationDegrees(-rift.getYRot()));
        pose.scale(unit, unit, unit);
        Matrix4f m = pose.last().pose();

        // Thin lines vanish on the small tears, so their rim is thicker for their size.
        float line = giant ? 1.0f : 1.35f;
        hull(buffers.getBuffer(RiftRenderTypes.RIM), m, o, 0.10f * line, 217, 208, 234, 255);
        RiftRenderTypes.drawVoid(buffers, centre, (giant ? 5.2f : 5.4f) * unit, state.eye(pt), flash * 0.55f, !giant, time,
                vc -> hull(vc, m, o, 0.0f, 255, 255, 255, 255));
        flaps(buffers.getBuffer(RiftRenderTypes.FLAPS), m, o, rift.getRiftSeed(), time, open);
        if (giant) claws(rift, o, pose, buffers, light, time, tug, size);
        hull(buffers.getBuffer(RiftRenderTypes.GLOW), m, o, 0.42f * line, 141, 127, 174, 50 + (int) (60 * flash));
        hull(buffers.getBuffer(RiftRenderTypes.GLOW), m, o, 1.1f * line, 109, 97, 136, 16 + (int) (40 * flash));
        pose.popPose();
    }

    /** A number from 0 to 1 that is always the same for the same place. */
    private static float hash(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7 + 3.3) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static Outline outline(boolean giant, float w, float time, float open) {
        Outline o = new Outline();
        float jag = 0.31f * Math.min(1.0f, w);
        for (int i = 0; i <= N; ++i) {
            float s = i / (float) N * 2.0f - 1.0f;
            float e = (float) Math.pow(Math.max(0.0f, 1.0f - s * s), 0.85);
            float wobble = 0.10f * Mth.sin(time * 2.4f + i * 0.55f) * e * open;
            o.x[i] = s * HALF * (float) RiftTear.lean(giant) + 0.55f * Mth.sin(s * 3.1f);
            o.y[i] = s * HALF;
            o.left[i] = Math.max(0.0f, w * e * (1.0f + 0.12f * Mth.sin(s * 7.0f + 1.0f)) + (hash(i, 31) * 2.0f - 1.0f) * jag * e + wobble);
            o.right[i] = Math.max(0.0f, w * e * (1.0f + 0.12f * Mth.sin(s * 6.0f + 3.0f)) + (hash(i, 32) * 2.0f - 1.0f) * jag * e - wobble);
        }
        for (int i = 0; i <= N; ++i) {
            int a = Math.max(0, i - 1), b = Math.min(N, i + 1);
            float dx = o.x[b] - o.x[a], dy = o.y[b] - o.y[a], l = Mth.sqrt(dx * dx + dy * dy);
            o.tx[i] = dx / l;
            o.ty[i] = dy / l;
        }
        return o;
    }

    /**
     * The body of the tear, a diamond in section, made bigger by {@code grow}. Its faces look inwards: drawn with back
     * faces culled only the far side shows, so around the void it leaves an outline.
     */
    private static void hull(VertexConsumer vc, Matrix4f m, Outline o, float grow, int r, int g, int b, int a) {
        float[][] prev = null;
        for (int i = 0; i <= N; ++i) {
            // The ends close in a point, however much it is grown.
            boolean tip = i == 0 || i == N;
            float l = tip ? 0.0f : o.left[i] + grow, rt = tip ? 0.0f : o.right[i] + grow;
            float d = tip ? 0.0f : (o.left[i] + o.right[i]) * 0.5f * (float) RiftTear.DEPTH + grow;
            float end = i == 0 ? -grow * 2.0f : i == N ? grow * 2.0f : 0.0f;
            float x = o.x[i] + o.tx[i] * end, y = o.y[i] + o.ty[i] * end;
            float[][] ring = {{x - o.ty[i] * l, y + o.tx[i] * l, 0.0f}, {x, y, d}, {x + o.ty[i] * rt, y - o.tx[i] * rt, 0.0f}, {x, y, -d}};
            if (prev != null) {
                for (int k = 0; k < 4; ++k) {
                    int k2 = (k + 1) % 4;
                    for (float[] v : new float[][] {prev[k], ring[k], ring[k2], prev[k2]}) {
                        vc.addVertex(m, v[0], v[1], v[2]).setColor(r, g, b, a);
                    }
                }
            }
            prev = ring;
        }
    }

    /** A place on the edge: {x, y, outward x, outward y}. side is 1 for the left edge and -1 for the right one. */
    private static float[] edge(Outline o, int i, int side) {
        float k = side > 0 ? o.left[i] : o.right[i];
        float nx = -o.ty[i] * side, ny = o.tx[i] * side;
        return new float[] {o.x[i] + nx * k, o.y[i] + ny * k, nx, ny};
    }

    /** Strips of torn air curling out of the edges, on both faces of the tear. */
    private static void flaps(VertexConsumer vc, Matrix4f m, Outline o, int seed, float time, float open) {
        float[] shade = {0.80f, 0.44f, 0.26f, 0.40f, 0.62f};
        for (int face = -1; face <= 1; face += 2) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 2; i < N - 3; i += 2) {
                    float[] a = edge(o, i, side), b = edge(o, i + 2, side);
                    float along = i / (N * 0.5f) - 1.0f;
                    float len = (0.55f + 1.5f * hash(i + (seed & 63), 71 + side + face * 2)) * open * Mth.sqrt(Math.max(0.05f, 1.0f - along * along));
                    float wave = 0.18f * Mth.sin(time * 3.0f + i + face), nx = (a[2] + b[2]) * 0.5f, ny = (a[3] + b[3]) * 0.5f;
                    float mx = (a[0] + b[0]) * 0.5f, my = (a[1] + b[1]) * 0.5f, hx = (b[0] - a[0]) * 0.5f, hy = (b[1] - a[1]) * 0.5f;
                    float[] p = {a[0], a[1], 0.05f * face, b[0], b[1], 0.05f * face};
                    for (int j = 1; j <= 4; ++j) {
                        float f = j / 4.0f, ang = f * (2.0f + wave), out = len * Mth.sin(ang) * 0.62f;
                        float z = (len * (1.0f - Mth.cos(ang)) * 0.55f + 0.05f) * face, wd = 1.0f - f * 0.93f;
                        float cx = mx + nx * out, cy = my + ny * out + 0.25f * f * (hash(i, 72) - 0.5f) * len;
                        float[] q = {cx - hx * wd, cy - hy * wd, z, cx + hx * wd, cy + hy * wd, z};
                        cloth(vc, m, p[0], p[1], p[2], shade[j - 1]);
                        cloth(vc, m, p[3], p[4], p[5], shade[j - 1]);
                        cloth(vc, m, q[3], q[4], q[5], shade[j]);
                        cloth(vc, m, q[0], q[1], q[2], shade[j]);
                        p = q;
                    }
                }
            }
        }
    }

    private static void cloth(VertexConsumer vc, Matrix4f m, float x, float y, float z, float shade) {
        vc.addVertex(m, x, y, z).setColor(shade * 0.94f, shade * 0.90f, Math.min(1.0f, shade * 1.08f), 1.0f);
    }

    /** Two hands of four fingers holding the edges from inside: high on one side and low on the other, on both faces. */
    private static void claws(EntityFluxRift rift, Outline o, PoseStack pose, MultiBufferSource buffers, int light, float time, float tug, float size) {
        if (rift.getCollapse()) return;
        int lit = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(CLAW));
        for (int face = -1; face <= 1; face += 2) {
            for (int side = -1; side <= 1; side += 2) {
                for (int f = 0; f < 4; ++f) {
                    float k = Mth.clamp((size - 55.0f - f * 5.0f) / 35.0f, 0.0f, 1.0f);
                    if (k <= 0.02f) continue;
                    k = k * k * (3.0f - 2.0f * k);
                    boolean high = side == face;
                    int i = (high ? 26 : 5) + f * 4 - (f == 3 ? 1 : 0);
                    float[] p = edge(o, i, side);
                    float thick = (0.62f - 0.07f * Math.abs(f - 1.2f)) * (0.5f + 0.5f * k);
                    float twitch = 0.12f * Mth.sin(time * 2.2f + f * 1.7f + side) + 0.35f * tug;
                    Vector3f a = finger(p, -1.75f * k - 0.2f, 0.1f, -0.25f, face);
                    Vector3f b = finger(p, -0.55f, 1.15f * k + 0.1f + twitch * 0.4f, 0.12f, face);
                    Vector3f c = finger(p, 0.95f * k, 1.25f * k + twitch * 0.3f, 0.05f, face);
                    Vector3f d = finger(p, 1.75f * k, 0.62f * k, -0.12f, face);
                    Vector3f e = finger(p, 2.55f * k, 0.12f, -0.35f, face);
                    bone(vc, pose, a, b, thick, thick, 0.0f, lit);
                    bone(vc, pose, b, c, thick * 1.12f, thick * 0.9f, 0.0f, lit);
                    bone(vc, pose, c, d, thick * 0.98f, thick * 0.72f, 0.0f, lit);
                    bone(vc, pose, d, e, thick * 0.80f, 0.05f, 0.5f, lit);
                }
            }
        }
    }

    private static Vector3f finger(float[] edge, float out, float z, float up, int face) {
        return new Vector3f(edge[0] + edge[2] * out, edge[1] + edge[3] * out + up, z * face);
    }

    /** A tapering box from a to b. The texture has the hide on its left half and the nail on its right half. */
    private static void bone(VertexConsumer vc, PoseStack pose, Vector3f a, Vector3f b, float from, float to, float u, int light) {
        Vector3f dir = new Vector3f(b).sub(a);
        float len = dir.length();
        if (len < 1.0e-3f) return;
        dir.div(len);
        // Overlaps the next bone a little so that the knuckles leave no gap.
        Vector3f p = new Vector3f(a).fma(-len * 0.06f, dir), q = new Vector3f(b).fma(len * 0.06f, dir);
        Quaternionf rot = new Quaternionf().rotationTo(new Vector3f(0.0f, 1.0f, 0.0f), dir);
        PoseStack.Pose last = pose.last();
        float[][] c = {{-0.5f, -0.5f}, {0.5f, -0.5f}, {0.5f, 0.5f}, {-0.5f, 0.5f}};
        Vector3f[] lo = new Vector3f[4], hi = new Vector3f[4];
        for (int i = 0; i < 4; ++i) {
            lo[i] = rot.transform(new Vector3f(c[i][0] * from, 0.0f, c[i][1] * from)).add(p);
            hi[i] = rot.transform(new Vector3f(c[i][0] * to, 0.0f, c[i][1] * to)).add(q);
        }
        for (int i = 0; i < 4; ++i) {
            int j = (i + 1) % 4;
            Vector3f n = rot.transform(new Vector3f(c[i][0] + c[j][0], 0.0f, c[i][1] + c[j][1]));
            hide(vc, last, lo[i], u, 1.0f, n, light);
            hide(vc, last, hi[i], u, 0.0f, n, light);
            hide(vc, last, hi[j], u + 0.5f, 0.0f, n, light);
            hide(vc, last, lo[j], u + 0.5f, 1.0f, n, light);
        }
        for (int i = 0; i < 4; ++i) hide(vc, last, hi[i], u + 0.25f + c[i][0] * 0.4f, 0.5f + c[i][1] * 0.4f, dir, light);
    }

    private static void hide(VertexConsumer vc, PoseStack.Pose pose, Vector3f v, float u, float t, Vector3f n, int light) {
        vc.addVertex(pose, v.x, v.y, v.z).setColor(255, 255, 255, 255).setUv(u, t).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    /** The blocks it has just eaten, circling into the lower part of the tear. */
    private static void blocks(EntityFluxRift rift, RiftTearState state, float h, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        if (state.blocks.isEmpty()) return;
        Vec3 at = rift.getPosition(pt);
        double foot = RiftTear.foot(true);
        for (RiftTearState.Swallowed b : state.blocks) {
            float f = Math.min(1.0f, (b.age + pt) / RiftTearState.SWALLOW);
            float ff = f * f * (2.0f - f);
            double x = b.from.getX() + 0.5 - at.x, y = b.from.getY() + 0.5 - at.y, z = b.from.getZ() + 0.5 - at.z;
            double pull = (1.0 - Math.pow(ff, 1.6)) * (1.0 + 0.6 * Math.sin(Math.PI * ff)), turn = ff * 2.6 * (b.seed < 0.5f ? 1.0 : -1.0);
            double px = (x * Math.cos(turn) - z * Math.sin(turn)) * pull, pz = (x * Math.sin(turn) + z * Math.cos(turn)) * pull;
            double py = Mth.lerp(Math.pow(ff, 0.85), y, foot + h * (0.2 + 0.2 * b.seed));
            float scale = 1.0f - 0.7f * ff;
            pose.pushPose();
            pose.translate(px, py, pz);
            pose.mulPose(new Quaternionf().rotationXYZ(ff * 6.0f * b.seed, ff * 7.0f, ff * 5.0f * (1.0f - b.seed)));
            pose.scale(scale, scale, scale);
            pose.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(b.state, pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
    }
}
