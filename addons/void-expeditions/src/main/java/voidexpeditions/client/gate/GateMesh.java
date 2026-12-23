package voidexpeditions.client.gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Quads built once and drawn many times: the curved pieces a block model cannot have. One block of surface takes one
 * whole texture, so the pieces keep the pixel size of the blocks around them.
 */
final class GateMesh {
    /** x, y, z, u, v of each corner, then the normal. */
    private static final int QUAD = 4 * 5 + 3;

    private final FloatArrayList data = new FloatArrayList();

    private void quad(Matrix4f at, float[] a, float[] b, float[] c, float[] d,
                      float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd) {
        Vector3f pa = at.transformPosition(new Vector3f(a)), pb = at.transformPosition(new Vector3f(b));
        Vector3f pc = at.transformPosition(new Vector3f(c)), pd = at.transformPosition(new Vector3f(d));
        // The diagonals, so that a quad with two corners in one place still has a normal.
        Vector3f n = new Vector3f(pc).sub(pa).cross(new Vector3f(pd).sub(pb));
        if (n.lengthSquared() < 1.0e-12f) return;
        n.normalize();
        corner(pa, ua, va);
        corner(pb, ub, vb);
        corner(pc, uc, vc);
        corner(pd, ud, vd);
        data.add(n.x);
        data.add(n.y);
        data.add(n.z);
    }

    private void corner(Vector3f p, float u, float v) {
        data.add(p.x);
        data.add(p.y);
        data.add(p.z);
        data.add(u);
        data.add(v);
    }

    private static float[] polar(float r, float angle, float z) {
        return new float[]{r * Mth.cos(angle), r * Mth.sin(angle), z};
    }

    /** A piece of a ring lying in the xy plane, from r0 to r1, from angle a0 to a1 (radians) and from z0 to z1. */
    GateMesh arc(Matrix4f at, float r0, float r1, float a0, float a1, float z0, float z1, int steps) {
        float middle = (r0 + r1) / 2, h = r1 - r0, d = z1 - z0;
        for (int i = 0; i < steps; i++) {
            float a = Mth.lerp((float) i / steps, a0, a1), b = Mth.lerp((float) (i + 1) / steps, a0, a1);
            float u = (a - a0) * middle, v = (b - a0) * middle;
            quad(at, polar(r0, a, z1), polar(r1, a, z1), polar(r1, b, z1), polar(r0, b, z1), u, 0, u, h, v, h, v, 0);
            quad(at, polar(r0, b, z0), polar(r1, b, z0), polar(r1, a, z0), polar(r0, a, z0), v, 0, v, h, u, h, u, 0);
            quad(at, polar(r1, a, z1), polar(r1, a, z0), polar(r1, b, z0), polar(r1, b, z1), u, 0, u, d, v, d, v, 0);
            if (r0 > 0) quad(at, polar(r0, b, z1), polar(r0, b, z0), polar(r0, a, z0), polar(r0, a, z1), v, 0, v, d, u, d, u, 0);
        }
        if (a1 - a0 < Mth.TWO_PI - 0.001f) {
            quad(at, polar(r0, a0, z0), polar(r1, a0, z0), polar(r1, a0, z1), polar(r0, a0, z1), 0, 0, h, 0, h, d, 0, d);
            quad(at, polar(r0, a1, z1), polar(r1, a1, z1), polar(r1, a1, z0), polar(r0, a1, z0), 0, d, h, d, h, 0, 0, 0);
        }
        return this;
    }

    /** A box around the origin of the given transform. */
    GateMesh box(Matrix4f at, float w, float h, float d) {
        float x = w / 2, y = h / 2, z = d / 2;
        float[][] p = {{-x, -y, -z}, {x, -y, -z}, {x, y, -z}, {-x, y, -z}, {-x, -y, z}, {x, -y, z}, {x, y, z}, {-x, y, z}};
        side(at, p[4], p[5], p[6], p[7], w, h);
        side(at, p[1], p[0], p[3], p[2], w, h);
        side(at, p[5], p[1], p[2], p[6], d, h);
        side(at, p[0], p[4], p[7], p[3], d, h);
        side(at, p[7], p[6], p[2], p[3], w, d);
        side(at, p[0], p[1], p[5], p[4], w, d);
        return this;
    }

    private void side(Matrix4f at, float[] a, float[] b, float[] c, float[] d, float w, float h) {
        quad(at, a, b, c, d, 0, h, w, h, w, 0, 0, 0);
    }

    /** An eight-sided crystal standing on its point, r wide and h tall from its middle. */
    GateMesh crystal(Matrix4f at, float r, float h) {
        for (int i = 0; i < 4; i++) {
            float[] a = {r * Mth.cos(i * Mth.HALF_PI), 0, r * Mth.sin(i * Mth.HALF_PI)};
            float[] b = {r * Mth.cos((i + 1) * Mth.HALF_PI), 0, r * Mth.sin((i + 1) * Mth.HALF_PI)};
            float[] top = {0, h, 0}, bottom = {0, -h, 0};
            quad(at, a, top, top, b, 0, 0.5f, 0.5f, 0, 0.5f, 0, 1, 0.5f);
            quad(at, b, bottom, bottom, a, 0, 0.5f, 0.5f, 1, 0.5f, 1, 1, 0.5f);
        }
        return this;
    }

    /** Aspect number i of the glyph sheet, s wide, facing +z. */
    GateMesh glyph(Matrix4f at, int i, float s) {
        float u = (i % 4) / 4f, v = (i / 4) / 4f, h = s / 2;
        quad(at, new float[]{-h, -h, 0}, new float[]{h, -h, 0}, new float[]{h, h, 0}, new float[]{-h, h, 0},
                u, v + 0.25f, u + 0.25f, v + 0.25f, u + 0.25f, v, u, v);
        return this;
    }

    /** Draws it lit by the world, in an entity render type. */
    void draw(PoseStack.Pose pose, VertexConsumer vc, int light) {
        float[] d = data.elements();
        for (int q = 0; q < data.size(); q += QUAD) {
            for (int c = q; c < q + 20; c += 5) {
                vc.addVertex(pose, d[c], d[c + 1], d[c + 2]).setColor(-1).setUv(d[c + 3], d[c + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, d[q + 20], d[q + 21], d[q + 22]);
            }
        }
    }

    /** Draws it glowing on its own, in {@link GateRenderTypes#glow}. */
    void glow(PoseStack.Pose pose, VertexConsumer vc, int argb) {
        float[] d = data.elements();
        for (int q = 0; q < data.size(); q += QUAD) {
            for (int c = q; c < q + 20; c += 5) {
                vc.addVertex(pose, d[c], d[c + 1], d[c + 2]).setUv(d[c + 3], d[c + 4]).setColor(argb);
            }
        }
    }
}
