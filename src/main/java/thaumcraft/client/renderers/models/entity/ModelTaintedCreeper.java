package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCreeper;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;

/** The flower creeper: the head is cut in four petals with teeth inside, over a slit chest and two extra legs. */
public class ModelTaintedCreeper extends ModelTaintedHost<EntityTaintedCreeper> {
    private static final int TENTACLES = 5;
    private static final String[] LEGS = { "right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg" };

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart heart;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] petals = new ModelPart[4];
    private final ModelPart[] limbs = new ModelPart[2];
    private final ModelPart[][] tentacles = new ModelPart[TENTACLES][];

    public ModelTaintedCreeper() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        head = body.getChild("head");
        heart = head.getChild("heart");
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild(LEGS[i]);
            petals[i] = head.getChild("petal" + i);
        }
        limbs[0] = body.getChild("limb0");
        limbs[1] = body.getChild("limb1");
        for (int i = 0; i < TENTACLES; i++) {
            tentacles[i] = chain(head, "tentacle" + i + "_", 6);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int i = 0; i < 4; i++) {
            PartDefinition leg = bone(root, LEGS[i], PartPose.offset(i % 2 == 0 ? -2.0f : 2.0f, 18.0f, i < 2 ? 4.0f : -4.0f));
            skin(leg, CubeListBuilder.create().texOffs(0, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 6.0f, 4.0f));
        }

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 18.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        Flesh chest = f().box(Mat.VEINS, -4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f, 0.12f).box(Mat.MEAT, -1.3f, -10.4f, -2.2f, 2.6f, 8.4f, 1.0f)
                .box(Mat.TAINT, 2.4f, -5.4f, -1.4f, 2.4f, 2.8f, 2.8f).box(Mat.TAINT, -4.8f, -8.6f, -0.8f, 2.0f, 2.6f, 2.4f)
                .box(Mat.TAINT, -4.2f, -12.2f, -2.2f, 8.4f, 1.6f, 4.4f);
        for (int i = 0; i < 5; i++) {
            chest.box(Mat.BONE, -2.2f, -10.0f + i * 1.6f, -2.8f, 2.0f, 0.7f, 0.9f).box(Mat.BONE, 0.2f, -9.2f + i * 1.6f, -2.8f, 2.0f, 0.7f, 0.9f);
        }
        flesh(body, chest);
        glow(body, f().box(Mat.GLOW, 2.6f, -9.4f, -2.5f, 1.2f, 1.2f, 0.6f).box(Mat.GLOW, -3.6f, -3.6f, -2.5f, 1.0f, 1.0f, 0.6f));

        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        PartDefinition heart = bone(head, "heart", PartPose.offset(0.0f, -2.4f, 0.0f));
        flesh(heart, f().box(Mat.MEAT, -2.0f, -2.0f, -2.0f, 4.0f, 4.4f, 4.0f));
        glow(heart, f().box(Mat.GLOW, -1.0f, -2.5f, -1.0f, 2.0f, 1.0f, 2.0f));
        // Quarters of the vanilla head, hinged near its lower corners: right front, left front, right back, left back.
        int[] tex = { 4, 8, 16, 12 };
        for (int i = 0; i < 4; i++) {
            float a = i % 2 == 0 ? -1.0f : 1.0f;
            float b = i < 2 ? -1.0f : 1.0f;
            PartDefinition petal = bone(head, "petal" + i, PartPose.offset(a * 2.6f, -0.4f, b * 2.6f));
            float x = (a < 0.0f ? -4.0f : 0.0f) - a * 2.6f;
            float z = (b < 0.0f ? -4.0f : 0.0f) - b * 2.6f;
            skin(petal, CubeListBuilder.create().texOffs(tex[i], 4).addBox(x, -7.6f, z, 4.0f, 8.0f, 4.0f));
            // The two cut faces look at the middle of the head.
            float cx = -a * 2.6f;
            float cz = -b * 2.6f;
            Flesh f = f().box(Mat.MEAT, cx - 0.25f, -7.4f, z + 0.2f, 0.5f, 7.6f, 3.6f).box(Mat.MEAT, x + 0.2f, -7.4f, cz - 0.25f, 3.6f, 7.6f, 0.5f)
                    .box(Mat.BONE, cx + a * 0.8f - 0.5f, -9.4f, cz + b * 0.8f - 0.5f, 1.0f, 2.2f, 1.0f);
            for (int j = 0; j < 4; j++) {
                float y = -6.9f + j * 1.7f + (i % 3 == 0 ? 0.0f : 0.8f);
                f.box(Mat.BONE, cx - 0.8f, y, cz + b * 3.0f - 0.45f, 1.6f, 0.8f, 0.9f).box(Mat.BONE, cx + a * 3.0f - 0.45f, y, cz - 0.8f, 0.9f, 0.8f, 1.6f);
            }
            if (i == 1 || i == 2) {
                f.box(Mat.TAINT, x + (a < 0.0f ? -0.4f : 1.8f), -5.0f, z + (b < 0.0f ? -0.4f : 1.8f), 2.6f, 3.0f, 2.6f);
            }
            flesh(petal, f);
        }
        for (int i = 0; i < TENTACLES; i++) {
            float turn = i * Mth.TWO_PI / TENTACLES + 0.3f;
            String name = "tentacle" + i + "_";
            chain(head, name, PartPose.offsetAndRotation(Mth.cos(turn) * 1.4f, -2.6f, Mth.sin(turn) * 1.4f, -0.45f * Mth.sin(turn), 0.0f, 0.45f * Mth.cos(turn)),
                    i % 2 == 0 ? Mat.TAINT : Mat.MEAT, 6, 2.3f, 1.6f, 0.8f, 64, 32);
            if (i % 2 == 1) {
                PartDefinition tip = head;
                for (int j = 0; j < 6; j++) {
                    tip = tip.getChild(name + j);
                }
                flesh(tip, f().box(Mat.MEAT, -0.4f, -2.4f, -0.4f, 0.8f, 2.6f, 0.8f).box(Mat.BONE, -1.4f, -5.0f, -1.4f, 2.8f, 2.8f, 2.8f));
                glow(tip, f().box(Mat.GLOW, -0.7f, -4.3f, -1.8f, 1.4f, 1.4f, 0.6f));
            }
        }
        for (int s = 0; s < 2; s++) {
            PartDefinition limb = bone(body, "limb" + s, PartPose.offsetAndRotation(s == 0 ? 3.0f : -3.0f, -5.0f, 1.4f, 0.0f, s == 0 ? -0.6f : Mth.PI + 0.6f, 0.0f));
            PartDefinition up = bone(limb, "up", PartPose.ZERO);
            flesh(up, f().box(Mat.MEAT, 0.0f, -0.8f, -0.8f, 6.0f, 1.6f, 1.6f));
            flesh(bone(up, "low", PartPose.offset(5.6f, 0.0f, 0.0f)), f().box(Mat.TAINT, 0.0f, -0.6f, -0.6f, 5.0f, 1.2f, 1.2f).box(Mat.BONE, 4.6f, -0.5f, -0.5f, 3.6f, 1.0f, 1.0f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedCreeper entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.12f);
        for (int i = 0; i < 4; i++) {
            legs[i].xRot = Mth.cos(swing * 0.6662f + (i == 0 || i == 3 ? 0.0f : Mth.PI)) * 1.4f * swingAmount;
        }
        head.yRot = headYaw * (1.0f - open);
        head.xRot = headPitch * (1.0f - open);
        float shake = 0.0f;
        if (phase == EntityTaintedHost.WARN) {
            float k = ramp(time, 6.0f, EntityTaintedCreeper.WARN_TICKS);
            shake = k * Mth.sin(age * 2.7f);
            body.xScale = 1.0f + 0.22f * k + 0.03f * shake;
            body.zScale = 1.0f + 0.35f * k + 0.03f * shake;
            head.zRot = 0.05f * shake;
            // The flower keeps its size on top of the swollen body.
            head.xScale = 1.08f / body.xScale;
            head.zScale = 1.08f / body.zScale;
        }
        float petal = 0.03f + 0.02f * breath + 1.15f * open + 0.05f * shake;
        for (int i = 0; i < 4; i++) {
            float a = i % 2 == 0 ? -1.0f : 1.0f;
            float b = i < 2 ? -1.0f : 1.0f;
            petals[i].xRot = -b * petal;
            petals[i].zRot = a * petal;
        }
        float beat = 1.0f + 0.05f * breath + 0.3f * open + 0.08f * shake;
        heart.xScale = heart.yScale = heart.zScale = beat;
        for (int i = 0; i < TENTACLES; i++) {
            wave(tentacles[i], Mth.clamp(open * 1.2f - 0.2f, 0.0f, 1.0f), i % 2 == 0 ? 0.08f : -0.06f, 0.18f, age * 0.45f + i * 1.3f);
        }
        for (int s = 0; s < 2; s++) {
            float step = swing * 0.9f + s * Mth.PI;
            ModelPart up = limbs[s].getChild("up");
            limbs[s].yRot += Mth.cos(step) * 0.5f * swingAmount;
            up.zRot = -0.55f - 0.35f * Math.max(0.0f, Mth.sin(step)) * swingAmount + 0.03f * breath - 0.25f * open;
            up.getChild("low").zRot = 1.55f + 0.15f * open;
        }
    }
}
