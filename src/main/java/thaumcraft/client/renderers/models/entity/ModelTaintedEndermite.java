package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEndermite;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;

/** The endermite cluster: the back has burst into a ring of teeth, and five stalks with heads and eyes come out of it. */
public class ModelTaintedEndermite extends ModelTaintedHost<EntityTaintedEndermite> {
    private static final int STALKS = 5;
    private static final int LEGS = 4;

    private final ModelPart body;
    private final ModelPart face;
    private final ModelPart jaw;
    private final ModelPart[] tail = new ModelPart[2];
    private final ModelPart[][] stalks = new ModelPart[STALKS][];

    public ModelTaintedEndermite() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        face = body.getChild("face");
        jaw = body.getChild("jaw");
        tail[0] = body.getChild("tail0");
        tail[1] = body.getChild("tail1");
        for (int i = 0; i < STALKS; i++) {
            stalks[i] = chain(body, "stalk" + i + "_", 3);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 24.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 5).addBox(-3.0f, -4.5f, -2.5f, 6.0f, 4.0f, 5.0f));
        Flesh top = f().box(Mat.MEAT, -2.2f, -4.9f, -1.8f, 4.4f, 0.6f, 3.6f).box(Mat.TAINT, 1.8f, -3.6f, 1.0f, 1.8f, 2.0f, 1.8f)
                .box(Mat.TAINT, -3.5f, -2.8f, -2.0f, 1.4f, 1.6f, 1.6f);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9.0f;
            top.box(Mat.BONE, Mth.cos(a) * 2.4f - 0.35f, -5.9f + i % 2 * 0.4f, Mth.sin(a) * 2.0f - 0.35f, 0.7f, 1.4f, 0.7f);
        }
        flesh(body, top);

        PartDefinition face = bone(body, "face", PartPose.offset(0.0f, -2.0f, -2.5f));
        skin(face, CubeListBuilder.create().texOffs(0, 0).addBox(-2.0f, -1.7f, -2.0f, 4.0f, 2.0f, 2.0f));
        PartDefinition jaw = bone(body, "jaw", PartPose.offset(0.0f, -1.6f, -2.5f));
        skin(jaw, CubeListBuilder.create().texOffs(0, 2).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 1.0f, 2.0f));
        Flesh upper = f().box(Mat.MEAT, -1.8f, 0.1f, -1.8f, 3.6f, 0.3f, 1.8f);
        Flesh lower = f().box(Mat.MEAT, -1.8f, -0.1f, -1.8f, 3.6f, 0.3f, 1.8f);
        for (int i = 0; i < 4; i++) {
            upper.box(Mat.BONE, -1.8f + i, 0.1f, -2.3f, 0.6f, 1.0f, 0.6f);
            lower.box(Mat.BONE, -1.4f + i * 0.9f, -0.8f, -2.2f, 0.5f, 0.9f, 0.5f);
        }
        flesh(face, upper);
        flesh(jaw, lower);
        glow(face, f().box(Mat.GLOW, -1.6f, -1.2f, -2.2f, 0.8f, 0.8f, 0.4f).box(Mat.GLOW, 0.8f, -1.2f, -2.2f, 0.8f, 0.8f, 0.4f));
        skin(bone(body, "tail0", PartPose.offset(0.0f, 0.0f, 3.0f)), CubeListBuilder.create().texOffs(0, 14).addBox(-1.5f, -3.4f, -0.5f, 3.0f, 3.0f, 1.0f));
        skin(bone(body, "tail1", PartPose.offset(0.0f, 0.0f, 4.0f)), CubeListBuilder.create().texOffs(0, 18).addBox(-0.5f, -2.4f, -0.5f, 1.0f, 2.0f, 1.0f));

        for (int i = 0; i < LEGS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                PartDefinition up = bone(body, "leg" + i + (s < 0 ? "r" : "l"), PartPose.offset(s * 2.6f, -1.8f, -1.9f + i * 1.3f));
                flesh(up, f().box(Mat.MEAT, s < 0 ? -2.4f : 0.0f, -0.4f, -0.4f, 2.4f, 0.8f, 0.8f));
                PartDefinition low = bone(up, "low", PartPose.offset(s * 2.2f, 0.0f, 0.0f));
                flesh(low, f().box(Mat.MEAT, -0.35f, -0.3f, -0.35f, 0.7f, 2.0f, 0.7f).box(Mat.BONE, -0.3f, 1.6f, -0.3f, 0.6f, 1.3f, 0.6f));
            }
        }
        for (int i = 0; i < STALKS; i++) {
            float a = i * Mth.TWO_PI / STALKS;
            String name = "stalk" + i + "_";
            chain(body, name, PartPose.offsetAndRotation(Mth.sin(a) * 1.1f, -4.6f, -Mth.cos(a) * 0.9f, 0.6f * Mth.cos(a), 0.0f, 0.6f * Mth.sin(a)),
                    i % 2 == 0 ? Mat.TAINT : Mat.MEAT, 3, 1.5f, 1.4f, 1.0f, 64, 32);
            PartDefinition tip = body.getChild(name + 0).getChild(name + 1).getChild(name + 2);
            Flesh end = f().box(i % 2 == 0 ? Mat.TAINT : Mat.MEAT, -0.5f, -1.8f, -0.5f, 1.0f, 2.1f, 1.0f);
            if (i % 2 == 0) {
                // A small head of its own.
                skin(tip, CubeListBuilder.create().texOffs(0, 0).addBox(-2.0f, -3.6f, -1.2f, 4.0f, 2.0f, 2.0f));
                end.box(Mat.BONE, -1.5f, -4.3f, -0.6f, 0.6f, 0.9f, 0.6f).box(Mat.BONE, -0.3f, -4.5f, -0.6f, 0.6f, 1.0f, 0.6f).box(Mat.BONE, 0.9f, -4.3f, -0.6f, 0.6f, 0.9f, 0.6f);
            } else {
                end.box(Mat.BONE, -1.0f, -3.6f, -1.0f, 2.0f, 2.0f, 2.0f);
                glow(tip, f().box(Mat.GLOW, -0.5f, -3.1f, -1.2f, 1.0f, 1.0f, 0.4f));
            }
            flesh(tip, end);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedEndermite entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.25f);
        float amount = Math.min(1.0f, swingAmount * 2.0f);
        float width = 1.0f + 0.03f * breath;
        float height = 1.0f - 0.03f * breath;
        float stalk = 0.55f + 0.05f * breath;
        float bite = 0.12f + 0.08f * breath;
        body.yRot = 0.08f * Mth.sin(swing * 1.5f) * amount;
        if (attackTime > 0.0f) {
            bite += 0.9f * Mth.sin(attackTime * Mth.PI);
        }
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // It swells and beats, faster at the end.
                float k = ramp(time, 0.0f, EntityTaintedEndermite.WARN_TICKS - 4);
                float beat = 0.07f * k * Mth.sin(time * (0.6f + 0.03f * time));
                width = 1.0f + 0.4f * k + beat;
                height = 1.0f + 0.35f * k - beat;
                stalk = 0.55f + 0.45f * k;
                bite = 0.6f * k;
                body.zRot = 0.05f * k * Mth.sin(age * 2.3f);
            }
            case EntityTaintedEndermite.SPLIT -> {
                float k = ramp(time, 0.0f, 4.0f);
                width = Mth.lerp(k, 1.4f, 0.85f);
                height = Mth.lerp(k, 1.35f, 0.6f) + 0.03f * breath;
                stalk = 0.0f;
                bite = 0.5f + 0.2f * breath;
            }
            case EntityTaintedEndermite.GATHER -> {
                float k = ramp(time, 0.0f, 9.0f);
                width = Mth.lerp(k, 0.85f, 1.0f) + 0.2f * Mth.sin(k * Mth.PI);
                height = Mth.lerp(k, 0.6f, 1.0f) + 0.25f * Mth.sin(k * Mth.PI);
                stalk = 0.55f * k;
            }
            default -> {
            }
        }
        body.xScale = body.zScale = width;
        body.yScale = height;
        face.xRot = -bite * 0.7f;
        jaw.xRot = bite;
        for (int i = 0; i < 2; i++) {
            tail[i].x = 0.4f * (i + 1) * Mth.sin(age * 0.5f + i);
        }
        for (int i = 0; i < LEGS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                ModelPart up = body.getChild("leg" + i + (s < 0 ? "r" : "l"));
                float step = swing * 2.0f + i * 1.4f + (s < 0 ? 0.0f : Mth.PI);
                up.zRot = -s * (0.5f + 0.4f * Math.max(0.0f, Mth.sin(step)) * amount + 0.04f * Mth.sin(age * 0.3f + i));
                up.yRot = Mth.cos(step) * 0.5f * amount;
                up.getChild("low").zRot = s * 0.3f;
            }
        }
        for (int i = 0; i < STALKS; i++) {
            wave(stalks[i], stalk, 0.0f, 0.14f + 0.1f * open, age * 0.3f + i * 1.3f);
        }
    }
}
