package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSilverfish;

/** The centipede silverfish: the segments of the back open in two and twelve fingers carry it. Underground only a mound shows. */
public class ModelTaintedSilverfish extends ModelTaintedHost<EntityTaintedSilverfish> {
    private static final int[][] SIZES = { { 3, 2, 2 }, { 4, 3, 2 }, { 6, 4, 3 }, { 3, 3, 3 }, { 2, 2, 3 }, { 2, 1, 2 }, { 1, 1, 2 } };
    private static final int[][] TEXS = { { 0, 0 }, { 0, 4 }, { 0, 9 }, { 0, 16 }, { 0, 22 }, { 11, 0 }, { 13, 4 } };
    private static final float[] Z = { -3.5f, -1.5f, 1.0f, 4.0f, 7.0f, 9.5f, 11.5f };
    private static final int FINGERS = 6;
    private static final int MOUND = 5;

    private final ModelPart body;
    private final ModelPart mound;
    private final ModelPart[] segments = new ModelPart[7];
    private final ModelPart[][] tentacles = new ModelPart[3][];

    public ModelTaintedSilverfish() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        mound = root.getChild("mound");
        for (int i = 0; i < 7; i++) {
            segments[i] = body.getChild("segment" + i);
        }
        for (int i = 0; i < 3; i++) {
            tentacles[i] = chain(body, "tentacle" + i + "_", 4);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 23.0f, 0.0f));
        for (int i = 0; i < 7; i++) {
            float w = SIZES[i][0];
            float h = SIZES[i][1];
            float d = SIZES[i][2];
            PartDefinition seg = bone(body, "segment" + i, PartPose.offset(0.0f, 0.0f, Z[i]));
            if (i > 4) {
                skin(seg, CubeListBuilder.create().texOffs(TEXS[i][0], TEXS[i][1]).addBox(-w / 2.0f, -h, -d / 2.0f, w, h, d));
                continue;
            }
            for (int s = -1; s <= 1; s += 2) {
                PartDefinition half = bone(seg, s < 0 ? "right" : "left", PartPose.ZERO);
                int tex = TEXS[i][0] + (s < 0 ? 0 : (int) (w / 2.0f));
                skin(half, CubeListBuilder.create().texOffs(tex, TEXS[i][1]).addBox(s < 0 ? -w / 2.0f : 0.0f, -h, -d / 2.0f, w / 2.0f, h, d));
                Flesh f = f().box(Mat.MEAT, s < 0 ? -0.4f : 0.0f, -h + 0.1f, -d / 2.0f + 0.1f, 0.4f, h - 0.2f, d - 0.2f);
                if (i == 0) {
                    // The jaws.
                    f.box(Mat.BONE, s < 0 ? -1.4f : 0.4f, -1.4f, -2.6f, 1.0f, 1.0f, 2.0f);
                } else {
                    f.box(Mat.BONE, s < 0 ? -1.0f : 0.0f, -h - 1.0f, -d / 2.0f + (s < 0 ? 0.0f : 1.0f), 1.0f, 2.0f, 1.0f);
                    f.box(Mat.TAINT, s < 0 ? -w / 2.0f - 0.3f : w / 2.0f - 1.0f, -h - 0.3f, -0.6f, 1.3f, 1.3f, 1.3f);
                }
                flesh(half, f);
            }
        }
        glow(body.getChild("segment0"), f().box(Mat.GLOW, -1.7f, -2.4f, -0.8f, 1.0f, 1.0f, 1.0f).box(Mat.GLOW, 0.7f, -2.4f, -0.8f, 1.0f, 1.0f, 1.0f));
        for (int i = 0; i < FINGERS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                PartDefinition up = bone(body, "finger" + i + (s < 0 ? "r" : "l"), PartPose.offset(s * 1.2f, -0.6f, -2.5f + i * 1.9f));
                flesh(up, f().box(Mat.PINK, s < 0 ? -3.0f : 0.0f, -0.5f, -0.5f, 3.0f, 1.0f, 1.0f));
                PartDefinition low = bone(up, "low", PartPose.offset(s * 2.8f, 0.0f, 0.0f));
                flesh(low, f().box(Mat.PINK, -0.5f, -0.4f, -0.5f, 1.0f, 3.0f, 1.0f).box(Mat.BONE, -0.4f, 2.4f, -0.6f, 0.8f, 0.8f, 0.8f));
            }
        }
        for (int i = 0; i < 3; i++) {
            chain(body, "tentacle" + i + "_", PartPose.offset(0.0f, -2.0f, -1.0f + i * 3.0f), i == 1 ? Mat.TAINT : Mat.MEAT, 4, 2.0f, 1.2f, 0.8f, 64, 32);
        }
        PartDefinition mound = bone(root, "mound", PartPose.offset(0.0f, 24.0f, 0.0f));
        for (int i = 0; i < MOUND; i++) {
            float s = 7.0f - i;
            PartDefinition m = bone(mound, "m" + i, PartPose.offsetAndRotation(i % 2 - 0.5f, 0.0f, i * 3.2f - 2.0f, 0.0f, i * 0.7f, 0.0f));
            flesh(m, f().box(Mat.TAINT, -s / 2.0f, -s * 0.5f, -s / 2.0f, s, s * 0.7f, s));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedSilverfish entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        boolean under = entity.isUnderground();
        body.visible = !under;
        mound.visible = under;
        if (under) {
            float shake = phase == EntityTaintedHost.WARN ? 2.2f : 1.0f;
            for (int i = 0; i < MOUND; i++) {
                ModelPart m = mound.getChild("m" + i);
                m.y += shake * 0.7f * Mth.sin(age * 1.1f + i * 1.3f);
                m.zRot = shake * 0.06f * Mth.sin(age * 1.9f + i);
                if (phase == EntityTaintedHost.WARN) {
                    // It gathers under the spot.
                    m.z = Mth.lerp(ramp(time, 0.0f, 8.0f), m.z, (i - 2) * 1.6f);
                }
            }
            return;
        }
        for (int i = 0; i < 7; i++) {
            float bend = Mth.cos(age * 0.7f + i * 0.47f) * (0.06f + 0.12f * Math.min(1.0f, swingAmount * 2.0f));
            segments[i].yRot = bend * (1 + Math.abs(i - 2)) * 0.6f;
            segments[i].x = Mth.sin(age * 0.7f + i * 0.47f) * 0.35f * Math.abs(i - 2) * (0.3f + Math.min(1.0f, swingAmount * 2.0f));
            if (i < 5) {
                float a = open * (1.1f - i * 0.1f) + 0.04f * Mth.sin(age * 0.2f - i);
                if (i == 0) {
                    segments[i].getChild("right").yRot = a * 0.8f;
                    segments[i].getChild("left").yRot = -a * 0.8f;
                } else {
                    segments[i].getChild("right").zRot = -a;
                    segments[i].getChild("left").zRot = a;
                }
            }
        }
        for (int i = 0; i < FINGERS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                ModelPart up = body.getChild("finger" + i + (s < 0 ? "r" : "l"));
                float step = swing * 1.8f + i * 1.1f + (s < 0 ? 0.0f : Mth.PI);
                float idle = 0.05f * Mth.sin(age * 0.3f + i * 1.7f);
                up.zRot = -s * (0.55f + 0.35f * Math.max(0.0f, Mth.sin(step)) * Math.min(1.0f, swingAmount * 2.0f) + idle);
                up.yRot = Mth.cos(step) * 0.5f * Math.min(1.0f, swingAmount * 2.0f);
                up.getChild("low").zRot = s * 0.35f;
            }
        }
        for (int i = 0; i < 3; i++) {
            wave(tentacles[i], Mth.clamp(open * 1.2f - 0.2f, 0.0f, 1.0f), (i - 1) * 0.15f, 0.2f, age * 0.5f + i * 2.0f);
        }
        switch (phase) {
            case EntityTaintedSilverfish.DIG, EntityTaintedSilverfish.DIG_AWAY -> dive(ramp(time, 0.0f, EntityTaintedSilverfish.DIG_TICKS - 2));
            case EntityTaintedSilverfish.EMERGE -> dive(1.0f - ramp(time, 0.0f, EntityTaintedSilverfish.DIG_TICKS));
            case EntityTaintedSilverfish.BURST -> {
                float k = 1.0f - ramp(time, 9.0f, 16.0f);
                body.xRot = -1.45f * k;
                body.y -= 4.0f * k;
                body.z -= 2.0f * k;
            }
            default -> {
            }
        }
    }

    private void dive(float k) {
        body.xRot = 1.0f * k;
        body.y += 9.0f * k;
    }
}
