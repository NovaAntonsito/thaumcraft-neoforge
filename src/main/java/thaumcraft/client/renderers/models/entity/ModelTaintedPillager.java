package thaumcraft.client.renderers.models.entity;

import org.joml.Vector3f;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPillager;

/** The living crossbow: six ribs stand out of the chest like the arms of a bow, strung with sinew, and a barbed bone lies on it. */
public class ModelTaintedPillager extends ModelTaintedHost<EntityTaintedPillager> {
    private static final int RIBS = 3;
    private static final float[] RIB = { 5.0f, 4.6f, 3.6f };
    private static final int TENDON = 14;
    private static final float TENDON_PIECE = 2.0f;
    private static final float STRING_PIECE = 4.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart harpoon;
    private final ModelPart[][][] ribs = new ModelPart[2][RIBS][];
    private final ModelPart[][] strings = new ModelPart[2][RIBS];
    private final ModelPart[] tendon = new ModelPart[TENDON];

    public ModelTaintedPillager() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        harpoon = root.getChild("harpoon");
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < RIBS; i++) {
                ribs[s][i] = chain(body, "rib" + s + i + "_", 3);
                strings[s][i] = body.getChild("string" + s + i);
            }
        }
        for (int i = 0; i < TENDON; i++) {
            tendon[i] = root.getChild("tendon" + i);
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
        leg = bone(root, "left_leg", PartPose.offset(2.0f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.TAINT, 0.4f, 7.0f, -2.5f, 2.0f, 3.0f, 2.0f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 20).addBox(-4.0f, -12.0f, -3.0f, 8.0f, 12.0f, 6.0f).texOffs(0, 38)
                .addBox(-4.0f, -12.0f, -3.0f, 8.0f, 18.0f, 6.0f, new net.minecraft.client.model.geom.builders.CubeDeformation(0.5f)));
        Flesh chest = f().box(Mat.VEINS, -4.0f, -12.0f, -3.0f, 8.0f, 12.0f, 6.0f, 0.6f).box(Mat.MEAT, -3.0f, -10.4f, -3.8f, 6.0f, 7.4f, 1.0f)
                .box(Mat.TAINT, 2.0f, -4.4f, -4.1f, 2.2f, 2.4f, 1.0f).box(Mat.TAINT, -3.0f, -9.0f, 2.8f, 4.0f, 4.0f, 1.4f);
        for (int i = 0; i < 4; i++) {
            chest.box(Mat.BONE, -2.8f + i * 1.6f, -10.9f, -4.4f, 0.9f, 1.6f, 0.9f).box(Mat.BONE, -2.8f + i * 1.6f, -3.8f, -4.4f, 0.9f, 1.6f, 0.9f);
        }
        flesh(body, chest);
        glow(body, f().box(Mat.GLOW, 2.6f, -4.0f, -4.5f, 1.0f, 1.0f, 0.6f));

        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -10.0f, -4.0f, 8.0f, 10.0f, 8.0f).texOffs(24, 0).addBox(-1.0f, -3.0f, -6.0f, 2.0f, 4.0f, 2.0f));
        flesh(head, f().box(Mat.MEAT, -4.3f, -10.4f, -4.3f, 4.0f, 4.4f, 4.4f).box(Mat.TAINT, -3.4f, -10.9f, -2.0f, 3.6f, 1.6f, 4.0f)
                .box(Mat.BONE, -3.4f, -9.2f, -5.2f, 2.4f, 2.4f, 1.6f));
        glow(head, f().box(Mat.GLOW, -2.8f, -8.6f, -5.5f, 1.2f, 1.2f, 0.6f));

        for (int s = -1; s <= 1; s += 2) {
            boolean right = s < 0;
            PartDefinition arm = bone(body, right ? "right_arm" : "left_arm", PartPose.offset(s * 5.0f, -10.0f, 0.0f));
            CubeListBuilder cubes = CubeListBuilder.create().texOffs(40, 46);
            skin(arm, (right ? cubes : cubes.mirror()).addBox(right ? -3.0f : -1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
            // The hands have grown into claws.
            flesh(arm, f().box(right ? Mat.TAINT : Mat.MEAT, right ? -2.2f : -0.8f, 9.6f, -1.5f, 3.0f, 3.0f, 3.0f)
                    .box(Mat.BONE, right ? -2.2f : -0.8f, 12.4f, -1.4f, 0.9f, 2.4f, 0.9f).box(Mat.BONE, right ? -0.2f : 1.2f, 12.4f, -1.4f, 0.9f, 2.4f, 0.9f)
                    .box(Mat.BONE, right ? -1.2f : 0.2f, 12.4f, 0.6f, 0.9f, 2.0f, 0.9f));
        }

        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < RIBS; i++) {
                limb(body, "rib" + s + i + "_", PartPose.offset(s == 0 ? 2.2f : -2.2f, ribHeight(i), -3.6f), new Mat[] { Mat.BONE, Mat.BONE, Mat.BONE }, RIB,
                        1.7f, 1.0f, 64, 64);
                flesh(bone(body, "string" + s + i, PartPose.ZERO), f().box(Mat.PINK, -0.3f, -0.3f, 0.0f, 0.6f, 0.6f, STRING_PIECE));
            }
        }

        PartDefinition harpoon = bone(root, "harpoon", PartPose.ZERO);
        flesh(harpoon, f().box(Mat.BONE, -0.9f, -0.9f, -5.0f, 1.8f, 1.8f, 9.0f).box(Mat.BONE, -0.5f, -0.5f, -7.6f, 1.0f, 1.0f, 2.8f)
                .box(Mat.BONE, -2.4f, -0.5f, -4.4f, 4.8f, 1.0f, 1.2f).box(Mat.BONE, -0.5f, -2.4f, -3.0f, 1.0f, 4.8f, 1.2f).box(Mat.MEAT, -1.2f, -1.2f, 1.6f, 2.4f, 2.4f, 2.6f));
        for (int i = 0; i < TENDON; i++) {
            flesh(bone(root, "tendon" + i, PartPose.ZERO), f().box(i % 4 == 3 ? Mat.TAINT : Mat.MEAT, -0.6f, -0.6f, 0.0f, 1.2f, 1.2f, TENDON_PIECE));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static float ribHeight(int i) {
        return -8.8f + i * 2.0f;
    }

    @Override
    protected void animate(EntityTaintedPillager entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.11f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        rightArm.xRot = -0.2f + 0.05f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * 0.7f * swingAmount;
        leftArm.xRot = -0.2f - 0.05f * breath + Mth.cos(swing * 0.6662f) * 0.7f * swingAmount;
        rightArm.zRot = 0.14f;
        leftArm.zRot = -0.14f;
        if (attackTime > 0.0f) {
            float hit = Mth.sin(attackTime * Mth.PI);
            rightArm.xRot -= 1.6f * hit;
            leftArm.xRot -= 1.3f * hit;
        }
        head.yRot = headYaw;
        head.xRot = headPitch;
        head.zRot = 0.06f;

        // How the ribs point: ahead (positive) or swept back, and how much each joint bends inwards.
        float sweep = 0.3f + 0.03f * breath;
        float bend = 0.22f;
        // How far the string is drawn, in model units.
        float draw = 1.0f;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                float k = ramp(time, 0.0f, 22.0f);
                float shake = 0.02f * k * Mth.sin(age * 2.6f);
                sweep = Mth.lerp(k, sweep, 0.05f) + shake;
                bend = Mth.lerp(k, bend, 0.42f) + shake;
                draw = 1.0f - 4.5f * k;
                body.xRot = -0.12f * k;
                rightArm.xRot = Mth.lerp(k, rightArm.xRot, 0.5f);
                leftArm.xRot = Mth.lerp(k, leftArm.xRot, 0.5f);
                rightArm.zRot = 0.14f + 0.6f * k;
                leftArm.zRot = -0.14f - 0.6f * k;
            }
            case EntityTaintedPillager.THROW -> {
                sweep = 0.45f + 0.15f * Mth.sin(age * 3.0f);
                bend = 0.1f;
                draw = 3.0f;
                body.xRot = -0.15f;
                rightArm.xRot = 0.4f;
                leftArm.xRot = 0.4f;
                rightArm.zRot = 0.6f;
                leftArm.zRot = -0.6f;
            }
            case EntityTaintedPillager.CLING -> {
                // Hand over hand.
                float haul = 0.5f * Mth.sin(age * 0.9f);
                sweep = 0.1f;
                bend = 0.1f;
                body.xRot = -0.25f;
                body.yRot = 0.08f * Mth.sin(age * 0.9f);
                rightArm.xRot = -1.4f + haul;
                leftArm.xRot = -1.4f - haul;
                rightArm.zRot = -0.1f;
                leftArm.zRot = 0.1f;
                rightLeg.xRot = -0.4f;
                leftLeg.xRot = 0.4f;
            }
            case EntityTaintedPillager.GRIND -> {
                // The ribs shut on the victim and saw.
                float bite = Mth.abs(Mth.sin((time - 1.0f) / EntityTaintedPillager.GRIND_EVERY * Mth.PI));
                sweep = 0.75f;
                bend = 0.85f - 0.4f * bite;
                body.xRot = 0.1f;
                rightArm.xRot = -1.2f + 0.2f * bite;
                leftArm.xRot = -1.2f - 0.2f * bite;
                rightArm.zRot = -0.3f;
                leftArm.zRot = 0.3f;
                head.xRot = 0.3f;
                head.zRot = 0.1f * Mth.sin(age);
            }
            case EntityTaintedPillager.STAGGER -> {
                float sway = Mth.sin(age * 0.4f);
                body.xRot = 0.2f;
                body.zRot = 0.08f * sway;
                head.zRot = 0.25f * sway;
                head.xRot = 0.35f;
                sweep = -0.1f;
                bend = -0.1f;
            }
            default -> {
            }
        }

        boolean strung = phase != EntityTaintedPillager.GRIND && phase != EntityTaintedPillager.CLING;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1.0f : -1.0f;
            for (int i = 0; i < RIBS; i++) {
                ModelPart[] rib = ribs[s][i];
                float slant = (i - 1) * 0.28f;
                float yaw = sweep + 0.03f * Mth.sin(age * 0.2f + i + s);
                rib[0].yRot = s == 0 ? yaw : Mth.PI - yaw;
                rib[0].zRot = side * slant;
                rib[1].yRot = side * bend;
                rib[2].yRot = side * bend;
                // Where the rib ends, to tie the string there.
                float x = 0.0f;
                float z = 0.0f;
                float angle = yaw;
                for (int j = 0; j < 3; j++) {
                    x += RIB[j] * Mth.cos(angle);
                    z -= RIB[j] * Mth.sin(angle);
                    angle += bend;
                }
                strings[s][i].visible = strung;
                if (strung) {
                    span(strings[s][i], new Vector3f(side * (2.2f + x * Mth.cos(slant)), ribHeight(i) + x * Mth.sin(slant), -3.6f + z),
                            new Vector3f(0.0f, ribHeight(1), -6.0f - draw), STRING_PIECE);
                }
            }
        }

        // On the chest the bolt moves with the string.
        Vector3f socket = new Vector3f(0.0f, 12.0f + ribHeight(1), -6.0f);
        if (entity.isPieceOff()) {
            float partial = age - entity.tickCount;
            Vector3f at = toModel(entity, entity.getPieceOffset(partial), partial);
            harpoon.setPos(at.x, at.y - 3.0f, at.z);
            harpoon.zRot = phase == EntityTaintedPillager.THROW ? age * 0.8f : 0.0f;
            harpoon.visible = phase != EntityTaintedPillager.GRIND;
        } else {
            harpoon.setPos(socket.x, socket.y, socket.z - draw - 2.0f);
            harpoon.visible = true;
        }
        stretch(tendon, socket, new Vector3f(harpoon.x, harpoon.y, harpoon.z + 3.0f), TENDON_PIECE, age);
        if (!entity.isPieceOff() || phase == EntityTaintedPillager.GRIND) {
            for (ModelPart t : tendon) {
                t.visible = false;
            }
        }
    }
}
