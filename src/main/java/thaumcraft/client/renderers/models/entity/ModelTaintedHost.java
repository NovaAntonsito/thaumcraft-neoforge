package thaumcraft.client.renderers.models.entity;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;


import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;

/**
 * Base of the tainted host models. Each bone may carry several sets of cubes, drawn apart because they use
 * different textures: "skin" with the texture of the original mob, "flesh" with tainted_flesh.png, "glow" with the same
 * one at full brightness, and "second" with that of another creature, for the hosts that carry one.
 */
public abstract class ModelTaintedHost<T extends EntityTaintedHost> extends HierarchicalModel<T> {
    /** Which cubes the next render draws. */
    public enum Pass {
        SKIN, FLESH, GLOW, SECOND
    }

    /** The regions of tainted_flesh.png (128x128), one material each. */
    protected enum Mat {
        MEAT(0, 0, 64, 40), TAINT(64, 0, 64, 40), BONE(0, 40, 64, 24), PINK(64, 40, 64, 24), GREEN(0, 64, 64, 32), GLOW(64, 64, 64, 32),
        VEINS(0, 96, 128, 32);

        final int u;
        final int v;
        final int w;
        final int h;

        Mat(int u, int v, int w, int h) {
            this.u = u;
            this.v = v;
            this.w = w;
            this.h = h;
        }
    }

    /** Collects cubes textured from tainted_flesh.png, whatever the size of the vanilla texture the model is made for. */
    protected static final class Flesh {
        final CubeListBuilder cubes = CubeListBuilder.create();
        private final float su;
        private final float sv;
        private int count;

        Flesh(int texWidth, int texHeight) {
            su = 128.0f / texWidth;
            sv = 128.0f / texHeight;
        }

        Flesh box(Mat mat, float x, float y, float z, float w, float h, float d) {
            return box(mat, x, y, z, w, h, d, 0.0f);
        }

        /** Each cube takes another corner of its material, so that repeated ones do not look the same. */
        Flesh box(Mat mat, float x, float y, float z, float w, float h, float d, float grow) {
            int freeU = Math.max(1, mat.w - Mth.ceil(2.0f * (w + d)));
            int freeV = Math.max(1, mat.h - Mth.ceil(h + d));
            count++;
            boolean fixed = mat == Mat.VEINS || mat == Mat.GLOW;
            cubes.texOffs(mat.u + (fixed ? 0 : count * 13 % freeU), mat.v + (fixed ? 0 : count * 7 % freeV))
                    .addBox(x, y, z, w, h, d, new CubeDeformation(grow), su, sv);
            return this;
        }
    }

    protected final ModelPart root;
    private final List<ModelPart> skin = new ArrayList<>();
    private final List<ModelPart> flesh = new ArrayList<>();
    private final List<ModelPart> glow = new ArrayList<>();
    private final List<ModelPart> second = new ArrayList<>();

    protected ModelTaintedHost(ModelPart root) {
        this.root = root;
        root.getAllParts().forEach(p -> {
            if (p.hasChild("skin")) skin.add(p.getChild("skin"));
            if (p.hasChild("flesh")) flesh.add(p.getChild("flesh"));
            if (p.hasChild("glow")) glow.add(p.getChild("glow"));
            if (p.hasChild("second")) second.add(p.getChild("second"));
        });
        show(Pass.SKIN);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    public void show(Pass pass) {
        skin.forEach(p -> p.visible = pass == Pass.SKIN);
        flesh.forEach(p -> p.visible = pass == Pass.FLESH);
        glow.forEach(p -> p.visible = pass == Pass.GLOW);
        second.forEach(p -> p.visible = pass == Pass.SECOND);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - entity.tickCount;
        animate(entity, entity.getPhase(), entity.getPhaseTicks() + partial, entity.getOpen(partial), limbSwing, limbSwingAmount, ageInTicks,
                netHeadYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
    }

    /** @param time ticks since the phase began
     *  @param open how open the wound is */
    protected abstract void animate(T entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw, float headPitch);

    // ---- Tools ----

    protected static PartDefinition bone(PartDefinition parent, String name, PartPose pose) {
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), pose);
    }

    protected static void skin(PartDefinition bone, CubeListBuilder cubes) {
        bone.addOrReplaceChild("skin", cubes, PartPose.ZERO);
    }

    protected static void flesh(PartDefinition bone, Flesh cubes) {
        bone.addOrReplaceChild("flesh", cubes.cubes, PartPose.ZERO);
    }

    protected static void glow(PartDefinition bone, Flesh cubes) {
        bone.addOrReplaceChild("glow", cubes.cubes, PartPose.ZERO);
    }

    protected static void second(PartDefinition bone, CubeListBuilder cubes) {
        bone.addOrReplaceChild("second", cubes, PartPose.ZERO);
    }

    /** A jointed limb that grows along x: each joint is a bone inside the last one, and the tip is bone. */
    protected static void limb(PartDefinition parent, String name, PartPose pose, Mat[] mats, float[] lengths, float r0, float r1, int texWidth, int texHeight) {
        PartDefinition p = parent;
        for (int i = 0; i < lengths.length; i++) {
            float r = Mth.lerp(i / (float) (lengths.length - 1), r0, r1);
            p = bone(p, name + i, i == 0 ? pose : PartPose.offset(lengths[i - 1], 0.0f, 0.0f));
            flesh(p, new Flesh(texWidth, texHeight).box(mats[i], -0.2f, -r / 2.0f, -r / 2.0f, lengths[i] + 0.4f, r, r));
        }
    }

    /** From an offset in blocks, from the feet of the entity, to the space of the model, which hangs upside down from 1.501 blocks up. */
    protected static Vector3f toModel(EntityTaintedHost entity, Vec3 at, float partial) {
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        double side = at.x * Mth.cos(yaw) + at.z * Mth.sin(yaw);
        double front = -at.x * Mth.sin(yaw) + at.z * Mth.cos(yaw);
        return new Vector3f((float) side * 16.0f, (1.501f - (float) at.y) * 16.0f, (float) -front * 16.0f);
    }

    /** Points a piece made along z, of the given length, from one place to another of its parent, and stretches it to reach. */
    protected static void span(ModelPart piece, Vector3f from, Vector3f to, float pieceLength) {
        float dx = to.x - from.x;
        float dy = to.y - from.y;
        float dz = to.z - from.z;
        float d = Math.max(0.01f, Mth.sqrt(dx * dx + dy * dy + dz * dz));
        piece.setPos(from.x, from.y, from.z);
        piece.yRot = (float) Mth.atan2(dx, dz);
        piece.xRot = (float) -Math.asin(dy / d);
        piece.zScale = (d + 0.5f) / pieceLength;
    }

    /** A string of pieces from one place to another, which hangs a little and trembles. Too short, it is not drawn. */
    protected static void stretch(ModelPart[] string, Vector3f from, Vector3f to, float pieceLength, float age) {
        float length = from.distance(to);
        boolean shown = length > 3.0f;
        Vector3f last = from;
        for (int i = 0; i < string.length; i++) {
            string[i].visible = shown;
            if (shown) {
                float k = (i + 1.0f) / string.length;
                float bend = Mth.sin(k * Mth.PI);
                Vector3f next = new Vector3f(from).lerp(to, k).add(bend * 1.2f * Mth.sin(age * 0.6f + i), bend * Math.min(length * 0.07f, 4.0f), 0.0f);
                span(string[i], last, next, pieceLength);
                last = next;
            }
        }
    }

    /** A tentacle that grows upwards: n joints of the same length, thinner and thinner, with a bone tip. */
    protected static void chain(PartDefinition parent, String name, PartPose pose, Mat mat, int n, float len, float r0, float r1, int texWidth, int texHeight) {
        PartDefinition p = parent;
        for (int i = 0; i < n; i++) {
            float r = Mth.lerp(i / (float) (n - 1), r0, r1);
            p = bone(p, name + i, i == 0 ? pose : PartPose.offset(0.0f, -len, 0.0f));
            Flesh f = new Flesh(texWidth, texHeight).box(mat, -r / 2.0f, -len - 0.3f, -r / 2.0f, r, len + 0.6f, r);
            if (i == n - 1) {
                f.box(Mat.BONE, -r / 2.0f - 0.3f, -len - 2.0f, -0.5f, 1.0f, 2.0f, 1.0f).box(Mat.BONE, r / 2.0f - 0.7f, -len - 2.0f, -0.5f, 1.0f, 2.0f, 1.0f);
            }
            flesh(p, f);
        }
    }

    protected static ModelPart[] chain(ModelPart parent, String name, int n) {
        ModelPart[] out = new ModelPart[n];
        for (int i = 0; i < n; i++) {
            parent = parent.getChild(name + i);
            out[i] = parent;
        }
        return out;
    }

    /** Waves a tentacle, grown out to the given part of its size. */
    protected static void wave(ModelPart[] chain, float size, float curl, float amp, float time) {
        chain[0].visible = size > 0.05f;
        chain[0].xScale = chain[0].yScale = chain[0].zScale = Math.max(0.01f, size);
        for (int i = 0; i < chain.length; i++) {
            chain[i].xRot += (i == 0 ? 0.0f : curl) + amp * Mth.sin(time - i * 0.8f);
            chain[i].zRot += amp * Mth.cos(time * 0.7f - i * 0.8f);
        }
    }

    /** Goes 0 to 1 while time goes a to b, easing at both ends. */
    protected static float ramp(float time, float a, float b) {
        float k = Mth.clamp((time - a) / (b - a), 0.0f, 1.0f);
        return k * k * (3.0f - 2.0f * k);
    }
}
