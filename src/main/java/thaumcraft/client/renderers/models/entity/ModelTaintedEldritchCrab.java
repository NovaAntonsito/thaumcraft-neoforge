package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEldritchCrab;

/** The eldritch crab with a broken shell: the helm is a lid with teeth, and what lives under it comes out to shoot. */
public class ModelTaintedEldritchCrab extends ModelTaintedHost<EntityTaintedEldritchCrab> {
    private static final int LEGS = 3;
    private static final int STALKS = 4;

    private final ModelPart body;
    private final ModelPart lid;
    private final ModelPart sac;
    private final ModelPart[] claws = new ModelPart[2];
    private final ModelPart[] pincers = new ModelPart[2];
    private final ModelPart[][] legs = new ModelPart[2][LEGS];
    private final ModelPart[][] feet = new ModelPart[2][2];
    private final ModelPart[][] stalks = new ModelPart[STALKS][];

    public ModelTaintedEldritchCrab() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        lid = body.getChild("lid");
        sac = body.getChild("sac");
        for (int s = 0; s < 2; s++) {
            claws[s] = body.getChild("claw" + s);
            pincers[s] = claws[s].getChild("pincer");
            for (int i = 0; i < LEGS; i++) {
                legs[s][i] = root.getChild("leg" + s + i + "_0");
            }
            feet[s][0] = root.getChild("foot" + s + "0");
            feet[s][1] = root.getChild("foot" + s + "1");
        }
        for (int i = 0; i < STALKS; i++) {
            stalks[i] = chain(body, "stalk" + i + "_", 4);
        }
    }

    private static Flesh f() {
        return new Flesh(128, 64);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 18.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 4).addBox(-4.5f, -0.5f, -0.4f, 9.0f, 5.0f, 9.0f).texOffs(0, 18).addBox(-3.5f, -3.5f, -6.0f, 7.0f, 7.0f, 6.0f)
                .texOffs(0, 31).addBox(-2.5f, -2.0f, -8.0f, 5.0f, 5.0f, 2.0f).texOffs(0, 38).addBox(-2.0f, -1.5f, -9.0f, 4.0f, 4.0f, 1.0f));
        Flesh rim = f().box(Mat.MEAT, -4.0f, -1.0f, 0.2f, 8.0f, 1.0f, 8.0f).box(Mat.TAINT, -3.8f, -3.9f, -4.6f, 4.0f, 2.0f, 3.4f).box(Mat.TAINT, 2.4f, 0.6f, 5.0f, 2.6f, 3.0f, 3.0f)
                .box(Mat.VEINS, -4.5f, -0.4f, -0.4f, 9.0f, 4.8f, 9.0f, 0.15f);
        for (int i = 0; i < 4; i++) {
            rim.box(Mat.BONE, -3.8f + i * 2.2f, -2.0f, -0.7f, 1.0f, 1.8f, 1.0f).box(Mat.BONE, -4.9f, -2.0f, 1.0f + i * 1.9f, 1.0f, 1.8f, 1.0f).box(Mat.BONE, 3.9f, -2.0f, 1.0f + i * 1.9f, 1.0f, 1.8f, 1.0f);
        }
        flesh(body, rim);
        glow(body, f().box(Mat.GLOW, -1.0f, -0.4f, -9.3f, 2.0f, 2.0f, 0.4f));

        PartDefinition lid = bone(body, "lid", PartPose.offset(0.0f, -0.5f, 8.6f));
        skin(lid, CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -4.0f, -9.0f, 9.0f, 4.0f, 9.0f));
        Flesh top = f().box(Mat.VEINS, -4.5f, -4.0f, -9.0f, 9.0f, 4.0f, 9.0f, 0.2f).box(Mat.TAINT, -4.8f, -4.6f, -5.0f, 5.0f, 2.4f, 4.6f).box(Mat.MEAT, -4.0f, -0.4f, -8.6f, 8.0f, 0.8f, 8.2f)
                .box(Mat.BONE, -3.0f, -5.8f, -8.0f, 2.4f, 2.4f, 2.4f).box(Mat.BONE, 0.9f, -5.4f, -6.0f, 2.0f, 2.0f, 2.0f);
        for (int i = 0; i < 4; i++) {
            top.box(Mat.BONE, -2.8f + i * 2.0f, -0.4f, -9.4f, 1.0f, 2.0f, 1.0f).box(Mat.BONE, -4.8f, -0.4f, -7.6f + i * 1.9f, 0.9f, 1.6f, 0.9f).box(Mat.BONE, 3.9f, -0.4f, -7.6f + i * 1.9f, 0.9f, 1.6f, 0.9f);
        }
        flesh(lid, top);
        glow(lid, f().box(Mat.GLOW, -2.4f, -5.2f, -8.3f, 1.2f, 1.2f, 0.5f).box(Mat.GLOW, 1.4f, -4.9f, -6.3f, 1.0f, 1.0f, 0.5f));

        // What lives inside: a sac that swells and spits the spores.
        PartDefinition sac = bone(body, "sac", PartPose.offset(0.0f, -0.6f, 4.0f));
        flesh(sac, f().box(Mat.MEAT, -2.6f, -3.0f, -2.6f, 5.2f, 3.4f, 5.2f).box(Mat.TAINT, -1.8f, -4.4f, -1.8f, 3.6f, 1.8f, 3.6f));
        glow(sac, f().box(Mat.GLOW, -1.1f, -4.9f, -1.1f, 2.2f, 0.8f, 2.2f));
        for (int i = 0; i < STALKS; i++) {
            float a = (i + 0.5f) * Mth.HALF_PI;
            chain(body, "stalk" + i + "_", PartPose.offset(2.6f * Mth.cos(a), -0.8f, 4.0f + 2.6f * Mth.sin(a)), i % 2 == 0 ? Mat.MEAT : Mat.TAINT, 4, 2.6f, 1.5f, 0.8f, 128, 64);
        }

        for (int s = 0; s < 2; s++) {
            boolean right = s == 0;
            float q = right ? -1.0f : 1.0f;
            // Arm, wrist and the upper half of the claw move together.
            PartDefinition claw = bone(body, "claw" + s, PartPose.offset(q * 3.5f, -1.0f, -4.0f));
            CubeListBuilder cubes = CubeListBuilder.create();
            if (!right) {
                cubes.mirror();
            }
            skin(claw, cubes.texOffs(44, 4).addBox(right ? -2.5f : 0.5f, -1.0f, -4.0f, 2.0f, 2.0f, 6.0f).texOffs(0, 55).addBox(q * 2.5f - 2.0f, -2.5f, -6.0f, 4.0f, 5.0f, 3.0f)
                    .texOffs(0, 47).addBox(q * 2.5f - 2.0f, -2.5f, -11.0f, 4.0f, 3.0f, 5.0f));
            flesh(claw, f().box(Mat.BONE, q * 2.5f - 0.6f, -2.6f, -13.2f, 1.2f, 1.2f, 2.6f).box(Mat.BONE, q * 2.5f - 1.6f, 0.2f, -10.6f, 0.9f, 1.4f, 0.9f)
                    .box(Mat.BONE, q * 2.5f + 0.7f, 0.2f, -10.6f, 0.9f, 1.4f, 0.9f).box(Mat.BONE, q * 2.5f - 1.6f, 0.2f, -8.6f, 0.9f, 1.4f, 0.9f)
                    .box(Mat.BONE, q * 2.5f + 0.7f, 0.2f, -8.6f, 0.9f, 1.4f, 0.9f).box(Mat.TAINT, q * 2.5f - 2.2f, -2.9f, -7.0f, 2.4f, 2.0f, 3.0f));
            PartDefinition pincer = bone(claw, "pincer", PartPose.offset(q * 2.5f, 1.5f, -6.0f));
            skin(pincer, CubeListBuilder.create().texOffs(14, 54).addBox(-1.5f, -1.0f, -4.6f, 3.0f, 2.0f, 5.0f));
            flesh(pincer, f().box(Mat.BONE, -1.2f, -1.9f, -4.6f, 0.8f, 1.2f, 0.8f).box(Mat.BONE, 0.4f, -1.9f, -3.6f, 0.8f, 1.2f, 0.8f));

            // Its own legs in front, and the three the taint has added behind.
            for (int k = 0; k < 2; k++) {
                PartDefinition foot = bone(root, "foot" + s + k, PartPose.offset(q * 4.0f, 20.0f, k == 0 ? -3.5f : -1.5f));
                skin(foot, CubeListBuilder.create().texOffs(36, 0).addBox(right ? -5.0f : -1.0f, -1.0f, -1.0f, 6.0f, 2.0f, 2.0f).texOffs(36, 4)
                        .addBox(right ? -5.0f : 3.0f, 1.0f, -1.0f, 2.0f, 3.6f, 2.0f));
            }
            for (int i = 0; i < LEGS; i++) {
                limb(root, "leg" + s + i + "_", PartPose.offset(q * 3.8f, 19.5f, 1.0f + i * 2.6f), new Mat[] { Mat.MEAT, Mat.TAINT, Mat.BONE }, new float[] { 4.6f, 4.0f, 3.4f }, 1.9f, 1.1f, 128, 64);
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void animate(EntityTaintedEldritchCrab entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.12f);
        boolean firing = phase == EntityTaintedEldritchCrab.VOLLEY;
        // It sinks and recoils with each shot.
        float shot = firing ? 1.0f - ramp(time % EntityTaintedEldritchCrab.SHOOT_EVERY, 0.0f, 6.0f) : 0.0f;
        float planted = switch (phase) {
            case EntityTaintedHost.WARN -> ramp(time, 0.0f, 8.0f);
            case EntityTaintedEldritchCrab.VOLLEY -> 1.0f;
            case EntityTaintedEldritchCrab.CLOSE -> 1.0f - ramp(time, 8.0f, 20.0f);
            default -> 0.0f;
        };
        body.y += 0.3f * breath * (1.0f - planted) + 0.8f * planted + 1.2f * shot;
        body.z += 1.4f * shot;
        body.xRot = -0.14f * planted;
        lid.xRot = -0.05f - 0.04f * breath - 1.15f * open - 0.2f * shot;
        if (phase == EntityTaintedHost.WARN) {
            lid.xRot += 0.05f * open * Mth.sin(age * 2.2f);
        }
        float swell = 0.55f + 0.6f * open + (phase == EntityTaintedHost.WARN ? 0.12f * Mth.sin(age * 0.9f) * open : 0.0f) - 0.35f * shot;
        sac.xScale = sac.zScale = Math.min(1.25f, swell);
        sac.yScale = Math.max(0.3f, open * swell * 1.3f);
        for (int i = 0; i < STALKS; i++) {
            float a = (i + 0.5f) * Mth.HALF_PI;
            stalks[i][0].xRot = -0.75f * Mth.sin(a);
            stalks[i][0].zRot = 0.75f * Mth.cos(a);
            wave(stalks[i], open, 0.1f, 0.2f, age * 0.26f + i * 1.7f);
        }

        float hit = attackTime > 0.0f ? Mth.sin(attackTime * Mth.PI) : 0.0f;
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            float snap = 0.5f + 0.5f * Mth.sin(age * 0.25f + s * 0.8f);
            claws[s].yRot = -q * (0.15f + 0.3f * planted - 0.2f * hit) + 0.04f * breath;
            claws[s].xRot = -0.06f * breath * q - 0.35f * planted - 0.5f * hit;
            pincers[s].xRot = 0.15f + 0.25f * snap + 0.3f * planted;
            for (int k = 0; k < 2; k++) {
                float step = Mth.cos(swing * 1.3324f + (k + s) % 2 * Mth.PI) * 0.4f * swingAmount;
                feet[s][k].yRot = q * (k == 0 ? 0.21f : -0.21f) + step;
                feet[s][k].zRot = -q * (0.3f + Math.max(0.0f, step) * 0.6f) + q * 0.3f;
            }
            for (int i = 0; i < LEGS; i++) {
                float step = Mth.cos(swing * 1.3324f + (i + s) % 2 * Mth.PI) * 0.4f * swingAmount;
                float yaw = (i - 0.6f) * 0.42f + step * q;
                ModelPart leg = legs[s][i];
                // Along x, up to the knee and down to the floor.
                leg.yRot = s == 0 ? Mth.PI + yaw : -yaw;
                leg.zRot = (s == 0 ? 1.0f : -1.0f) * (0.55f - 0.15f * planted + Math.max(0.0f, step) * 0.5f);
                ModelPart knee = leg.getChild("leg" + s + i + "_1");
                knee.zRot = 1.15f;
                knee.getChild("leg" + s + i + "_2").zRot = 0.75f;
            }
        }
    }
}
