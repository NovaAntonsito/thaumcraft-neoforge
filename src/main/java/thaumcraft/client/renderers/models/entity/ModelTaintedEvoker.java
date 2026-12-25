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
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEvoker;

/** The evoker of maws: its robe opens like a mouth, its hands like flowers. Its attack draws the maw that opens under the victim. */
public class ModelTaintedEvoker extends ModelTaintedHost<EntityTaintedEvoker> {
    private static final int FINGERS = 5;
    private static final int PETALS = 8;
    private static final float MAW = 21.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] flaps = new ModelPart[2];
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[][] fingers = new ModelPart[2][FINGERS];
    private final ModelPart[][] tongues = new ModelPart[2][];
    private final ModelPart maw;
    private final ModelPart[] petals = new ModelPart[PETALS];

    public ModelTaintedEvoker() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        maw = root.getChild("maw");
        for (int s = 0; s < 2; s++) {
            flaps[s] = body.getChild("flap" + s);
            arms[s] = body.getChild("arm" + s);
            tongues[s] = chain(body, "tongue" + s + "_", 5);
            for (int i = 0; i < FINGERS; i++) {
                fingers[s][i] = arms[s].getChild("hand" + i).getChild("finger");
            }
        }
        for (int i = 0; i < PETALS; i++) {
            petals[i] = maw.getChild("base" + i).getChild("petal");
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
        flesh(leg, f().box(Mat.TAINT, 0.4f, 6.0f, -2.5f, 2.0f, 4.0f, 2.0f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 38).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 18.0f, 5.0f, new CubeDeformation(0.4f)));
        flesh(body, f().box(Mat.MEAT, -3.4f, -11.6f, -2.9f, 6.8f, 17.0f, 0.8f).box(Mat.TAINT, -2.0f, -3.0f, -3.3f, 3.0f, 3.6f, 0.8f)
                .box(Mat.BONE, -1.5f, -9.4f, -3.6f, 3.0f, 3.0f, 1.0f).box(Mat.TAINT, 0.8f, -11.0f, 2.8f, 3.4f, 7.0f, 1.0f));
        glow(body, f().box(Mat.GLOW, -0.8f, -8.7f, -3.9f, 1.6f, 1.6f, 0.6f));
        for (int s = 0; s < 2; s++) {
            boolean right = s == 0;
            // Each half of the front of the robe, hinged on the outside, with its fangs crossing those of the other.
            PartDefinition flap = bone(body, "flap" + s, PartPose.offset(right ? -4.3f : 4.3f, 0.0f, -2.6f));
            skin(flap, CubeListBuilder.create().texOffs(right ? 5 : 9, 43).addBox(right ? 0.0f : -4.0f, -12.0f, -1.2f, 4.0f, 18.0f, 1.0f));
            Flesh fangs = f().box(Mat.TAINT, right ? 0.0f : -2.4f, right ? -2.0f : -9.0f, -1.5f, 2.4f, 5.0f, 1.0f);
            for (int i = 0; i < 6; i++) {
                fangs.box(Mat.BONE, right ? 3.2f : -6.0f, -11.4f + i * 2.8f + s * 1.4f, -1.9f, 2.8f, 1.0f, 1.0f);
            }
            flesh(flap, fangs);
            chain(body, "tongue" + s + "_", PartPose.offset(right ? -1.0f : 1.2f, -5.0f + s * 4.0f, -2.6f), right ? Mat.MEAT : Mat.PINK, 5, 3.4f, 1.8f, 0.9f, 64, 64);

            PartDefinition arm = bone(body, "arm" + s, PartPose.offset(right ? -5.0f : 5.0f, -10.0f, 0.0f));
            CubeListBuilder cubes = CubeListBuilder.create().texOffs(40, 46);
            skin(arm, (right ? cubes : cubes.mirror()).addBox(right ? -3.0f : -1.0f, -2.0f, -2.0f, 4.0f, 10.0f, 4.0f));
            float x = right ? -1.0f : 1.0f;
            flesh(arm, f().box(Mat.TAINT, x - 2.2f, 4.0f, -2.2f, 4.4f, 4.4f, 4.4f).box(Mat.MEAT, x - 1.5f, 8.0f, -1.5f, 3.0f, 2.0f, 3.0f));
            glow(arm, f().box(Mat.GLOW, x - 0.8f, 9.8f, -0.8f, 1.6f, 0.8f, 1.6f));
            for (int i = 0; i < FINGERS; i++) {
                PartDefinition hand = bone(arm, "hand" + i, PartPose.offsetAndRotation(x, 9.6f, 0.0f, 0.0f, i * Mth.TWO_PI / FINGERS, 0.0f));
                flesh(bone(hand, "finger", PartPose.offset(0.0f, 0.0f, -1.2f)), f().box(Mat.MEAT, -0.7f, 0.0f, -0.6f, 1.4f, 3.6f, 1.2f).box(Mat.BONE, -0.5f, 3.4f, -0.5f, 1.0f, 2.8f, 0.9f));
            }
        }

        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -10.0f, -4.0f, 8.0f, 8.0f, 8.0f).texOffs(24, 0).addBox(-1.0f, -3.4f, -6.0f, 2.0f, 3.0f, 2.0f));
        Flesh gums = f().box(Mat.MEAT, -3.6f, -2.4f, -3.6f, 7.2f, 0.8f, 7.2f).box(Mat.TAINT, 1.6f, -10.5f, -1.0f, 3.0f, 3.0f, 4.0f);
        for (int i = 0; i < 5; i++) {
            gums.box(Mat.BONE, -3.8f + i * 1.65f, -2.2f, -4.3f, 0.9f, i % 2 == 0 ? 2.2f : 1.6f, 0.9f);
        }
        flesh(head, gums);
        PartDefinition jaw = bone(head, "jaw", PartPose.offset(0.0f, -1.8f, 3.0f));
        skin(jaw, CubeListBuilder.create().texOffs(0, 8).addBox(-4.0f, 0.0f, -7.0f, 8.0f, 2.0f, 8.0f));
        Flesh teeth = f().box(Mat.MEAT, -3.5f, -0.4f, -6.6f, 7.0f, 0.8f, 6.8f);
        for (int i = 0; i < 4; i++) {
            teeth.box(Mat.BONE, -3.0f + i * 1.65f, -1.7f, -7.2f, 0.9f, 1.8f, 0.9f);
        }
        flesh(jaw, teeth);

        // The maw in the ground: a wet floor, and petals of flesh and fangs around it.
        PartDefinition maw = bone(root, "maw", PartPose.ZERO);
        flesh(maw, f().box(Mat.MEAT, -13.0f, -0.6f, -19.0f, 26.0f, 0.5f, 38.0f).box(Mat.MEAT, -19.0f, -0.55f, -13.0f, 38.0f, 0.5f, 26.0f)
                .box(Mat.TAINT, -7.0f, -0.9f, -11.0f, 14.0f, 0.5f, 22.0f).box(Mat.TAINT, -11.0f, -0.85f, -7.0f, 22.0f, 0.5f, 14.0f));
        for (int i = 0; i < PETALS; i++) {
            PartDefinition base = bone(maw, "base" + i, PartPose.rotation(0.0f, (i + 0.5f) * Mth.TWO_PI / PETALS, 0.0f));
            Flesh petal = f().box(i % 2 == 0 ? Mat.MEAT : Mat.TAINT, -6.0f, -11.0f, -1.5f, 12.0f, 11.0f, 3.0f).box(Mat.MEAT, -4.0f, -15.0f, -1.2f, 8.0f, 4.0f, 2.4f);
            for (int j = 0; j < 3; j++) {
                petal.box(Mat.BONE, -4.0f + j * 3.0f, j == 1 ? -22.0f : -19.5f, -0.8f, 2.0f, j == 1 ? 7.4f : 5.0f, 1.6f)
                        .box(Mat.BONE, -4.6f + j * 3.6f, -9.0f + (j % 2) * 3.0f, 1.2f, 1.6f, 1.6f, 2.6f);
            }
            flesh(bone(base, "petal", PartPose.offset(0.0f, 0.0f, -MAW)), petal);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedEvoker entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;

        float breath = Mth.sin(age * 0.1f);
        head.yRot = headYaw;
        head.xRot = headPitch;
        // How high the hands are.
        float raised = switch (phase) {
            case EntityTaintedHost.WARN -> ramp(time, 0.0f, 12.0f);
            case EntityTaintedEvoker.MAW -> 1.0f - 0.45f * ramp(time, 3.0f, 8.0f);
            case EntityTaintedEvoker.SPIT -> time < 5.0f ? 1.0f : 1.0f - ramp(time, 6.0f, 16.0f);
            case EntityTaintedEvoker.SUMMON -> ramp(time, 0.0f, 10.0f);
            default -> 0.0f;
        };
        float tremble = raised * 0.08f * Mth.sin(age * 1.5f);
        body.xRot = -0.08f * open + 0.02f * breath;
        head.xRot -= 0.25f * raised;
        jaw.xRot = 0.08f + 0.04f * breath + 0.55f * open + (attackTime > 0.0f ? 0.5f * Mth.sin(attackTime * Mth.PI) : 0.0f);
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            float walk = Mth.cos(swing * 0.6662f + (s == 0 ? Mth.PI : 0.0f)) * 0.6f * swingAmount;
            flaps[s].yRot = -q * (0.06f + 0.03f * breath + 1.05f * open);
            arms[s].xRot = Mth.lerp(raised, -0.2f + walk + 0.05f * breath * q, phase == EntityTaintedEvoker.SUMMON ? -2.9f : -2.3f) + q * tremble;
            arms[s].zRot = -q * Mth.lerp(raised, 0.12f, phase == EntityTaintedEvoker.SUMMON ? -0.7f : -0.35f);
            for (int i = 0; i < FINGERS; i++) {
                fingers[s][i].xRot = -0.12f - 0.05f * Mth.sin(age * 0.2f + i) - 1.1f * raised;
            }
            tongues[s][0].xRot = 1.5f;
            tongues[s][0].zRot = q * 0.25f;
            wave(tongues[s], open, -0.14f, 0.17f, age * 0.24f + s * 2.0f);
        }

        // The maw: it rises open, shuts with each bite, and opens wide to spit.
        float up = switch (phase) {
            case EntityTaintedEvoker.MAW -> ramp(time, 0.0f, 3.0f);
            case EntityTaintedEvoker.SPIT -> 1.0f - ramp(time, 8.0f, 17.0f);
            default -> 0.0f;
        };
        maw.visible = up > 0.02f;
        if (maw.visible) {
            Vector3f spot = toModel(entity, entity.getAim(), age - entity.tickCount);
            maw.setPos(spot.x, spot.y, spot.z);
            float lean;
            if (phase == EntityTaintedEvoker.SPIT) {
                lean = -0.45f;
            } else {
                float t = time / EntityTaintedEvoker.BITE_EVERY;
                float near = Math.abs(t - Math.max(1, Math.round(t))) * EntityTaintedEvoker.BITE_EVERY;
                lean = Mth.lerp(ramp(near, 0.5f, 4.0f), 0.85f, time < EntityTaintedEvoker.BITE_EVERY ? -0.35f : 0.3f);
            }
            maw.xScale = maw.zScale = 0.4f + 0.6f * up;
            for (int i = 0; i < PETALS; i++) {
                petals[i].y = 24.0f * (1.0f - up);
                petals[i].xRot = lean + 0.05f * Mth.sin(age * 0.6f + i * 2.0f);
            }
        }
    }
}
