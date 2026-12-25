package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVindicator;

/** The guillotine vindicator: apart at the waist, with axes of bone for arms. In its whirl the torso spins over the legs. */
public class ModelTaintedVindicator extends ModelTaintedHost<EntityTaintedVindicator> {
    private static final int GUTS = 4;
    private static final int TRAIL = 5;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart waist;
    private final ModelPart upper;
    private final ModelPart head;
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[] hands = new ModelPart[2];
    private final ModelPart[][] guts = new ModelPart[2][];
    private final ModelPart[][] trail = new ModelPart[2][TRAIL];

    public ModelTaintedVindicator() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        waist = root.getChild("waist");
        upper = waist.getChild("upper");
        head = upper.getChild("head");
        for (int s = 0; s < 2; s++) {
            arms[s] = upper.getChild("arm" + s);
            hands[s] = upper.getChild("hand" + s);
            guts[s] = chain(waist, "gut" + s + "_", GUTS);
            for (int i = 0; i < TRAIL; i++) {
                trail[s][i] = upper.getChild("trail" + s + "_" + i);
            }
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

        PartDefinition waist = bone(root, "waist", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(waist, CubeListBuilder.create().texOffs(16, 29).addBox(-4.0f, -3.0f, -3.0f, 8.0f, 3.0f, 6.0f));
        Flesh low = f().box(Mat.MEAT, -3.6f, -3.6f, -2.6f, 7.2f, 1.0f, 5.2f).box(Mat.BONE, -0.9f, -5.0f, -0.6f, 1.8f, 3.0f, 1.8f).box(Mat.TAINT, -4.4f, -2.6f, -1.0f, 2.0f, 2.6f, 3.0f);
        Flesh high = f().box(Mat.MEAT, -3.6f, -0.6f, -2.6f, 7.2f, 1.2f, 5.2f).box(Mat.VEINS, -4.0f, -9.0f, -3.0f, 8.0f, 9.0f, 6.0f, 0.3f).box(Mat.TAINT, -4.4f, -7.0f, -3.5f, 3.0f, 3.0f, 1.4f)
                .box(Mat.BONE, 0.8f, -6.8f, -3.8f, 2.2f, 2.2f, 1.2f);
        for (int i = 0; i < 5; i++) {
            low.box(Mat.BONE, -3.6f + i * 1.55f, i % 2 == 0 ? -5.4f : -4.8f, -3.5f, 1.0f, i % 2 == 0 ? 2.6f : 2.0f, 1.0f);
            high.box(Mat.BONE, -2.9f + i * 1.45f, 0.0f, -3.6f, 1.0f, i % 2 == 0 ? 1.8f : 2.6f, 1.0f);
        }
        flesh(waist, low);
        PartDefinition upper = bone(waist, "upper", PartPose.offset(0.0f, -3.6f, 0.0f));
        skin(upper, CubeListBuilder.create().texOffs(16, 20).addBox(-4.0f, -9.0f, -3.0f, 8.0f, 9.0f, 6.0f));
        flesh(upper, high);
        glow(upper, f().box(Mat.GLOW, 1.4f, -6.2f, -4.1f, 1.0f, 1.0f, 0.5f));

        PartDefinition head = bone(upper, "head", PartPose.offset(0.0f, -9.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -10.0f, -4.0f, 8.0f, 10.0f, 8.0f).texOffs(24, 0).addBox(-1.0f, -3.0f, -6.0f, 2.0f, 4.0f, 2.0f));
        flesh(head, f().box(Mat.TAINT, 1.4f, -10.5f, -4.4f, 3.0f, 3.4f, 3.0f).box(Mat.MEAT, 2.6f, -7.4f, -1.0f, 1.8f, 5.0f, 4.0f));

        for (int s = 0; s < 2; s++) {
            boolean right = s == 0;
            float x = right ? -1.0f : 1.0f;
            PartDefinition arm = bone(upper, "arm" + s, PartPose.offset(right ? -5.0f : 5.0f, -7.0f, 0.0f));
            CubeListBuilder cubes = CubeListBuilder.create().texOffs(40, 46);
            skin(arm, (right ? cubes : cubes.mirror()).addBox(right ? -3.0f : -1.0f, -2.0f, -2.0f, 4.0f, 7.0f, 4.0f));
            // The forearm is the haft; the blade is a slab of bone with teeth on both edges.
            Flesh axe = f().box(Mat.MEAT, x - 2.2f, 3.4f, -2.2f, 4.4f, 2.8f, 4.4f).box(Mat.BONE, x - 1.2f, 5.6f, -1.2f, 2.4f, 4.0f, 2.4f)
                    .box(Mat.BONE, x - 0.8f, 8.6f, -4.5f, 1.6f, 9.0f, 9.0f).box(Mat.PINK, x - 1.0f, 10.4f, -2.0f, 2.0f, 4.4f, 4.0f).box(Mat.MEAT, x - 1.4f, 8.2f, -1.6f, 2.8f, 2.4f, 3.2f);
            for (int i = 0; i < 5; i++) {
                axe.box(Mat.BONE, x - 0.5f, 8.8f + i * 1.8f, -5.8f, 1.0f, 1.0f, 1.6f).box(Mat.BONE, x - 0.5f, 8.8f + i * 1.8f, 4.2f, 1.0f, 1.0f, 1.6f);
            }
            flesh(arm, axe);
            // A small spare arm on the chest.
            flesh(bone(upper, "hand" + s, PartPose.offset(right ? -1.6f : 1.8f, -4.0f, -2.8f)), f().box(right ? Mat.TAINT : Mat.PINK, -0.8f, 0.0f, -0.8f, 1.6f, 4.4f, 1.6f)
                    .box(Mat.BONE, -0.4f, 4.0f, -1.8f, 0.8f, 2.4f, 2.6f));
            chain(waist, "gut" + s + "_", PartPose.offset(right ? -1.8f : 1.8f, -3.0f, 0.6f), right ? Mat.MEAT : Mat.TAINT, GUTS, 3.2f, 1.8f, 0.9f, 64, 64);
            for (int i = 0; i < TRAIL; i++) {
                float w = 7.0f - i;
                glow(bone(upper, "trail" + s + "_" + i, PartPose.offset(0.0f, -7.0f, 0.0f)), f().box(Mat.GLOW, right ? -22.0f : 22.0f - w, -0.3f, -2.6f, w, 0.6f, 5.2f));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedVindicator entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;

        float breath = Mth.sin(age * 0.11f);
        head.yRot = headYaw;
        head.xRot = headPitch;
        // Arms: 0 hanging, 1 straight out.
        float out = 0.0f;
        float turn = 0.0f;
        boolean spinning = phase == EntityTaintedVindicator.SPIN;
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                float k = ramp(time, 2.0f, 26.0f);
                turn = 1.5f * k + 0.03f * k * Mth.sin(age * 2.5f);
                out = 0.75f * k;
                rightLeg.xRot = -0.35f * k;
                leftLeg.xRot = 0.35f * k;
                upper.xRot = 0.12f * k;
                head.yRot = -turn * 0.75f;
                head.xRot = 0.0f;
            }
            case EntityTaintedVindicator.SPIN -> {
                // One turn each TURN_TICKS, from where the warning left it to straight ahead.
                turn = 1.5f - (1.5f + 4.0f * Mth.TWO_PI) * time / EntityTaintedVindicator.SPIN_TICKS;
                out = 1.0f;
                rightLeg.xRot = 0.6f * Mth.sin(age * 1.3f);
                leftLeg.xRot = -rightLeg.xRot;
                head.yRot = 0.0f;
                head.xRot = -0.2f;
            }
            case EntityTaintedVindicator.STAGGER -> {
                float sway = 1.0f - ramp(time, 28.0f, 40.0f);
                out = 0.6f * (1.0f - ramp(time, 0.0f, 10.0f));
                upper.zRot = 0.22f * sway * Mth.sin(age * 0.35f);
                upper.xRot = 0.25f * sway;
                turn = 0.3f * sway * Mth.sin(age * 0.35f + 1.0f);
                head.zRot = 0.3f * sway * Mth.sin(age * 0.35f + 2.0f);
                head.xRot = 0.3f * sway;
            }
            default -> {
            }
        }
        upper.y -= 0.3f + 0.15f * breath + 2.0f * open;
        upper.xRot += 0.03f * breath;
        upper.yRot = turn;
        float hit = attackTime > 0.0f ? Mth.sin(attackTime * Mth.PI) : 0.0f;
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            float walk = Mth.cos(swing * 0.6662f + (s == 0 ? Mth.PI : 0.0f)) * 0.5f * swingAmount;
            arms[s].xRot = Mth.lerp(out, -0.25f + walk + 0.05f * breath * q, 0.0f) - 1.9f * hit;
            arms[s].zRot = -q * Mth.lerp(out, 0.12f, 1.5f);
            hands[s].xRot = -0.6f + 0.15f * Mth.sin(age * 0.2f + s) - 0.7f * open;
            hands[s].zRot = q * 0.3f;
            guts[s][0].xRot = 0.5f + s * 0.6f;
            guts[s][0].zRot = q * 1.0f;
            wave(guts[s], open, 0.3f, 0.2f, age * 0.3f + s * 2.0f);
            // The blades leave light behind them.
            for (int i = 0; i < TRAIL; i++) {
                trail[s][i].visible = spinning && time > 2.0f && time < EntityTaintedVindicator.SPIN_TICKS - 2.0f;
                trail[s][i].yRot = 0.35f + 0.24f * i;
            }
        }
    }
}
