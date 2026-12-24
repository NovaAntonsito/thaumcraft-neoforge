package thaumcraft.client.renderers.models.entity;

import org.joml.Vector3f;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedBrainyZombie;

/** The free brain: it stands on eight legs over the open skull, tied to it by a stalk, and moves the arms with strings. */
public class ModelTaintedBrainyZombie extends ModelTaintedHost<EntityTaintedBrainyZombie> {
    private static final int LEGS = 4;
    /** Head, both hands and chest of the victim. */
    private static final int NERVES = 4;
    private static final int NERVE = 9;
    private static final float PIECE = 2.0f;
    /** Where the brain rests, from the hip. */
    private static final float SKULL = -17.4f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart brain;
    private final ModelPart stalk;
    private final ModelPart rightString;
    private final ModelPart leftString;
    private final ModelPart[][][] legs = new ModelPart[2][LEGS][];
    private final ModelPart[][] nerves = new ModelPart[NERVES][NERVE];

    public ModelTaintedBrainyZombie() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        brain = body.getChild("brain");
        stalk = body.getChild("stalk");
        rightString = body.getChild("right_string");
        leftString = body.getChild("left_string");
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LEGS; i++) {
                legs[s][i] = chain(brain, "leg" + s + i + "_", 3);
            }
        }
        for (int i = 0; i < NERVES; i++) {
            for (int j = 0; j < NERVE; j++) {
                nerves[i][j] = root.getChild("nerve" + i + "_" + j);
            }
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
        flesh(leg, f().box(Mat.TAINT, -2.5f, 6.0f, -2.5f, 2.2f, 3.0f, 2.0f));
        leg = bone(root, "left_leg", PartPose.offset(1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.VEINS, -2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        Flesh chest = f().box(Mat.VEINS, -4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f, 0.12f).box(Mat.MEAT, -1.4f, -11.6f, -2.2f, 2.8f, 7.0f, 1.0f);
        for (int i = 0; i < 4; i++) {
            chest.box(Mat.BONE, -2.2f, -11.0f + i * 1.7f, -2.8f, 1.9f, 0.8f, 0.9f).box(Mat.BONE, 0.3f, -10.4f + i * 1.7f, -2.8f, 1.9f, 0.8f, 0.9f);
        }
        flesh(body, chest);

        // The skull is open over the eyes, with teeth around the edge.
        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 3).addBox(-4.0f, -5.0f, -4.0f, 8.0f, 5.0f, 8.0f));
        Flesh skull = f().box(Mat.MEAT, -3.7f, -5.4f, -3.7f, 7.4f, 0.8f, 7.4f).box(Mat.TAINT, -4.4f, -5.2f, 0.6f, 2.0f, 2.8f, 3.6f)
                .box(Mat.TAINT, 2.0f, -4.6f, -4.4f, 2.4f, 2.0f, 2.4f);
        for (int i = 0; i < 4; i++) {
            float at = -3.8f + i * 2.2f;
            float tall = i % 2 == 0 ? 2.0f : 1.4f;
            skull.box(Mat.BONE, at, -5.0f - tall, -4.1f, 1.0f, tall + 0.4f, 1.0f).box(Mat.BONE, at, -5.0f - tall, 3.1f, 1.0f, tall + 0.4f, 1.0f)
                    .box(Mat.BONE, -4.1f, -5.0f - tall, at, 1.0f, tall + 0.4f, 1.0f).box(Mat.BONE, 3.1f, -5.0f - tall, at, 1.0f, tall + 0.4f, 1.0f);
        }
        flesh(head, skull);
        PartDefinition arm = bone(body, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, -3.4f, -2.4f, -1.0f, 3.0f, 3.0f, 3.0f));
        arm = bone(body, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(arm, f().box(Mat.VEINS, -1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, 0.12f));

        PartDefinition brain = bone(body, "brain", PartPose.offset(0.0f, SKULL, 0.0f));
        Flesh lobes = f().box(Mat.PINK, -3.8f, -4.4f, -3.6f, 3.6f, 4.4f, 7.2f).box(Mat.PINK, 0.2f, -4.4f, -3.6f, 3.6f, 4.4f, 7.2f)
                .box(Mat.PINK, -3.0f, -5.2f, -2.4f, 2.4f, 1.2f, 4.8f).box(Mat.PINK, 0.8f, -5.0f, -2.8f, 2.4f, 1.2f, 5.0f)
                .box(Mat.MEAT, -0.6f, -4.0f, -3.4f, 1.2f, 4.0f, 6.8f).box(Mat.BONE, -3.4f, -3.4f, -5.2f, 2.8f, 2.8f, 2.4f).box(Mat.BONE, 0.8f, -3.6f, -4.9f, 2.2f, 2.2f, 2.0f);
        for (int i = 0; i < 4; i++) {
            lobes.box(Mat.BONE, -2.8f + i * 1.6f, -0.4f, -3.8f, 0.8f, i % 2 == 0 ? 1.8f : 1.3f, 0.8f);
        }
        flesh(brain, lobes);
        glow(brain, f().box(Mat.GLOW, -2.7f, -2.7f, -5.5f, 1.4f, 1.4f, 0.6f).box(Mat.GLOW, 1.4f, -3.0f, -5.2f, 1.1f, 1.1f, 0.6f));
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LEGS; i++) {
                float turn = 0.9f - i * 0.6f;
                limb(brain, "leg" + s + i + "_", PartPose.offsetAndRotation(s == 0 ? 3.2f : -3.2f, -2.6f, -2.4f + i * 1.6f, 0.0f, s == 0 ? turn : Mth.PI - turn, 0.0f),
                        new Mat[] { i % 2 == 0 ? Mat.MEAT : Mat.TAINT, i % 2 == 0 ? Mat.PINK : Mat.MEAT, Mat.BONE }, new float[] { 6.0f, 7.0f, 5.0f }, 1.7f, 1.0f, 64, 64);
            }
        }
        flesh(bone(body, "stalk", PartPose.ZERO), f().box(Mat.MEAT, -1.3f, -1.3f, 0.0f, 2.6f, 2.6f, PIECE));
        flesh(bone(body, "right_string", PartPose.ZERO), f().box(Mat.PINK, -0.4f, -0.4f, 0.0f, 0.8f, 0.8f, PIECE));
        flesh(bone(body, "left_string", PartPose.ZERO), f().box(Mat.PINK, -0.4f, -0.4f, 0.0f, 0.8f, 0.8f, PIECE));
        for (int i = 0; i < NERVES; i++) {
            for (int j = 0; j < NERVE; j++) {
                PartDefinition piece = bone(root, "nerve" + i + "_" + j, PartPose.ZERO);
                // Every third piece glows: the orders going down.
                Flesh cube = f().box(j % 3 == 1 ? Mat.GLOW : Mat.PINK, -0.5f, -0.5f, 0.0f, 1.0f, 1.0f, PIECE);
                if (j % 3 == 1) {
                    glow(piece, cube);
                } else {
                    flesh(piece, cube);
                }
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedBrainyZombie entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.11f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        body.zRot = 0.04f * Mth.sin(age * 0.06f);
        head.zRot = 0.1f + 0.05f * Mth.sin(age * 0.06f);
        head.xRot = 0.12f + headPitch * 0.4f;
        head.yRot = headYaw * 0.4f;
        rightArm.xRot = -1.0f + 0.12f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * 0.4f * swingAmount;
        leftArm.xRot = -1.0f - 0.12f * breath + Mth.cos(swing * 0.6662f) * 0.4f * swingAmount;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 0.9f * hit;
            leftArm.xRot -= 0.9f * hit;
        }
        // It is the brain that looks about.
        brain.yRot = headYaw;
        brain.xRot = headPitch * 0.6f;
        brain.y += 0.3f * breath - 6.5f * open;
        float pulse = 0.03f * Mth.sin(age * 0.35f);
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // It beats faster and faster.
                float k = ramp(time, 0.0f, 12.0f);
                pulse = 0.16f * k * Math.max(0.0f, Mth.sin(time * time * 0.055f));
                brain.xRot = -0.2f * k;
                body.zRot = 0.0f;
                rightArm.xRot -= 0.4f * k;
                leftArm.xRot -= 0.4f * k;
                rightArm.zRot = 0.35f * k;
                leftArm.zRot = -0.35f * k;
            }
            case EntityTaintedBrainyZombie.LASH -> brain.xRot = 0.35f;
            case EntityTaintedBrainyZombie.PUPPET -> {
                // The body copies the swing it gives to the victim.
                float sway = Mth.sin(time * 0.42f);
                brain.zRot = 0.3f * sway;
                body.zRot = 0.08f * sway;
                rightArm.xRot = -1.5f + 0.6f * sway;
                leftArm.xRot = -1.5f - 0.6f * sway;
                rightArm.zRot = 0.3f;
                leftArm.zRot = -0.3f;
            }
            case EntityTaintedBrainyZombie.SLAM -> {
                float k = ramp(time, 0.0f, 4.0f);
                brain.xRot = 0.5f * k;
                body.xRot = 0.3f * k * (1.0f - ramp(time, 9.0f, 16.0f));
                rightArm.xRot = -2.2f + 1.7f * k;
                leftArm.xRot = -2.2f + 1.7f * k;
            }
            case EntityTaintedBrainyZombie.STAGGER -> {
                float sway = Mth.sin(age * 0.45f);
                body.xRot = 0.15f;
                body.zRot = 0.1f * sway;
                brain.zRot = 0.4f * sway;
                rightArm.xRot = -0.2f;
                leftArm.xRot = -0.1f;
            }
            default -> {
            }
        }
        brain.xScale = brain.yScale = brain.zScale = 1.0f + pulse;

        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LEGS; i++) {
                ModelPart[] leg = legs[s][i];
                leg[0].xScale = leg[0].yScale = leg[0].zScale = 0.55f + 0.45f * Mth.clamp(open, 0.0f, 1.0f);
                float step = 0.1f * Mth.sin(age * (0.2f + 0.3f * open) + i * 1.6f + s * 2.0f);
                leg[0].zRot = -0.75f + step;
                leg[1].zRot = 1.45f - step;
                leg[2].zRot = 0.4f;
            }
        }
        // The stalk and the strings follow the brain.
        Vector3f base = new Vector3f(brain.x, brain.y - 1.0f, brain.z);
        stalk.visible = open > 0.08f;
        span(stalk, base, new Vector3f(0.0f, -16.6f, 0.0f), PIECE);
        tie(rightString, rightArm, -1.0f, base);
        tie(leftString, leftArm, 1.0f, base);
        lash(entity, phase, time, age);
    }

    private static void tie(ModelPart string, ModelPart arm, float side, Vector3f brain) {
        Vector3f hand = new Vector3f(side, 7.0f, -1.9f).rotateX(arm.xRot).rotateZ(arm.zRot).add(arm.x, arm.y, arm.z);
        span(string, new Vector3f(brain).add(side * 2.6f, 0.0f, -2.0f), hand, PIECE);
    }

    /** The nerves go out to the mark, and then to the head, the hands and the chest of the victim. */
    private void lash(EntityTaintedBrainyZombie entity, int phase, float time, float age) {
        LivingEntity victim = entity.getCaught();
        boolean held = victim != null && (phase == EntityTaintedBrainyZombie.PUPPET || phase == EntityTaintedBrainyZombie.SLAM);
        boolean out = held || phase == EntityTaintedBrainyZombie.LASH;
        float partial = age - entity.tickCount;
        for (int i = 0; i < NERVES; i++) {
            if (!out) {
                for (ModelPart p : nerves[i]) {
                    p.visible = false;
                }
                continue;
            }
            Vec3 to = entity.getAim();
            float reach = 1.0f;
            if (held) {
                float yaw = victim.getPreciseBodyRotation(partial) * Mth.DEG_TO_RAD;
                double hand = i == 1 ? 0.45 : i == 2 ? -0.45 : 0.0;
                double height = i == 0 ? 0.95 : i == 3 ? 0.6 : 0.5;
                to = victim.getPosition(partial).subtract(entity.getPosition(partial)).add(Mth.cos(yaw) * hand, victim.getBbHeight() * height, Mth.sin(yaw) * hand);
            } else {
                reach = ramp(time, 0.0f, EntityTaintedBrainyZombie.LASH_TICKS);
                to = to.add(0.5 * Mth.sin(i * 1.6f + age * 0.8f), 0.3 * Mth.cos(i * 1.6f), 0.5 * Mth.cos(i * 1.6f + age * 0.8f));
            }
            Vector3f from = new Vector3f((i - 1.5f) * 1.6f, body.y + brain.y - 0.6f, -3.4f);
            Vector3f end = new Vector3f(from).lerp(toModel(entity, to, partial), reach);
            stretch(nerves[i], from, end, PIECE, age * 1.6f + i * 2.0f);
        }
    }
}
