package thaumcraft.client.renderers.models.entity;

import org.joml.Vector3f;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedInhabitedZombie;

/** The hatching husk: the chest is a pair of doors with teeth, and the eldritch crab looks out of it with its claws ready, tied by a cord. */
public class ModelTaintedInhabitedZombie extends ModelTaintedHost<EntityTaintedInhabitedZombie> {
    private static final int CORD = 12;
    private static final float CORD_PIECE = 2.0f;
    private static final int LEGS = 3;
    /** Where the crab sits, from the hip and from the front of the chest. */
    private static final float SEAT = -6.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightDoor;
    private final ModelPart leftDoor;
    private final ModelPart crab;
    private final ModelPart[] claws = new ModelPart[2];
    private final ModelPart[][] legs = new ModelPart[2 * LEGS][];
    private final ModelPart[][] ribs = new ModelPart[4][];
    private final ModelPart[] cord = new ModelPart[CORD];

    public ModelTaintedInhabitedZombie() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        rightDoor = body.getChild("right_door");
        leftDoor = body.getChild("left_door");
        crab = root.getChild("crab");
        for (int s = 0; s < 2; s++) {
            claws[s] = crab.getChild("claw" + s);
        }
        for (int i = 0; i < legs.length; i++) {
            legs[i] = chain(crab, "leg" + i + "_", 2);
        }
        for (int i = 0; i < ribs.length; i++) {
            ribs[i] = chain(body, "rib" + i + "_", 2);
        }
        for (int i = 0; i < CORD; i++) {
            cord[i] = root.getChild("cord" + i);
        }
    }

    /** Cubes of the crab, whose texture is as tall as this one and twice as wide. */
    private static CubeListBuilder crab(CubeListBuilder cubes, int u, int v, boolean mirror, float x, float y, float z, float w, float h, float d) {
        return cubes.texOffs(u, v).mirror(mirror).addBox(x, y, z, w, h, d, CubeDeformation.NONE, 2.0f, 1.0f);
    }

    private static Flesh f() {
        return new Flesh(64, 64);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.TAINT, -2.5f, 6.0f, -2.5f, 2.2f, 3.0f, 2.0f));
        leg = bone(root, "left_leg", PartPose.offset(1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.VEINS, -2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        Flesh chest = f().box(Mat.VEINS, -4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f, 0.12f).box(Mat.MEAT, -3.2f, -10.4f, -2.3f, 6.4f, 7.8f, 1.0f)
                .box(Mat.TAINT, 1.6f, -2.8f, -2.7f, 2.4f, 2.4f, 1.2f).box(Mat.TAINT, -3.4f, -8.0f, 1.4f, 3.4f, 4.0f, 1.4f);
        flesh(body, chest);
        for (int s = 0; s < 2; s++) {
            boolean right = s == 0;
            PartDefinition door = bone(body, right ? "right_door" : "left_door", PartPose.offset(right ? -3.6f : 3.6f, SEAT, -2.2f));
            float x = right ? 0.0f : -3.2f;
            skin(door, CubeListBuilder.create().texOffs(right ? 20 : 24, 21).addBox(x, -4.0f, -0.9f, 3.2f, 8.0f, 0.8f));
            Flesh teeth = f().box(Mat.MEAT, x + 0.2f, -3.8f, -0.2f, 2.8f, 7.6f, 0.5f);
            for (int i = 0; i < 4; i++) {
                teeth.box(Mat.BONE, right ? 2.8f : -4.2f, -3.6f + i * 2.0f, -0.9f, 1.4f, 0.8f, 0.8f);
            }
            flesh(door, teeth);
        }

        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f).texOffs(32, 0)
                .addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, new CubeDeformation(0.5f)));
        flesh(head, f().box(Mat.TAINT, 1.8f, -8.9f, -1.0f, 3.0f, 3.0f, 4.0f).box(Mat.TAINT, -4.9f, -3.4f, -3.0f, 1.6f, 2.6f, 3.0f)
                .box(Mat.MEAT, -1.6f, -0.6f, -1.6f, 3.2f, 1.2f, 3.2f));
        PartDefinition arm = bone(body, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, -3.4f, -2.4f, -1.0f, 3.0f, 3.0f, 3.0f));
        arm = bone(body, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.VEINS, -1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));
        for (int i = 0; i < 4; i++) {
            boolean left = i % 2 == 0;
            float turn = 0.7f;
            limb(body, "rib" + i + "_", PartPose.offsetAndRotation(left ? 3.0f : -3.0f, i < 2 ? -10.0f : -3.4f, -2.0f, 0.0f, left ? turn : Mth.PI - turn, 0.0f),
                    new Mat[] { i < 2 ? Mat.BONE : Mat.MEAT, Mat.BONE }, new float[] { 5.0f, 6.0f }, 1.5f, 1.0f, 64, 64);
        }

        // The eldritch crab, around the middle of its shell.
        PartDefinition crab = bone(root, "crab", PartPose.ZERO);
        CubeListBuilder shell = CubeListBuilder.create();
        crab(shell, 64, 0, false, -4.0f, -4.0f, -0.4f, 8, 8, 8);
        crab(shell, 0, 18, false, -3.5f, -3.5f, -6.0f, 7, 7, 6);
        crab(shell, 0, 31, false, -2.5f, -2.0f, -8.0f, 5, 5, 2);
        crab(shell, 0, 38, false, -2.0f, -1.5f, -9.0f, 4, 4, 1);
        second(crab, shell);
        flesh(crab, f().box(Mat.VEINS, -4.0f, -4.0f, -0.4f, 8.0f, 8.0f, 8.0f, 0.12f).box(Mat.VEINS, -3.5f, -3.5f, -6.0f, 7.0f, 7.0f, 6.0f, 0.12f)
                .box(Mat.BONE, -0.6f, -4.8f, 0.6f, 1.2f, 1.2f, 6.0f).box(Mat.TAINT, 0.6f, -4.6f, -4.6f, 3.0f, 2.0f, 3.4f).box(Mat.BONE, -2.6f, -3.4f, -8.0f, 1.8f, 1.8f, 1.6f)
                .box(Mat.BONE, 0.8f, -3.4f, -8.0f, 1.8f, 1.8f, 1.6f).box(Mat.BONE, -1.8f, 2.2f, -9.4f, 0.9f, 1.8f, 0.9f).box(Mat.BONE, 0.9f, 2.2f, -9.4f, 0.9f, 1.8f, 0.9f)
                .box(Mat.BONE, -0.4f, 2.4f, -9.4f, 0.9f, 1.3f, 0.9f));
        glow(crab, f().box(Mat.GLOW, -2.2f, -3.0f, -8.4f, 1.0f, 1.0f, 0.6f).box(Mat.GLOW, 1.2f, -3.0f, -8.4f, 1.0f, 1.0f, 0.6f));
        for (int s = 0; s < 2; s++) {
            boolean left = s == 0;
            PartDefinition claw = bone(crab, "claw" + s, PartPose.offset(left ? 3.4f : -3.4f, -1.0f, -4.4f));
            float x = left ? 2.2f : -2.2f;
            CubeListBuilder wrist = CubeListBuilder.create();
            crab(wrist, 44, 4, false, -1.0f, -1.0f, -4.0f, 2, 2, 6);
            crab(wrist, 0, 55, left, x - 2.0f, -2.5f, -6.0f, 4, 5, 3);
            second(claw, wrist);
            PartDefinition upper = bone(claw, "upper", PartPose.offset(x, -1.5f, -5.8f));
            second(upper, crab(CubeListBuilder.create(), 0, 47, left, -2.0f, -1.0f, -5.0f, 4, 3, 5));
            PartDefinition lower = bone(claw, "lower", PartPose.offset(x, 1.5f, -5.8f));
            // Bone teeth along the pincers, and the taint creeping up the arm.
            flesh(upper, f().box(Mat.VEINS, -2.0f, -1.0f, -5.0f, 4.0f, 3.0f, 5.0f, 0.12f).box(Mat.BONE, -0.5f, 1.8f, -4.8f, 1.0f, 1.0f, 1.0f)
                    .box(Mat.BONE, -0.5f, 1.8f, -2.8f, 1.0f, 1.0f, 1.0f));
            flesh(claw, f().box(Mat.TAINT, x - 2.3f, -2.9f, -5.0f, 2.4f, 2.4f, 2.2f));
            second(lower, crab(CubeListBuilder.create(), 14, 54, false, -1.5f, -1.0f, -4.4f, 3, 2, 5));
        }
        for (int i = 0; i < 2 * LEGS; i++) {
            boolean left = i % 2 == 0;
            int row = i / 2;
            float turn = 0.6f - row * 0.5f;
            limb(crab, "leg" + i + "_", PartPose.offsetAndRotation(left ? 3.0f : -3.0f, 1.6f, -3.6f + row * 2.4f, 0.0f, left ? turn : Mth.PI - turn, 0.0f),
                    new Mat[] { row % 2 == 0 ? Mat.MEAT : Mat.TAINT, Mat.BONE }, new float[] { 5.0f, 6.0f }, 1.6f, 1.1f, 64, 64);
        }
        for (int i = 0; i < CORD; i++) {
            float r = i % 3 == 2 ? 3.0f : 2.4f;
            flesh(bone(root, "cord" + i, PartPose.ZERO), f().box(i % 3 == 2 ? Mat.TAINT : Mat.MEAT, -r / 2.0f, -r / 2.0f, 0.0f, r, r, CORD_PIECE));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedInhabitedZombie entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.11f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        // The body only carries the crab: the head lolls and the arms hang.
        head.zRot = 0.2f + 0.05f * Mth.sin(age * 0.06f);
        head.xRot = 0.15f + 0.04f * breath + headPitch * 0.3f;
        head.yRot = headYaw * 0.5f;
        rightArm.xRot = -0.1f + 0.05f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * 0.8f * swingAmount;
        leftArm.xRot = -0.1f - 0.05f * breath + Mth.cos(swing * 0.6662f) * 0.8f * swingAmount;
        rightArm.zRot = 0.1f;
        leftArm.zRot = -0.1f;

        float snap = 0.25f + 0.2f * Mth.sin(age * 0.23f);
        float spread = 0.0f;
        float doors = 1.1f + 0.05f * breath;
        float out = 0.0f;
        float strike = attackTime > 0.0f ? Mth.sin(attackTime * Mth.PI) : 0.0f;
        out += 4.0f * strike;
        snap += 0.5f * strike;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // The body arches back and the crab leans out with the claws open.
                float k = ramp(time, 0.0f, 12.0f);
                float shake = 0.03f * k * Mth.sin(age * 2.4f);
                body.xRot = -0.28f * k;
                head.xRot = -0.4f * k;
                rightArm.xRot = Mth.lerp(k, rightArm.xRot, 0.6f);
                leftArm.xRot = Mth.lerp(k, leftArm.xRot, 0.6f);
                rightArm.zRot = 0.1f + 0.6f * k + shake;
                leftArm.zRot = -0.1f - 0.6f * k + shake;
                out = 3.0f * k;
                snap = 0.25f + 0.65f * k + shake * 3.0f;
                spread = 0.45f * k;
                doors = 1.1f + 0.8f * k;
            }
            case EntityTaintedInhabitedZombie.THROW -> {
                body.xRot = 0.35f;
                head.xRot = 0.3f;
                snap = 0.95f;
                spread = 0.5f;
                doors = 1.9f;
            }
            case EntityTaintedInhabitedZombie.CLING -> {
                float bite = time % EntityTaintedInhabitedZombie.BITE_EVERY / EntityTaintedInhabitedZombie.BITE_EVERY;
                snap = 0.7f * Mth.sin(bite * Mth.PI);
                spread = -0.35f;
                doors = 1.9f;
                body.xRot = 0.05f * Mth.sin(age * 0.6f);
                rightArm.xRot = -0.7f + 0.3f * Mth.sin(age * 0.45f);
                leftArm.xRot = -0.7f - 0.3f * Mth.sin(age * 0.45f);
                rightLeg.xRot = -0.3f;
                leftLeg.xRot = 0.3f;
            }
            case EntityTaintedInhabitedZombie.RETURN -> {
                doors = 1.9f;
                snap = 0.4f;
                body.xRot = -0.15f;
            }
            case EntityTaintedInhabitedZombie.STAGGER -> {
                float sway = Mth.sin(age * 0.4f);
                body.xRot = 0.25f;
                body.zRot = 0.09f * sway;
                head.zRot = 0.2f + 0.25f * sway;
                snap = 0.1f;
            }
            default -> {
            }
        }
        rightDoor.yRot = doors;
        leftDoor.yRot = -doors;

        boolean off = entity.isPieceOff();
        if (off) {
            float partial = age - entity.tickCount;
            Vector3f at = toModel(entity, entity.getPieceOffset(partial), partial);
            crab.setPos(at.x, at.y - 5.0f, at.z + 5.0f);
            if (phase == EntityTaintedInhabitedZombie.CLING) {
                crab.zRot = 0.12f * Mth.sin(age * 1.1f);
            } else if (phase == EntityTaintedInhabitedZombie.RETURN) {
                crab.zRot = 0.5f * Mth.sin(time * 0.9f);
            }
        } else {
            // It leans with the body it lives in.
            float reach = -1.2f - out;
            crab.setPos(-SEAT * Mth.sin(body.zRot), body.y + SEAT * Mth.cos(body.xRot) - reach * Mth.sin(body.xRot),
                    SEAT * Mth.sin(body.xRot) + reach * Mth.cos(body.xRot));
            crab.xRot = body.xRot * 0.5f + 0.04f * breath;
            crab.yRot = headYaw * 0.35f + 0.08f * Mth.sin(age * 0.07f);
            crab.zRot = body.zRot;
        }
        crab.xScale = crab.yScale = crab.zScale = 0.8f;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1.0f : -1.0f;
            float own = snap + 0.08f * Mth.sin(age * 0.3f + s * 2.0f);
            claws[s].yRot = -side * spread;
            claws[s].getChild("upper").xRot = -0.45f * own;
            claws[s].getChild("lower").xRot = 0.65f * own;
        }
        for (int i = 0; i < legs.length; i++) {
            float size = off ? 1.0f : 0.0f;
            legs[i][0].visible = off;
            legs[i][0].xScale = legs[i][0].yScale = legs[i][0].zScale = Math.max(0.01f, size);
            float step = 0.2f * Mth.sin(age * 0.8f + i * 1.7f);
            legs[i][0].zRot = -0.5f + step;
            legs[i][1].zRot = 1.3f - step;
            if (phase == EntityTaintedInhabitedZombie.CLING) {
                legs[i][0].yRot += (i % 2 == 0 ? 1.0f : -1.0f) * 0.7f;
            }
        }
        for (int i = 0; i < ribs.length; i++) {
            float wave = 0.08f * Mth.sin(age * 0.2f + i * 1.5f);
            ribs[i][0].zRot = (i < 2 ? -0.25f : 0.35f) + wave;
            ribs[i][1].zRot = (i < 2 ? 1.5f : 0.8f) - wave;
            ribs[i][0].xScale = ribs[i][0].yScale = ribs[i][0].zScale = 0.75f + 0.25f * Mth.clamp(open, 0.0f, 1.0f);
        }
        stretch(cord, new Vector3f(0.0f, 12.0f + SEAT, -1.0f), new Vector3f(crab.x, crab.y, crab.z + 5.0f), CORD_PIECE, age);
        if (!off) {
            for (ModelPart c : cord) {
                c.visible = false;
            }
        }
    }
}
