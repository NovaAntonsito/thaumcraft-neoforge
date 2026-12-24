package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSkeleton;

/** The spider-headed skeleton: the skull has a jaw, eight legs and two eyes on stalks, and a tendon ties it to the neck wherever it goes. */
public class ModelTaintedSkeleton extends ModelTaintedHost<EntityTaintedSkeleton> {
    private static final int LEGS = 4;
    private static final int TENDON = 12;
    private static final float TENDON_PIECE = 2.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[][] stalks = new ModelPart[2][];
    private final ModelPart[] tendon = new ModelPart[TENDON];

    public ModelTaintedSkeleton() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            stalks[i] = chain(head, "stalk" + i + "_", 3);
        }
        for (int i = 0; i < TENDON; i++) {
            tendon[i] = root.getChild("tendon" + i);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-2.0f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 12.0f, 2.0f));
        flesh(leg, f().box(Mat.TAINT, -1.4f, 5.0f, -1.4f, 1.6f, 3.0f, 1.6f));
        leg = bone(root, "left_leg", PartPose.offset(2.0f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0f, 0.0f, -1.0f, 2.0f, 12.0f, 2.0f));
        flesh(leg, f().box(Mat.MEAT, -0.2f, 1.0f, -1.4f, 1.6f, 2.0f, 1.6f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        flesh(body, f().box(Mat.MEAT, -3.6f, -7.8f, -1.6f, 3.0f, 3.6f, 3.0f).box(Mat.MEAT, 1.0f, -5.4f, -1.4f, 2.6f, 3.0f, 2.8f)
                .box(Mat.TAINT, -2.8f, -12.4f, -1.7f, 5.6f, 2.4f, 3.4f).box(Mat.MEAT, -1.4f, -13.0f, -1.2f, 2.8f, 1.2f, 2.4f)
                .box(Mat.TAINT, 1.0f, -10.4f, -2.4f, 2.4f, 2.4f, 1.0f));
        glow(body, f().box(Mat.GLOW, -2.6f, -6.6f, -1.9f, 1.0f, 1.0f, 0.6f));

        PartDefinition arm = bone(body, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-1.0f, -2.0f, -1.0f, 2.0f, 12.0f, 2.0f));
        flesh(arm, f().box(Mat.TAINT, -1.4f, -2.3f, -1.4f, 2.0f, 3.0f, 2.8f));
        arm = bone(body, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -1.0f, 2.0f, 12.0f, 2.0f));
        flesh(arm, f().box(Mat.TAINT, -0.6f, -2.3f, -1.4f, 2.0f, 4.0f, 2.8f));

        // The skull is cut at the teeth: the jaw is the last two rows of the vanilla head.
        PartDefinition head = bone(root, "head", PartPose.ZERO);
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 6.0f, 8.0f));
        Flesh skull = f().box(Mat.MEAT, -3.6f, -2.3f, -3.4f, 7.2f, 0.6f, 7.0f).box(Mat.MEAT, -1.4f, -1.4f, 0.8f, 2.8f, 1.8f, 2.8f)
                .box(Mat.TAINT, 1.2f, -8.4f, 0.4f, 3.2f, 3.0f, 3.2f).box(Mat.TAINT, -4.4f, -4.4f, 0.6f, 1.4f, 2.6f, 3.0f);
        PartDefinition jaw = bone(head, "jaw", PartPose.offset(0.0f, -2.0f, 3.0f));
        skin(jaw, CubeListBuilder.create().texOffs(0, 6).addBox(-4.0f, 0.0f, -7.0f, 8.0f, 2.0f, 8.0f));
        Flesh lower = f().box(Mat.MEAT, -3.7f, -0.15f, -6.7f, 7.4f, 0.5f, 7.4f);
        for (int i = 0; i < 4; i++) {
            skull.box(Mat.BONE, -3.6f + i * 2.0f, -2.2f, -4.3f, 1.0f, i % 3 == 0 ? 2.0f : 1.4f, 1.0f);
            lower.box(Mat.BONE, -2.6f + i * 1.8f, -1.3f, -7.3f, 0.9f, 1.4f, 1.0f);
        }
        flesh(head, skull);
        flesh(jaw, lower);
        glow(head, f().box(Mat.GLOW, -3.0f, -4.0f, -4.2f, 2.0f, 1.0f, 0.6f).box(Mat.GLOW, 1.0f, -4.0f, -4.2f, 2.0f, 1.0f, 0.6f));
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LEGS; i++) {
                float turn = 0.85f - i * 0.55f;
                Mat mat = i % 2 == 0 ? Mat.BONE : Mat.MEAT;
                PartDefinition l = bone(head, "leg" + s + i, PartPose.offsetAndRotation(s == 0 ? 3.4f : -3.4f, -3.0f, -2.0f + i * 1.6f, 0.0f,
                        s == 0 ? turn : Mth.PI - turn, 0.0f));
                PartDefinition up = bone(l, "up", PartPose.ZERO);
                flesh(up, f().box(mat, 0.0f, -0.8f, -0.8f, 5.0f, 1.6f, 1.6f));
                PartDefinition mid = bone(up, "mid", PartPose.offset(4.6f, 0.0f, 0.0f));
                flesh(mid, f().box(i % 2 == 0 ? Mat.BONE : Mat.TAINT, 0.0f, -0.6f, -0.6f, 6.0f, 1.2f, 1.2f));
                PartDefinition low = bone(mid, "low", PartPose.offset(5.6f, 0.0f, 0.0f));
                flesh(low, f().box(Mat.BONE, 0.0f, -0.5f, -0.5f, 5.0f, 1.0f, 1.0f));
            }
            float x = s == 0 ? -2.0f : 2.0f;
            chain(head, "stalk" + s + "_", PartPose.offsetAndRotation(x, -7.6f, 0.0f, 0.2f, 0.0f, x * 0.15f), Mat.MEAT, 3, 1.8f, 1.2f, 0.9f, 64, 32);
            PartDefinition tip = head.getChild("stalk" + s + "_0").getChild("stalk" + s + "_1").getChild("stalk" + s + "_2");
            flesh(tip, f().box(Mat.MEAT, -0.5f, -2.0f, -0.5f, 1.0f, 2.2f, 1.0f).box(Mat.BONE, -1.25f, -4.2f, -1.25f, 2.5f, 2.5f, 2.5f));
            glow(tip, f().box(Mat.GLOW, -0.6f, -3.6f, -1.6f, 1.2f, 1.2f, 0.6f));
        }
        for (int i = 0; i < TENDON; i++) {
            float r = 1.6f - 0.05f * i;
            flesh(bone(root, "tendon" + i, PartPose.ZERO), f().box(i % 4 == 3 ? Mat.TAINT : Mat.MEAT, -r / 2.0f, -r / 2.0f, 0.0f, r, r, TENDON_PIECE));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedSkeleton entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.12f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.2f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.2f * swingAmount;
        rightArm.xRot = -0.25f + 0.06f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * swingAmount * 0.8f;
        leftArm.xRot = -0.15f - 0.06f * breath + Mth.cos(swing * 0.6662f) * swingAmount * 0.8f;
        rightArm.zRot = 0.08f;
        leftArm.zRot = -0.08f;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 1.6f * hit;
            leftArm.xRot -= 1.2f * hit;
        }

        head.yRot = headYaw;
        head.xRot = headPitch;
        jaw.xRot = 0.05f + 0.04f * breath;
        float wild = 0.25f;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // The skull stands up on its legs, draws back and chatters faster and faster.
                float k = ramp(time, 2.0f, 14.0f);
                head.y = -5.0f * k;
                head.z = 2.5f * k;
                head.xRot = -0.2f * k;
                head.yRot *= 1.0f - k;
                jaw.xRot = 0.1f + 0.45f * k * Mth.abs(Mth.sin(time * time * 0.045f));
                rightArm.xRot -= 0.3f * k;
                rightArm.zRot += 0.5f * k;
                leftArm.xRot -= 0.3f * k;
                leftArm.zRot -= 0.5f * k;
                body.xRot = -0.08f * k;
            }
            case EntityTaintedSkeleton.LEAP, EntityTaintedSkeleton.BITE, EntityTaintedSkeleton.RETURN -> {
                placeHead(entity, age - entity.tickCount);
                head.yRot = 0.0f;
                head.xRot = phase == EntityTaintedSkeleton.LEAP ? -0.25f : 0.0f;
                jaw.xRot = 0.85f;
                wild = 0.6f;
                if (phase == EntityTaintedSkeleton.BITE) {
                    float bite = time % EntityTaintedSkeleton.BITE_EVERY / EntityTaintedSkeleton.BITE_EVERY;
                    jaw.xRot = 0.8f * Mth.sin(bite * Mth.PI);
                    head.zRot = 0.12f * Mth.sin(age * 1.4f);
                } else if (phase == EntityTaintedSkeleton.RETURN) {
                    head.zRot = 0.6f * Mth.sin(time * 0.9f);
                    jaw.xRot = 0.4f;
                }
                // The body feels about in the dark.
                rightArm.xRot = -1.2f + 0.35f * Mth.sin(age * 0.5f);
                rightArm.zRot = 0.3f;
                leftArm.xRot = -1.0f + 0.35f * Mth.sin(age * 0.43f + 2.0f);
                leftArm.zRot = -0.3f;
                body.xRot = 0.1f;
            }
            case EntityTaintedSkeleton.STAGGER -> {
                float sway = Mth.sin(age * 0.4f);
                body.xRot = 0.15f;
                body.zRot = 0.1f * sway;
                head.zRot = 0.35f * sway;
                head.xRot = 0.35f;
                jaw.xRot = 0.5f;
                rightArm.xRot = -0.1f;
                leftArm.xRot = 0.1f;
                wild = 0.5f;
            }
            default -> {
            }
        }

        boolean clinging = phase == EntityTaintedSkeleton.BITE;
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < LEGS; i++) {
                ModelPart leg = head.getChild("leg" + s + i);
                float size = Mth.clamp(open * 1.1f, 0.0f, 1.0f);
                leg.visible = size > 0.05f;
                leg.xScale = leg.yScale = leg.zScale = Math.max(0.01f, size);
                float step = Mth.sin(age * (0.3f + wild) + i * 1.7f + s * 2.0f) * (clinging ? 0.06f : 0.16f);
                ModelPart up = leg.getChild("up");
                ModelPart mid = up.getChild("mid");
                up.zRot = -0.85f + step;
                mid.zRot = 1.3f - step;
                mid.getChild("low").zRot = 0.45f;
                if (clinging) {
                    // They close around the face it bites.
                    leg.yRot += (s == 0 ? 1.0f : -1.0f) * 0.55f;
                    mid.zRot = 1.0f;
                }
            }
            wave(stalks[s], Mth.clamp(open * 1.2f - 0.2f, 0.0f, 1.0f), 0.05f, 0.16f, age * 0.3f + s * 2.0f);
        }
        stretchTendon(age);
    }

    /** From where the entity says the skull is to the space of the model, which hangs upside down from 1.501 blocks up. */
    private void placeHead(EntityTaintedSkeleton entity, float partial) {
        Vec3 at = entity.getHeadOffset(partial);
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        double side = at.x * Mth.cos(yaw) + at.z * Mth.sin(yaw);
        double front = -at.x * Mth.sin(yaw) + at.z * Mth.cos(yaw);
        head.setPos((float) side * 16.0f, (1.501f - (float) at.y) * 16.0f, (float) -front * 16.0f);
    }

    private void stretchTendon(float age) {
        // From the stump of the neck to the base of the skull.
        float x = head.x;
        float y = head.y - 1.0f;
        float z = head.z + 2.0f;
        float length = Mth.sqrt(x * x + y * y + z * z);
        boolean shown = length > 3.0f;
        float px = 0.0f;
        float py = 0.0f;
        float pz = 0.0f;
        for (int i = 0; i < TENDON; i++) {
            ModelPart t = tendon[i];
            t.visible = shown;
            if (!shown) {
                continue;
            }
            float k = (i + 1.0f) / TENDON;
            float bend = Mth.sin(k * Mth.PI);
            float nx = x * k + bend * 1.2f * Mth.sin(age * 0.6f + i);
            float ny = y * k + bend * Math.min(length * 0.07f, 4.0f);
            float nz = z * k;
            float dx = nx - px;
            float dy = ny - py;
            float dz = nz - pz;
            float d = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            t.setPos(px, py, pz);
            t.yRot = (float) Mth.atan2(dx, dz);
            t.xRot = (float) -Math.asin(dy / d);
            t.zScale = (d + 0.5f) / TENDON_PIECE;
            px = nx;
            py = ny;
            pz = nz;
        }
    }
}
