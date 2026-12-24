package thaumcraft.client.renderers.models.taint;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.Thaumcraft;

/**
 * A moving part of a taint structure: cuboids and the parts attached to them, in pixels with y up. Unlike a
 * ModelPart each cuboid picks one of the 16 px textures of the sheet, which repeats over its faces.
 */
public class TaintPart {
    public static final ResourceLocation SHEET = Thaumcraft.id("textures/entity/taint_structures.png");
    private static final float SHEET_SIZE = 256.0f;
    private static final int CELL = 64;

    /** The cells of the sheet, in the order of tools/gen_taint_structures.py. */
    public enum Tex {
        FLESH, MEAT, MEMBRANE, IRIS, SCLERA, BONE, VEIN, VEIN_LIT, SPORE, CRUST, WHITE
    }

    /** Normals of the faces: +x, -x, +y, -y, +z, -z. */
    private static final float[][] NORMALS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private record Cuboid(float[][][] corners, float[][][] uv, Tex tex, boolean lit, boolean eye) {
    }

    public float x, y, z, rx, ry, rz;
    public float sx = 1.0f, sy = 1.0f, sz = 1.0f;
    public boolean visible = true;
    private final List<Cuboid> cuboids = new ArrayList<>();
    private final List<TaintPart> children = new ArrayList<>();

    public TaintPart child(float x, float y, float z) {
        return child(x, y, z, 0, 0, 0);
    }

    public TaintPart child(float x, float y, float z, float rx, float ry, float rz) {
        TaintPart p = new TaintPart();
        p.x = x;
        p.y = y;
        p.z = z;
        p.rotate(rx, ry, rz);
        children.add(p);
        return p;
    }

    public void rotate(float rx, float ry, float rz) {
        this.rx = rx;
        this.ry = ry;
        this.rz = rz;
    }

    public void scale(float sx, float sy, float sz) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
    }

    public TaintPart box(float w, float h, float d, float x, float y, float z, Tex tex) {
        return box(w, h, d, x, y, z, tex, 0, 0, false, false);
    }

    /** With the texture shifted, so that parts side by side do not look the same. */
    public TaintPart box(float w, float h, float d, float x, float y, float z, Tex tex, int u, int v) {
        return box(w, h, d, x, y, z, tex, u, v, false, false);
    }

    /** Glows in the dark. */
    public TaintPart lit(float w, float h, float d, float x, float y, float z, Tex tex) {
        return box(w, h, d, x, y, z, tex, 0, 0, true, false);
    }

    /** An eyeball with the iris on its front. */
    public TaintPart eye(float w, float h, float d, float x, float y, float z) {
        return box(w, h, d, x, y, z, Tex.SCLERA, 0, 0, false, true);
    }

    private TaintPart box(float w, float h, float d, float x, float y, float z, Tex tex, int u, int v, boolean lit, boolean eye) {
        float x1 = x + w;
        float y1 = y + h;
        float z1 = z + d;
        float[][][] corners = {
                {{x1, y, z1}, {x1, y, z}, {x1, y1, z}, {x1, y1, z1}},
                {{x, y, z}, {x, y, z1}, {x, y1, z1}, {x, y1, z}},
                {{x, y1, z1}, {x1, y1, z1}, {x1, y1, z}, {x, y1, z}},
                {{x, y, z}, {x1, y, z}, {x1, y, z1}, {x, y, z1}},
                {{x, y, z1}, {x1, y, z1}, {x1, y1, z1}, {x, y1, z1}},
                {{x1, y, z}, {x, y, z}, {x, y1, z}, {x1, y1, z}}};
        float[][][] uv = new float[6][][];
        for (int f = 0; f < 6; ++f) {
            float fw = f < 2 ? d : w;
            float fh = f == 2 || f == 3 ? d : h;
            float u0 = (u + f * 3) % 16;
            float v0 = (v + f * 5) % 16;
            Tex t = tex;
            if (eye && f == 4) {
                t = Tex.IRIS;
                fw = fh = 16;
                u0 = v0 = 0;
            }
            float cx = t.ordinal() % 4 * CELL;
            float cy = t.ordinal() / 4 * CELL + CELL;
            uv[f] = new float[][] {{cx + u0, cy - v0}, {cx + u0 + fw, cy - v0}, {cx + u0 + fw, cy - v0 - fh}, {cx + u0, cy - v0 - fh}};
        }
        cuboids.add(new Cuboid(corners, uv, tex, lit, eye));
        return this;
    }

    /** A tentacle of cuboids towards +y, each hanging from the one before: lengths and widths in pairs. */
    public static TaintPart[] chain(TaintPart from, Tex[] tex, boolean tip, int... segments) {
        TaintPart[] out = new TaintPart[segments.length / 2];
        TaintPart p = from;
        float at = 0;
        for (int i = 0; i < out.length; ++i) {
            int length = segments[i * 2];
            int width = segments[i * 2 + 1];
            out[i] = p.child(0, at, 0).box(width, length + 1, width, -width / 2.0f, 0, -width / 2.0f, tex[i % tex.length], i * 5, i * 7);
            p = out[i];
            at = length;
        }
        if (tip) {
            int width = Math.max(2, segments[segments.length - 1] - 1);
            p.child(0, at, 0).box(width, 5, width, -width / 2.0f, 0, -width / 2.0f, Tex.BONE);
        }
        return out;
    }

    /** Draws the part and what hangs from it; the pose is in blocks. */
    public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.scale(1 / 16.0f, 1 / 16.0f, 1 / 16.0f);
        draw(pose, buffers.getBuffer(RenderType.entityCutout(SHEET)), light, overlay, false);
        if (hasMembrane()) draw(pose, buffers.getBuffer(RenderType.entityTranslucent(SHEET)), light, overlay, true);
        pose.popPose();
    }

    private boolean hasMembrane() {
        for (Cuboid c : cuboids) if (c.tex == Tex.MEMBRANE) return true;
        for (TaintPart p : children) if (p.hasMembrane()) return true;
        return false;
    }

    private void draw(PoseStack pose, VertexConsumer vc, int light, int overlay, boolean membrane) {
        if (!visible) return;
        pose.pushPose();
        pose.translate(x, y, z);
        if (rx != 0) pose.mulPose(Axis.XP.rotation(rx));
        if (ry != 0) pose.mulPose(Axis.YP.rotation(ry));
        if (rz != 0) pose.mulPose(Axis.ZP.rotation(rz));
        if (sx != 1 || sy != 1 || sz != 1) pose.scale(sx, sy, sz);
        PoseStack.Pose last = pose.last();
        for (Cuboid c : cuboids) {
            if ((c.tex == Tex.MEMBRANE) != membrane) continue;
            for (int f = 0; f < 6; ++f) {
                int l = c.lit || (c.eye && f == 4) ? LightTexture.FULL_BRIGHT : light;
                for (int i = 0; i < 4; ++i) {
                    float[] p = c.corners[f][i];
                    float[] t = c.uv[f][i];
                    vc.addVertex(last, p[0], p[1], p[2]).setColor(0xFFFFFFFF).setUv(t[0] / SHEET_SIZE, t[1] / SHEET_SIZE).setOverlay(overlay)
                            .setLight(l).setNormal(last, NORMALS[f][0], NORMALS[f][1], NORMALS[f][2]);
                }
            }
        }
        for (TaintPart p : children) p.draw(pose, vc, light, overlay, membrane);
        pose.popPose();
    }
}
