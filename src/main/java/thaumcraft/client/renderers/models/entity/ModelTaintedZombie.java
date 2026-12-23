package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombie;

/** The split zombie: the body is cut in steps from the left shoulder to the right hip, and both halves turn at the waist. */
public class ModelTaintedZombie extends ModelTaintedHost<EntityTaintedZombie> {
    /** Where each two pixel row of the body is cut, from the shoulders down. */
    private static final int[] CUT = { 3, 2, 1, 0, -1, -1 };

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart headHalf;
    private final ModelPart armHalf;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart[] tongue;
    private final ModelPart[] tentacle;
    private final ModelPart[] threads = new ModelPart[4];

    public ModelTaintedZombie() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        headHalf = root.getChild("head_half");
        armHalf = root.getChild("arm_half");
        head = headHalf.getChild("head");
        rightArm = headHalf.getChild("right_arm");
        leftArm = armHalf.getChild("left_arm");
        tongue = chain(headHalf, "tongue", 6);
        tentacle = chain(armHalf, "tentacle", 5);
        for (int i = 0; i < threads.length; i++) {
            threads[i] = headHalf.getChild("thread" + i);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 64);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.VEINS, -2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));
        leg = bone(root, "left_leg", PartPose.offset(1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.TAINT, 0.8f, 3.0f, -2.6f, 2.0f, 3.0f, 2.0f));

        // The half with the head. Both pivots are on the waist, at y 12.
        PartDefinition a = bone(root, "head_half", PartPose.offset(-1.0f, 12.0f, 0.0f));
        PartDefinition b = bone(root, "arm_half", PartPose.offset(0.0f, 12.0f, 0.0f));
        CubeListBuilder skinA = CubeListBuilder.create();
        CubeListBuilder skinB = CubeListBuilder.create();
        Flesh fleshA = f();
        Flesh fleshB = f();
        for (int i = 0; i < CUT.length; i++) {
            int c = CUT[i];
            float y = -12.0f + 2 * i;
            // The front of the vanilla body starts at (20, 20).
            skinA.texOffs(16, 16 + 2 * i).addBox(-3.0f, y, -2.0f, c + 4.0f, 2.0f, 4.0f);
            skinB.texOffs(20 + c, 16 + 2 * i).addBox(c, y, -2.0f, 4.0f - c, 2.0f, 4.0f);
            fleshA.box(Mat.MEAT, c, y, -1.7f, 1.7f, 2.0f, 3.4f);
            fleshB.box(Mat.MEAT, c - 0.7f, y, -1.5f, 1.4f, 2.0f, 3.0f);
            if (i < 5) {
                float len = i % 2 == 0 ? 3.0f : 2.0f;
                fleshA.box(Mat.BONE, c + 1.0f, y + 0.2f, -2.5f, len, 1.0f, 1.0f);
                fleshB.box(Mat.BONE, c - len + 0.5f, y + 1.2f, -2.4f, len, 1.0f, 1.0f);
                fleshA.box(Mat.BONE, c + 1.0f, y + 0.8f, 1.5f, len, 1.0f, 1.0f);
                fleshB.box(Mat.BONE, c - len + 0.5f, y - 0.2f, 1.4f, len, 1.0f, 1.0f);
            }
        }
        fleshA.box(Mat.TAINT, -3.4f, -5.0f, -2.6f, 2.0f, 2.0f, 1.0f);
        fleshB.box(Mat.TAINT, 2.0f, -3.4f, 1.2f, 2.4f, 2.4f, 1.6f);
        skin(a, skinA);
        skin(b, skinB);
        flesh(a, fleshA);
        flesh(b, fleshB);
        glow(b, f().box(Mat.GLOW, 2.0f, -8.0f, -2.6f, 2.0f, 2.0f, 1.0f).box(Mat.GLOW, 1.4f, -4.4f, -2.5f, 1.0f, 1.0f, 1.0f));

        PartDefinition head = bone(a, "head", PartPose.offset(1.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f));
        flesh(head, f().box(Mat.VEINS, -4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, 0.12f).box(Mat.TAINT, 1.0f, -9.0f, -2.0f, 3.6f, 3.0f, 4.0f)
                .box(Mat.TAINT, 2.8f, -6.0f, 0.0f, 2.0f, 4.0f, 3.0f).box(Mat.MEAT, 0.5f, -2.0f, -4.4f, 3.0f, 1.0f, 1.0f));
        glow(head, f().box(Mat.GLOW, 1.0f, -5.0f, -4.6f, 2.0f, 2.0f, 1.0f));

        PartDefinition arm = bone(a, "right_arm", PartPose.offset(-4.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.VEINS, -3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f).box(Mat.TAINT, -3.5f, 3.0f, -2.5f, 2.0f, 2.0f, 2.0f));
        arm = bone(b, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, 1.4f, -2.6f, -1.4f, 2.4f, 3.0f, 3.0f).box(Mat.BONE, -0.8f, 9.0f, -2.4f, 1.0f, 4.0f, 1.0f)
                .box(Mat.BONE, 0.6f, 9.0f, -2.4f, 1.0f, 5.0f, 1.0f).box(Mat.BONE, 2.0f, 9.0f, -2.4f, 1.0f, 4.0f, 1.0f));

        chain(a, "tongue", PartPose.offsetAndRotation(1.0f, -5.0f, -0.5f, 1.9f, 0.0f, 0.0f), Mat.MEAT, 6, 2.6f, 2.4f, 1.2f, 64, 64);
        chain(b, "tentacle", PartPose.offsetAndRotation(0.5f, -4.0f, 0.5f, 0.9f, 0.0f, -0.5f), Mat.TAINT, 5, 2.4f, 1.8f, 0.9f, 64, 64);
        for (int i = 0; i < 4; i++) {
            PartDefinition t = bone(a, "thread" + i, PartPose.offset(CUT[i] + 1.4f, -10.6f + 2.2f * i, i % 2 == 0 ? -0.9f : 0.9f));
            flesh(t, f().box(Mat.MEAT, 0.0f, 0.0f, 0.0f, 1.0f, 0.7f, 0.7f));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedZombie entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.12f);
        headHalf.zRot = -0.45f * open - 0.02f * breath;
        armHalf.zRot = 0.8f * open + 0.03f * breath;
        head.yRot = headYaw;
        head.xRot = headPitch;
        // A twitch now and then.
        head.zRot = 0.18f + 0.25f * Math.max(0.0f, Mth.sin(age * 0.11f) - 0.9f) * 10.0f * Mth.sin(age * 2.1f) * 0.4f;

        boolean charging = phase == EntityTaintedZombie.CHARGE;
        float walk = charging ? age * 0.9f : swing * 0.6662f;
        float amount = charging ? 0.9f : swingAmount;
        rightLeg.xRot = Mth.cos(walk) * 1.3f * amount;
        leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.3f * amount;

        rightArm.xRot = -1.15f + 0.08f * breath + Mth.cos(walk) * 0.25f * amount;
        leftArm.xRot = -0.35f + 0.1f * breath + Mth.cos(walk + Mth.PI) * 0.6f * amount;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 0.9f * hit;
            leftArm.xRot -= 1.2f * hit;
        }

        switch (phase) {
            case EntityTaintedHost.WARN -> {
                float k = ramp(time, 0.0f, 8.0f);
                float shake = 0.05f * k * Mth.sin(age * 2.6f);
                headHalf.xRot = -0.22f * k;
                armHalf.xRot = -0.15f * k;
                head.xRot = -0.55f * k + shake;
                head.zRot += shake;
                rightArm.xRot = Mth.lerp(k, rightArm.xRot, -0.6f);
                rightArm.zRot = 0.9f * k + shake;
                leftArm.xRot = Mth.lerp(k, leftArm.xRot, -0.6f);
                leftArm.zRot = -0.7f * k - shake;
            }
            case EntityTaintedZombie.CHARGE -> {
                headHalf.xRot = 0.25f;
                armHalf.xRot = 0.25f;
                rightArm.xRot = -1.7f;
                rightArm.zRot = 0.6f;
                leftArm.xRot = -1.7f;
                leftArm.zRot = -0.5f;
            }
            case EntityTaintedZombie.CHEW -> {
                float shake = 0.06f * Mth.sin(age * 2.2f);
                headHalf.xRot = 0.15f + shake;
                armHalf.xRot = 0.15f - shake;
                head.xRot = 0.45f - 0.4f * open;
                rightArm.xRot = -1.45f;
                rightArm.yRot = -0.55f;
                leftArm.xRot = -1.45f;
                leftArm.yRot = 0.75f;
            }
            case EntityTaintedZombie.SPIT -> {
                float k = 1.0f - ramp(time, 6.0f, 14.0f);
                headHalf.xRot = 0.35f * k;
                armHalf.xRot = 0.35f * k;
                head.xRot = -0.5f * k;
                rightArm.zRot = 1.0f * k;
                leftArm.zRot = -1.0f * k;
            }
            case EntityTaintedZombie.STAGGER -> {
                float sway = 0.18f * Mth.sin(age * 0.45f);
                headHalf.xRot = 0.45f;
                armHalf.xRot = 0.55f;
                headHalf.zRot += sway;
                armHalf.zRot += sway;
                head.xRot = 0.4f;
                rightArm.xRot = -0.3f;
                leftArm.xRot = -0.2f;
            }
            default -> {
            }
        }

        float out = Mth.clamp(open * 1.15f - 0.15f, 0.0f, 1.0f);
        wave(tongue, out, -0.12f, 0.16f, age * 0.35f);
        wave(tentacle, out, 0.2f, 0.18f, age * 0.3f + 2.0f);
        // The threads of flesh stretch between the halves; the higher the row, the wider the gap.
        for (int i = 0; i < threads.length; i++) {
            threads[i].xScale = Math.max(0.3f, open * 1.25f * (10.6f - 2.2f * i));
            threads[i].zRot = 0.5f * open;
        }
    }
}
