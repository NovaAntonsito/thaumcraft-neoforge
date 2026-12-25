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
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEnderman;

/** The torn enderman: the jaw opens the body down to the hip, and each arm is split in two. Its attack draws portals here and behind the victim. */
public class ModelTaintedEnderman extends ModelTaintedHost<EntityTaintedEnderman> {
    private static final int BACK = 5;
    private static final int REACHING = 3;
    private static final int PIECES = 5;
    private static final float PIECE = 5.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart[] sides = new ModelPart[2];
    private final ModelPart head;
    private final ModelPart[] jaws = new ModelPart[2];
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[][] forks = new ModelPart[2][2];
    private final ModelPart[][] back = new ModelPart[2][];
    private final ModelPart[] near = new ModelPart[2];
    private final ModelPart[] far = new ModelPart[REACHING];
    private final ModelPart[][] reaching = new ModelPart[REACHING][PIECES];
    private final ModelPart[] claws = new ModelPart[REACHING];

    public ModelTaintedEnderman() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        for (int s = 0; s < 2; s++) {
            sides[s] = body.getChild("side" + s);
            jaws[s] = head.getChild("jaw" + s);
            arms[s] = body.getChild("arm" + s);
            forks[s][0] = arms[s].getChild("fork0");
            forks[s][1] = arms[s].getChild("fork1");
            back[s] = chain(body, "back" + s + "_", BACK);
            near[s] = root.getChild("near" + s);
        }
        for (int i = 0; i < REACHING; i++) {
            far[i] = root.getChild("far" + i);
            claws[i] = root.getChild("claw" + i);
            for (int j = 0; j < PIECES; j++) {
                reaching[i][j] = root.getChild("reach" + i + "_" + j);
            }
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-2.0f, -5.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(56, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 29.0f, 2.0f));
        flesh(leg, f().box(Mat.TAINT, -1.4f, 9.0f, -1.3f, 1.6f, 4.0f, 2.6f));
        leg = bone(root, "left_leg", PartPose.offset(2.0f, -5.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(56, 0).mirror().addBox(-1.0f, 0.0f, -1.0f, 2.0f, 29.0f, 2.0f));

        // The hip stays whole; above it the body is two halves with teeth on the edges.
        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, -2.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(32, 25).addBox(-4.0f, -3.0f, -2.0f, 8.0f, 3.0f, 4.0f));
        flesh(body, f().box(Mat.MEAT, -3.4f, -12.0f, 0.6f, 6.8f, 10.0f, 1.2f).box(Mat.TAINT, 1.0f, -4.0f, -2.6f, 3.4f, 3.4f, 2.0f)
                .box(Mat.MEAT, -3.0f, -4.0f, -1.6f, 6.0f, 1.6f, 3.0f));
        glow(body, f().box(Mat.GLOW, 2.0f, -3.0f, -3.0f, 1.4f, 1.4f, 0.6f));
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            PartDefinition side = bone(body, "side" + s, PartPose.offset(q * 3.0f, -3.0f, 1.0f));
            skin(side, CubeListBuilder.create().texOffs(s == 0 ? 32 : 36, 16).addBox(s == 0 ? -1.0f : -3.0f, -9.0f, -3.0f, 4.0f, 9.0f, 4.0f));
            Flesh edge = f().box(Mat.TAINT, s == 0 ? -1.2f : -1.8f, -6.0f, -3.3f, 3.0f, 4.0f, 1.0f).box(Mat.MEAT, s == 0 ? 2.4f : -3.2f, -8.8f, -2.8f, 0.8f, 8.4f, 3.4f);
            for (int i = 0; i < 4; i++) {
                edge.box(Mat.BONE, s == 0 ? 2.4f : -4.4f, -8.4f + i * 2.1f, -3.7f, 2.0f, 0.9f, 0.9f);
            }
            flesh(side, edge);

            PartDefinition arm = bone(body, "arm" + s, PartPose.offset(q * 5.0f, -10.0f, 0.0f));
            CubeListBuilder upper = CubeListBuilder.create().texOffs(56, 0);
            skin(arm, (s == 0 ? upper : upper.mirror()).addBox(-1.0f, -2.0f, -1.0f, 2.0f, 13.0f, 2.0f));
            flesh(arm, f().box(Mat.TAINT, -1.3f, 6.0f, -1.3f, 2.6f, 5.6f, 2.6f));
            for (int k = 0; k < 2; k++) {
                float z = k == 0 ? -1.0f : 0.2f;
                Flesh fork = f().box(k == 0 ? Mat.TAINT : Mat.MEAT, -1.0f, 0.0f, z, 2.0f, 14.0f, 0.9f).box(Mat.BONE, -0.6f, 13.6f, z, 1.2f, 3.4f, 0.9f);
                for (int i = 0; i < 4; i++) {
                    fork.box(Mat.BONE, -0.4f, 2.0f + i * 3.0f, k == 0 ? 0.0f : -0.6f, 0.8f, 0.8f, 0.8f);
                }
                flesh(bone(arm, "fork" + k, PartPose.offset(0.0f, 11.0f, 0.0f)), fork);
            }
            chain(body, "back" + s + "_", PartPose.offset(q * 1.6f, -9.0f + s * 3.0f, 1.8f), s == 0 ? Mat.MEAT : Mat.TAINT, BACK, 4.0f, 1.8f, 0.8f, 64, 32);
        }

        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -11.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 5.0f, 8.0f));
        Flesh gums = f().box(Mat.MEAT, -3.6f, -3.4f, -3.6f, 7.2f, 0.8f, 7.2f).box(Mat.TAINT, 1.4f, -8.4f, 0.0f, 3.0f, 3.0f, 3.0f);
        for (int i = 0; i < 5; i++) {
            gums.box(Mat.BONE, -3.8f + i * 1.65f, -3.2f, -4.2f, 0.9f, i % 2 == 0 ? 2.6f : 1.8f, 0.9f);
        }
        flesh(head, gums);
        // Its own eyes, which shine as always.
        glow(head, f().box(Mat.GLOW, -3.5f, -4.4f, -4.15f, 2.6f, 0.9f, 0.3f).box(Mat.GLOW, 0.9f, -4.4f, -4.15f, 2.6f, 0.9f, 0.3f));
        for (int s = 0; s < 2; s++) {
            PartDefinition jaw = bone(head, "jaw" + s, PartPose.offset(s == 0 ? -2.0f : 2.0f, -2.6f, 3.0f));
            skin(jaw, CubeListBuilder.create().texOffs(s == 0 ? 0 : 4, 5).addBox(-2.0f, 0.0f, -7.0f, 4.0f, 2.6f, 7.0f));
            flesh(jaw, f().box(Mat.MEAT, -1.7f, -0.4f, -6.6f, 3.4f, 0.8f, 6.2f).box(Mat.BONE, -1.6f, -1.9f, -7.2f, 0.9f, 2.0f, 0.9f)
                    .box(Mat.BONE, 0.4f, -1.6f, -7.2f, 0.9f, 1.8f, 0.9f));
        }

        for (int s = 0; s < 2; s++) {
            portal(root, "near" + s, 1.0f);
        }
        for (int i = 0; i < REACHING; i++) {
            portal(root, "far" + i, 1.25f);
            for (int j = 0; j < PIECES; j++) {
                float r = 3.4f - 0.3f * j;
                flesh(bone(root, "reach" + i + "_" + j, PartPose.ZERO), f().box((i + j) % 2 == 0 ? Mat.TAINT : Mat.MEAT, -r / 2.0f, -r / 2.0f, 0.0f, r, r, PIECE));
            }
            flesh(bone(root, "claw" + i, PartPose.ZERO), f().box(Mat.MEAT, -1.5f, -1.5f, -0.5f, 3.0f, 3.0f, 3.0f).box(Mat.BONE, -2.0f, -0.6f, 1.6f, 1.2f, 1.2f, 5.0f)
                    .box(Mat.BONE, 0.8f, -0.6f, 1.6f, 1.2f, 1.2f, 5.0f).box(Mat.BONE, -0.6f, -2.2f, 1.6f, 1.2f, 1.2f, 5.0f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A thin pool of dark in the air with a ring of light, made of blocks. */
    private static void portal(PartDefinition root, String name, float k) {
        PartDefinition portal = bone(root, name, PartPose.ZERO);
        flesh(portal, f().box(Mat.TAINT, -3.0f * k, -7.0f * k, -0.2f, 6.0f * k, 14.0f * k, 0.4f).box(Mat.TAINT, -5.0f * k, -5.0f * k, -0.25f, 10.0f * k, 10.0f * k, 0.5f));
        Flesh ring = f();
        for (int s = -1; s <= 1; s += 2) {
            ring.box(Mat.GLOW, -3.0f * k, s * 7.0f * k - 0.5f, -0.5f, 6.0f * k, 1.0f, 1.0f).box(Mat.GLOW, s * 5.0f * k - 0.5f, -5.0f * k, -0.5f, 1.0f, 10.0f * k, 1.0f)
                    .box(Mat.GLOW, s * 4.0f * k - 1.0f * k, -6.0f * k - 0.5f, -0.5f, 2.0f * k, 1.0f, 1.0f).box(Mat.GLOW, s * 4.0f * k - 1.0f * k, 6.0f * k - 0.5f, -0.5f, 2.0f * k, 1.0f, 1.0f);
        }
        glow(portal, ring);
    }

    private static void openPortal(ModelPart portal, float size, float age, int seed) {
        portal.visible = size > 0.03f;
        float pulse = size * (1.0f + 0.05f * Mth.sin(age * 0.7f + seed));
        portal.xScale = pulse;
        portal.yScale = pulse;
        portal.zRot = 0.08f * Mth.sin(age * 0.2f + seed * 2.0f);
    }

    /** 1 at each blow, back to 0 between them. */
    private static float jab(float time) {
        float t = time - EntityTaintedEnderman.FIRST_STRIKE;
        float near = Math.abs(t - Math.round(t / EntityTaintedEnderman.STRIKE_EVERY) * EntityTaintedEnderman.STRIKE_EVERY);
        return time < 0.0f || t > EntityTaintedEnderman.STRIKE_EVERY * (EntityTaintedEnderman.STRIKES - 0.5f) ? 0.0f : 1.0f - ramp(near, 0.5f, 4.0f);
    }

    @Override
    protected void animate(EntityTaintedEnderman entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.09f);
        rightLeg.xRot = Mth.clamp(Mth.cos(swing * 0.6662f) * 0.7f * swingAmount, -0.4f, 0.4f);
        leftLeg.xRot = Mth.clamp(Mth.cos(swing * 0.6662f + Mth.PI) * 0.7f * swingAmount, -0.4f, 0.4f);
        head.yRot = headYaw;
        head.xRot = headPitch * 0.7f;
        float gape = Math.max(open, attackTime > 0.0f ? Mth.sin(attackTime * Mth.PI) * 0.7f : 0.0f);
        float shake = phase == EntityTaintedHost.WARN ? 0.03f * Mth.sin(age * 2.4f) * ramp(time, 0.0f, 25.0f) : 0.0f;
        body.xRot = 0.03f * breath;
        head.xRot -= 0.35f * gape;
        // How far the arms are in the portals.
        float in = switch (phase) {
            case EntityTaintedHost.WARN -> ramp(time, 14.0f, 28.0f);
            case EntityTaintedEnderman.STRIKE -> 1.0f;
            case EntityTaintedEnderman.CLOSE -> 1.0f - ramp(time, 2.0f, 12.0f);
            default -> 0.0f;
        };
        float jab = phase == EntityTaintedEnderman.STRIKE ? jab(time) : 0.0f;
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            sides[s].zRot = q * (0.03f + 0.02f * breath + 0.3f * gape) + shake;
            sides[s].yRot = -q * 0.35f * gape;
            jaws[s].xRot = 0.12f + 0.04f * breath + 0.65f * gape;
            jaws[s].yRot = -q * 0.3f * gape;
            float walk = Mth.clamp(Mth.cos(swing * 0.6662f + (s == 0 ? Mth.PI : 0.0f)) * 0.5f * swingAmount, -0.4f, 0.4f);
            arms[s].xRot = Mth.lerp(in, -0.08f + walk + 0.03f * breath * q, -1.5f - 0.06f * jab);
            arms[s].zRot = Mth.lerp(in, -q * (0.05f + 0.1f * open), 0.0f) + shake;
            if (attackTime > 0.0f && in == 0.0f) {
                arms[s].xRot -= 1.7f * Mth.sin(attackTime * Mth.PI);
            }
            float fork = 0.06f + 0.02f * breath + 0.35f * gape * (1.0f - in);
            forks[s][0].xRot = -fork;
            forks[s][1].xRot = fork;
            forks[s][0].yScale = forks[s][1].yScale = 1.0f - 0.92f * in;
            back[s][0].xRot = -0.5f;
            back[s][0].zRot = q * 0.7f;
            wave(back[s], gape, 0.22f, 0.16f, age * 0.22f + s * 2.0f);
        }

        // The portals: two at its hands, three at the back of the victim.
        float shown = switch (phase) {
            case EntityTaintedHost.WARN -> ramp(time, 2.0f, 12.0f);
            case EntityTaintedEnderman.STRIKE -> 1.0f;
            case EntityTaintedEnderman.CLOSE -> 1.0f - ramp(time, 8.0f, 18.0f);
            default -> 0.0f;
        };
        for (int s = 0; s < 2; s++) {
            near[s].setPos(s == 0 ? -5.0f : 5.0f, -10.5f, -15.0f);
            openPortal(near[s], shown, age, s);
        }
        float partial = age - entity.tickCount;
        Vector3f spot = toModel(entity, entity.getAim(), partial);
        for (int i = 0; i < REACHING; i++) {
            Vector3f from = new Vector3f(spot.x + (i - 1) * 13.0f, spot.y - (i == 1 ? 33.0f : 19.0f), spot.z - 24.0f);
            far[i].setPos(from.x, from.y, from.z);
            openPortal(far[i], shown, age, i + 2);
            // The claws peep out while it warns, and dart at the victim with each blow.
            float reach = phase == EntityTaintedHost.WARN ? 0.12f * ramp(time, 20.0f, 34.0f)
                    : phase == EntityTaintedEnderman.STRIKE ? 0.3f + 0.75f * jab(time - (i - 1) * 0.7f)
                    : phase == EntityTaintedEnderman.CLOSE ? 0.3f * (1.0f - ramp(time, 0.0f, 8.0f)) : 0.0f;
            Vector3f hand = new Vector3f(from).lerp(new Vector3f(spot.x + (i - 1) * 2.0f, spot.y - 18.0f, spot.z - 2.0f), reach);
            boolean out = reach > 0.02f;
            stretch(reaching[i], from, hand, PIECE, age);
            claws[i].visible = out;
            if (out) {
                span(claws[i], hand, new Vector3f(hand).add(new Vector3f(hand).sub(from).normalize(6.0f)), 6.0f);
                claws[i].zScale = 1.0f;
            }
        }
    }
}
