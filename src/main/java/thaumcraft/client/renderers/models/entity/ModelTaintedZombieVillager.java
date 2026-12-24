package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombieVillager;

/** The two-faced villager: the head is two halves that part like jaws, over a second mouth in the chest, and it has a third arm. */
public class ModelTaintedZombieVillager extends ModelTaintedHost<EntityTaintedZombieVillager> {
    private static final int THREADS = 5;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart smallArm;
    private final ModelPart rightHead;
    private final ModelPart leftHead;
    private final ModelPart[] stalk;
    private final ModelPart[] threads = new ModelPart[THREADS];

    public ModelTaintedZombieVillager() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        smallArm = body.getChild("small_arm");
        rightHead = body.getChild("right_head");
        leftHead = body.getChild("left_head");
        stalk = chain(body, "stalk", 6);
        for (int i = 0; i < THREADS; i++) {
            threads[i] = body.getChild("thread" + i);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 64);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-2.0f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 22).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.VEINS, -2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));
        leg = bone(root, "left_leg", PartPose.offset(2.0f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.TAINT, 0.6f, 6.0f, -2.5f, 2.0f, 3.0f, 2.0f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 20).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        Flesh chest = f().box(Mat.VEINS, -4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f, 0.12f).box(Mat.MEAT, -1.6f, -11.6f, -2.2f, 3.2f, 5.6f, 1.0f)
                .box(Mat.MEAT, -1.0f, -12.6f, -1.6f, 2.0f, 1.4f, 3.2f).box(Mat.TAINT, -3.8f, -5.6f, -2.7f, 2.6f, 2.6f, 1.2f)
                .box(Mat.TAINT, 1.6f, -9.0f, 1.2f, 2.8f, 4.0f, 1.6f);
        for (int i = 0; i < 4; i++) {
            chest.box(Mat.BONE, -2.4f, -11.2f + i * 1.4f, -2.8f, 2.0f, 0.7f, 0.9f).box(Mat.BONE, 0.4f, -10.6f + i * 1.4f, -2.8f, 2.0f, 0.7f, 0.9f);
        }
        flesh(body, chest);
        glow(body, f().box(Mat.GLOW, -3.0f, -5.0f, -3.0f, 1.0f, 1.0f, 0.6f));

        // Each half of the vanilla head keeps an eye; the nose stays with the right one.
        for (int s = -1; s <= 1; s += 2) {
            boolean right = s < 0;
            PartDefinition half = bone(body, right ? "right_head" : "left_head", PartPose.offset(s * 0.6f, -12.0f, 0.0f));
            float x = right ? -3.4f : -0.6f;
            CubeListBuilder skin = CubeListBuilder.create().texOffs(right ? 0 : 4, 0).addBox(x, -10.0f, -4.0f, 4.0f, 10.0f, 8.0f);
            if (right) {
                skin.texOffs(24, 0).addBox(-0.4f, -3.0f, -6.0f, 2.0f, 4.0f, 2.0f);
            }
            skin(half, skin);
            float cut = right ? 0.3f : -1.0f;
            Flesh f = f().box(Mat.MEAT, cut, -9.7f, -3.7f, 0.7f, 9.5f, 7.4f)
                    .box(Mat.TAINT, right ? -3.8f : 1.2f, right ? -10.4f : -7.0f, right ? 0.6f : -4.4f, 2.6f, 2.6f, 3.0f);
            for (int i = 0; i < 5; i++) {
                float y = -9.4f + i * 1.9f + (right ? 0.0f : 0.9f);
                f.box(Mat.BONE, right ? 0.6f : -2.6f, y, -4.3f, 2.0f, 0.8f, 1.0f);
                f.box(Mat.BONE, right ? 0.6f : -2.2f, y, -0.6f + i % 2, 1.6f, 0.8f, 1.0f);
            }
            flesh(half, f);
            glow(half, f().box(Mat.GLOW, right ? -2.4f : 0.4f, -4.0f, -4.3f, 1.0f, 1.0f, 0.5f));
        }

        PartDefinition arm = bone(body, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(44, 22).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, -3.4f, -2.4f, -1.0f, 3.0f, 3.0f, 3.0f));
        arm = bone(body, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(44, 22).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.VEINS, -1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));
        arm = bone(body, "small_arm", PartPose.offset(3.4f, -5.0f, -1.6f));
        skin(arm, CubeListBuilder.create().texOffs(44, 22).mirror().addBox(-2.0f, -1.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.MEAT, -2.4f, -1.6f, -2.4f, 4.8f, 2.6f, 4.8f));

        chain(body, "stalk", PartPose.offset(0.0f, -12.0f, 0.4f), Mat.MEAT, 6, 2.2f, 2.0f, 1.0f, 64, 64);
        PartDefinition tip = body.getChild("stalk0").getChild("stalk1").getChild("stalk2").getChild("stalk3").getChild("stalk4").getChild("stalk5");
        flesh(tip, f().box(Mat.MEAT, -0.5f, -2.4f, -0.5f, 1.0f, 2.6f, 1.0f).box(Mat.BONE, -1.5f, -5.2f, -1.5f, 3.0f, 3.0f, 3.0f));
        glow(tip, f().box(Mat.GLOW, -0.7f, -4.4f, -1.9f, 1.4f, 1.4f, 0.6f));
        for (int i = 0; i < THREADS; i++) {
            flesh(bone(body, "thread" + i, PartPose.offset(0.0f, -13.4f - 1.7f * i, i % 2 == 0 ? -1.8f : 1.4f)), f().box(Mat.MEAT, -0.5f, -0.4f, -0.4f, 1.0f, 0.8f, 0.8f));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedZombieVillager entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.11f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        rightArm.xRot = -0.15f + 0.05f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * 0.7f * swingAmount;
        rightArm.zRot = 0.06f;
        leftArm.xRot = -1.2f + 0.08f * breath;
        leftArm.zRot = -0.05f;
        smallArm.xRot = -1.35f + 0.18f * Mth.sin(age * 0.21f);
        smallArm.yRot = -0.35f;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 1.5f * hit;
            leftArm.xRot -= 0.7f * hit;
            smallArm.xRot -= 0.6f * hit;
        }

        // The faces do not agree on where to look.
        float apart = 0.03f + 0.5f * open;
        rightHead.yRot = headYaw + 0.1f + 0.07f * Mth.sin(age * 0.07f) + 0.25f * open;
        leftHead.yRot = headYaw - 0.1f + 0.07f * Mth.sin(age * 0.09f + 2.0f) - 0.25f * open;
        rightHead.xRot = headPitch + 0.05f * breath;
        leftHead.xRot = headPitch - 0.05f * breath;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // Two breaths, one after the other.
                float k = ramp(time, 0.0f, 8.0f);
                float first = ramp(time, 0.0f, 12.0f);
                float second = ramp(time, 9.0f, 24.0f);
                float shake = 0.03f * second * Mth.sin(age * 2.5f);
                body.xRot = -0.2f * second;
                rightHead.xRot = -0.35f * first + shake;
                leftHead.xRot = -0.35f * second - shake;
                rightArm.xRot = Mth.lerp(k, rightArm.xRot, -1.1f);
                leftArm.xRot = Mth.lerp(k, leftArm.xRot, -1.1f);
                rightArm.zRot = 0.55f * k + shake;
                leftArm.zRot = -0.55f * k + shake;
            }
            case EntityTaintedZombieVillager.SCREAM -> {
                float right = 0.12f * Mth.sin(age * 2.9f);
                float left = 0.12f * Mth.sin(age * 2.5f + 2.0f);
                body.xRot = 0.16f;
                rightHead.xRot = -0.1f + right;
                leftHead.xRot = -0.1f + left;
                rightArm.xRot = 0.3f;
                leftArm.xRot = 0.3f;
                rightArm.zRot = 0.9f + right * 0.5f;
                leftArm.zRot = -0.9f + left * 0.5f;
                smallArm.xRot = -0.5f + left;
                rightLeg.xRot = -0.25f;
                leftLeg.xRot = 0.25f;
            }
            default -> {
            }
        }
        rightHead.zRot = -apart;
        leftHead.zRot = apart;
        smallArm.xScale = smallArm.yScale = smallArm.zScale = 0.7f;
        wave(stalk, Mth.clamp(open * 1.3f - 0.3f, 0.0f, 1.0f), 0.12f, 0.16f, age * 0.3f);
        for (int i = 0; i < THREADS; i++) {
            threads[i].visible = open > 0.12f;
            threads[i].xScale = Math.max(0.5f, 2.0f * Mth.sin(apart) * (1.4f + 1.7f * i) + 1.0f);
            threads[i].zRot = 0.08f * Mth.sin(age * 0.5f + i);
        }
    }
}
