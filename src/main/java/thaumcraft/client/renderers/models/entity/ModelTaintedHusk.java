package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHusk;

/** The rib cage husk: the front of the chest is two doors hinged at the sides, with the ribs as teeth, over a cavity with an eye. */
public class ModelTaintedHusk extends ModelTaintedHost<EntityTaintedHusk> {
    private static final int TENTACLES = 4;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart back;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightDoor;
    private final ModelPart leftDoor;
    private final ModelPart heart;
    private final ModelPart[][] tentacles = new ModelPart[TENTACLES][];

    public ModelTaintedHusk() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        back = root.getChild("back");
        head = back.getChild("head");
        rightArm = back.getChild("right_arm");
        leftArm = back.getChild("left_arm");
        rightDoor = back.getChild("right_door");
        leftDoor = back.getChild("left_door");
        heart = back.getChild("heart");
        for (int i = 0; i < TENTACLES; i++) {
            tentacles[i] = chain(back, "tentacle" + i + "_", 5);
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
        flesh(leg, f().box(Mat.TAINT, -2.4f, 1.0f, -2.4f, 2.0f, 3.0f, 2.0f));
        leg = bone(root, "left_leg", PartPose.offset(1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.VEINS, -2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));

        // Everything above the waist turns on it. The front of the vanilla body starts at (20, 20).
        PartDefinition back = bone(root, "back", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(back, CubeListBuilder.create().texOffs(20, 18).addBox(-4.0f, -12.0f, 0.0f, 8.0f, 12.0f, 2.0f)
                .texOffs(18, 29).addBox(-4.0f, -1.0f, -2.0f, 8.0f, 1.0f, 2.0f));
        flesh(back, f().box(Mat.MEAT, -3.7f, -11.8f, -0.5f, 7.4f, 11.0f, 0.6f).box(Mat.MEAT, -3.0f, -2.2f, -1.6f, 6.0f, 1.4f, 1.6f)
                .box(Mat.TAINT, -3.6f, -11.9f, -1.4f, 7.2f, 1.2f, 1.4f)
                .box(Mat.TAINT, 1.0f, -9.0f, 1.4f, 3.0f, 4.0f, 1.2f).box(Mat.VEINS, -4.0f, -12.0f, 0.0f, 8.0f, 12.0f, 2.0f, 0.12f));
        PartDefinition heart = bone(back, "heart", PartPose.offset(0.0f, -6.5f, -0.4f));
        flesh(heart, f().box(Mat.MEAT, -2.5f, -2.5f, -0.8f, 5.0f, 5.0f, 1.0f).box(Mat.BONE, -1.5f, -1.5f, -1.2f, 3.0f, 3.0f, 0.8f));
        glow(heart, f().box(Mat.GLOW, -0.5f, -0.5f, -1.5f, 1.0f, 1.0f, 0.6f));
        for (int s = -1; s <= 1; s += 2) {
            boolean right = s < 0;
            PartDefinition door = bone(back, right ? "right_door" : "left_door", PartPose.offset(4.0f * s, -12.0f, 0.0f));
            skin(door, CubeListBuilder.create().texOffs(right ? 18 : 22, 18).addBox(right ? 0.0f : -4.0f, 0.0f, -2.0f, 4.0f, 11.0f, 2.0f));
            Flesh f = f().box(Mat.MEAT, right ? 0.3f : -3.9f, 0.3f, -0.4f, 3.6f, 10.4f, 0.6f).box(Mat.MEAT, right ? 3.4f : -4.1f, 0.2f, -1.8f, 0.7f, 10.6f, 1.8f);
            // The ribs of one side fit between those of the other.
            for (int i = 0; i < 5; i++) {
                float y = 1.0f + i * 2.0f + (right ? 0.0f : 1.0f);
                f.box(Mat.BONE, right ? 3.0f : -6.0f, y, -2.6f, 3.0f, 0.8f, 1.0f);
                f.box(Mat.BONE, right ? 5.6f : -6.4f, y + 0.1f, -2.2f, 0.8f, 0.6f, 1.2f);
            }
            if (right) {
                f.box(Mat.TAINT, 0.4f, 6.5f, -2.5f, 2.4f, 2.4f, 1.0f);
            } else {
                f.box(Mat.TAINT, -2.8f, 0.6f, -2.5f, 2.4f, 3.0f, 1.0f);
            }
            flesh(door, f);
        }

        PartDefinition head = bone(back, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f));
        flesh(head, f().box(Mat.VEINS, -4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, 0.12f).box(Mat.TAINT, 1.6f, -4.0f, -4.4f, 3.0f, 3.0f, 2.0f)
                .box(Mat.TAINT, -4.6f, -8.4f, 0.0f, 3.0f, 3.0f, 3.0f));
        glow(head, f().box(Mat.GLOW, 2.0f, -3.4f, -4.7f, 1.0f, 1.0f, 0.6f));

        PartDefinition arm = bone(back, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, -3.4f, 0.0f, -2.4f, 2.0f, 3.0f, 2.0f));
        arm = bone(back, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.VEINS, -1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f).box(Mat.TAINT, 1.4f, 4.0f, -0.4f, 2.0f, 3.0f, 2.8f));

        for (int i = 0; i < TENTACLES; i++) {
            float x = i % 2 == 0 ? -2.6f : 2.6f;
            float y = i < 2 ? -9.0f : -3.6f;
            chain(back, "tentacle" + i + "_", PartPose.offsetAndRotation(x, y, -0.6f, i < 2 ? 1.1f : 1.9f, 0.0f, x > 0.0f ? 0.5f : -0.5f),
                    i % 3 == 0 ? Mat.MEAT : Mat.TAINT, 5, 2.4f, 1.6f, 0.9f, 64, 64);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedHusk entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.1f);
        head.yRot = headYaw;
        head.xRot = headPitch + 0.08f;
        head.zRot = 0.05f * Mth.sin(age * 0.05f);
        back.xRot = -0.02f * breath;
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        rightArm.xRot = -1.3f + 0.06f * breath;
        leftArm.xRot = -1.3f - 0.06f * breath;
        rightArm.zRot = 0.05f;
        leftArm.zRot = -0.05f;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 0.8f * hit;
            leftArm.xRot -= 0.8f * hit;
        }

        float doors = 0.05f + 0.03f * breath + 1.8f * open;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // It fills with air: the head goes back, the chest swells and the ribs grind.
                float k = ramp(time, 0.0f, 20.0f);
                float shake = 0.03f * k * Mth.sin(age * 2.4f);
                back.xRot = -0.32f * k;
                back.xScale = 1.0f + 0.14f * k;
                back.zScale = 1.0f + 0.3f * k;
                head.xRot = -0.55f * k + shake;
                head.xScale = 1.0f / back.xScale;
                head.zScale = 1.0f / back.zScale;
                rightArm.xRot = Mth.lerp(k, rightArm.xRot, -0.5f);
                leftArm.xRot = Mth.lerp(k, leftArm.xRot, -0.5f);
                rightArm.zRot = 0.8f * k + shake;
                leftArm.zRot = -0.8f * k - shake;
                doors = 0.05f + 0.25f * k + shake * 2.0f;
            }
            case EntityTaintedHusk.BREATH -> {
                float shake = 0.03f * Mth.sin(age * 2.8f);
                back.xRot = 0.22f + shake;
                head.xRot = -0.35f + shake * 2.0f;
                rightArm.xRot = -0.3f;
                leftArm.xRot = -0.3f;
                rightArm.zRot = 0.9f + shake;
                leftArm.zRot = -0.9f + shake;
                rightLeg.xRot = -0.35f;
                leftLeg.xRot = 0.35f;
                doors += shake * 3.0f;
            }
            default -> {
            }
        }
        rightDoor.yRot = doors;
        leftDoor.yRot = -doors;
        float beat = 1.0f + 0.08f * Mth.sin(age * 0.5f) + 0.25f * open;
        heart.xScale = beat;
        heart.yScale = beat;
        for (int i = 0; i < TENTACLES; i++) {
            wave(tentacles[i], Mth.clamp(open * 1.2f - 0.2f, 0.0f, 1.0f), i % 2 == 0 ? -0.1f : 0.12f, 0.2f, age * 0.4f + i * 1.7f);
        }
    }
}
