package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPhantom;

/** The flayed phantom: bone fingers under the membrane of the wings, a split jaw, and a belly that opens into ribs. */
public class ModelTaintedPhantom extends ModelTaintedHost<EntityTaintedPhantom> {
    private static final int RIBS = 4;
    private static final int GUTS = 3;
    /** How high over the feet the body floats, in model units from the floor. */
    private static final float HEIGHT = 13.0f;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tailBase;
    private final ModelPart tailTip;
    private final ModelPart[] wingBase = new ModelPart[2];
    private final ModelPart[] wingTip = new ModelPart[2];
    private final ModelPart[][][] ribs = new ModelPart[2][RIBS][];
    private final ModelPart[][] guts = new ModelPart[GUTS][];

    public ModelTaintedPhantom() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        tailBase = body.getChild("tail_base");
        tailTip = tailBase.getChild("tail_tip");
        for (int s = 0; s < 2; s++) {
            wingBase[s] = body.getChild("wing_base" + s);
            wingTip[s] = wingBase[s].getChild("wing_tip" + s);
            for (int i = 0; i < RIBS; i++) {
                ribs[s][i] = chain(body, "rib" + s + i + "_", 3);
            }
        }
        for (int i = 0; i < GUTS; i++) {
            guts[i] = chain(body, "gut" + i + "_", 4);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 64);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = bone(root, "body", PartPose.offset(0.5f, 24.0f - HEIGHT, 3.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 8).addBox(-3.0f, -2.0f, -8.0f, 5.0f, 3.0f, 9.0f));
        flesh(body, f().box(Mat.MEAT, -2.6f, 0.4f, -7.4f, 4.2f, 1.4f, 7.8f).box(Mat.TAINT, -1.8f, 1.2f, -5.4f, 2.6f, 1.8f, 4.0f)
                .box(Mat.BONE, -1.0f, -2.6f, -7.0f, 1.0f, 1.0f, 7.6f));
        glow(body, f().box(Mat.GLOW, -1.2f, 2.6f, -4.4f, 1.4f, 0.8f, 1.4f));

        PartDefinition tail = bone(body, "tail_base", PartPose.offset(0.0f, -2.0f, 1.0f));
        skin(tail, CubeListBuilder.create().texOffs(3, 20).addBox(-2.0f, 0.0f, 0.0f, 3.0f, 2.0f, 6.0f));
        flesh(tail, f().box(Mat.TAINT, -2.4f, -0.4f, 2.0f, 2.0f, 1.6f, 2.4f));
        tail = bone(tail, "tail_tip", PartPose.offset(0.0f, 0.5f, 6.0f));
        skin(tail, CubeListBuilder.create().texOffs(4, 29).addBox(-1.0f, 0.0f, 0.0f, 1.0f, 1.0f, 6.0f));
        flesh(tail, f().box(Mat.MEAT, -1.8f, -0.1f, 5.4f, 1.0f, 1.0f, 5.0f).box(Mat.MEAT, 0.0f, 0.2f, 5.2f, 1.0f, 1.0f, 4.0f)
                .box(Mat.BONE, -1.6f, 0.1f, 10.2f, 0.6f, 0.6f, 1.6f).box(Mat.BONE, 0.2f, 0.4f, 9.0f, 0.6f, 0.6f, 1.6f));

        // The head is cut at the teeth: the jaw is the last row of the vanilla one.
        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, 1.0f, -7.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -2.0f, -5.0f, 7.0f, 2.0f, 5.0f));
        PartDefinition jaw = bone(head, "jaw", PartPose.offset(0.0f, 0.0f, 0.0f));
        skin(jaw, CubeListBuilder.create().texOffs(0, 2).addBox(-4.0f, 0.0f, -5.0f, 7.0f, 1.0f, 5.0f));
        Flesh upper = f().box(Mat.MEAT, -3.7f, -0.2f, -4.7f, 6.4f, 0.4f, 4.6f).box(Mat.BONE, -4.4f, -3.2f, -4.6f, 2.4f, 2.4f, 2.4f)
                .box(Mat.BONE, 1.0f, -3.4f, -4.6f, 2.6f, 2.6f, 2.6f).box(Mat.BONE, -1.4f, -3.4f, -3.4f, 1.8f, 1.8f, 1.8f);
        Flesh lower = f().box(Mat.MEAT, -3.7f, -0.2f, -4.7f, 6.4f, 0.5f, 4.6f);
        for (int i = 0; i < 4; i++) {
            upper.box(Mat.BONE, -3.8f + i * 1.8f, -0.2f, -5.4f, 0.9f, 1.8f, 0.9f);
            lower.box(Mat.BONE, -2.9f + i * 1.7f, -1.6f, -5.3f, 0.9f, 1.8f, 0.9f);
        }
        flesh(head, upper);
        flesh(jaw, lower);
        glow(head, f().box(Mat.GLOW, -3.8f, -2.6f, -4.9f, 1.2f, 1.2f, 0.6f).box(Mat.GLOW, 1.7f, -2.7f, -4.9f, 1.2f, 1.2f, 0.6f)
                .box(Mat.GLOW, -1.0f, -3.0f, -3.7f, 1.0f, 1.0f, 0.6f));

        for (int s = 0; s < 2; s++) {
            boolean left = s == 0;
            PartDefinition base = bone(body, "wing_base" + s, PartPose.offset(left ? 2.0f : -3.0f, -2.0f, -8.0f));
            skin(base, left ? CubeListBuilder.create().texOffs(23, 12).addBox(0.0f, 0.0f, 0.0f, 6.0f, 2.0f, 9.0f)
                    : CubeListBuilder.create().texOffs(23, 12).mirror().addBox(-6.0f, 0.0f, 0.0f, 6.0f, 2.0f, 9.0f));
            float x = left ? 0.0f : -6.0f;
            flesh(base, f().box(Mat.BONE, x, -0.5f, -0.5f, 6.0f, 1.4f, 1.4f).box(Mat.TAINT, x + 1.5f, -0.4f, 4.0f, 3.0f, 1.4f, 3.4f)
                    .box(Mat.BONE, x + 1.0f, 0.0f, -1.6f, 0.9f, 0.9f, 1.4f).box(Mat.BONE, x + 4.0f, 0.0f, -1.6f, 0.9f, 0.9f, 1.4f));
            PartDefinition tip = bone(base, "wing_tip" + s, PartPose.offset(left ? 6.0f : -6.0f, 0.0f, 0.0f));
            skin(tip, left ? CubeListBuilder.create().texOffs(16, 24).addBox(0.0f, 0.0f, 0.0f, 13.0f, 1.0f, 9.0f)
                    : CubeListBuilder.create().texOffs(16, 24).mirror().addBox(-13.0f, 0.0f, 0.0f, 13.0f, 1.0f, 9.0f));
            Flesh fingers = f().box(Mat.TAINT, left ? 2.0f : -5.0f, -0.4f, 3.0f, 3.0f, 1.6f, 4.0f).box(Mat.MEAT, left ? 7.0f : -10.0f, -0.4f, 1.6f, 3.0f, 1.6f, 2.0f);
            for (int i = 0; i < 3; i++) {
                float length = 17.0f - i * 1.6f;
                fingers.box(Mat.BONE, left ? 0.0f : -length + 3.5f, -0.6f, -0.4f + i * 3.7f, length - 3.5f, 1.4f, 1.3f);
                fingers.box(Mat.BONE, left ? length - 3.6f : -length, -0.3f, -0.2f + i * 3.7f, 3.6f, 0.9f, 0.9f);
            }
            for (int i = 0; i < 3; i++) {
                fingers.box(Mat.BONE, (left ? 2.0f : -3.0f) + (left ? 1 : -1) * i * 4.0f, -0.2f, -1.6f, 0.9f, 0.9f, 1.4f);
            }
            flesh(tip, fingers);
            for (int i = 0; i < RIBS; i++) {
                limb(body, "rib" + s + i + "_", PartPose.offsetAndRotation(left ? 0.8f : -1.8f, 0.8f, -6.4f + i * 2.1f, 0.0f, left ? 0.0f : Mth.PI, 0.0f),
                        new Mat[] { Mat.BONE, Mat.BONE, Mat.BONE }, new float[] { 4.6f, 5.6f, 4.0f }, 1.5f, 0.9f, 64, 64);
            }
        }
        for (int i = 0; i < GUTS; i++) {
            chain(body, "gut" + i + "_", PartPose.offsetAndRotation(-1.4f + i * 0.9f, 1.4f, -5.0f + i * 1.6f, Mth.PI, 0.0f, 0.0f), i == 1 ? Mat.TAINT : Mat.MEAT, 4,
                    2.0f, 1.5f, 0.8f, 64, 64);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void animate(EntityTaintedPhantom entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float beat = 0.13f;
        float width = 0.28f;
        float lift = 0.0f;
        float flutter = 0.0f;
        body.xRot = -0.1f + headPitch;
        jaw.xRot = 0.15f + 0.08f * Mth.sin(age * 0.11f);
        head.xRot = 0.2f - headPitch * 0.4f;
        float r0 = 0.45f;
        float r1 = 1.05f;
        float r2 = 0.95f;
        float squeeze = 0.05f * Mth.sin(age * 0.11f);
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // It rears in the air with the wings wide and shrieks.
                float k = ramp(time, 0.0f, 10.0f);
                body.xRot = -0.1f - 0.45f * k;
                lift = -0.35f * k;
                width = 0.12f;
                beat = 0.5f;
                jaw.xRot = 0.15f + 0.9f * k + 0.05f * Mth.sin(age * 2.2f);
                head.xRot = 0.35f * k;
                flutter = 0.05f * k * Mth.sin(age * 1.9f);
            }
            case EntityTaintedPhantom.DIVE -> {
                float k = ramp(time, 0.0f, 3.0f);
                float end = ramp(time, 5.0f, 8.0f);
                body.xRot = Mth.lerp(end, 0.75f * k, -0.35f);
                lift = 0.45f * k - 0.9f * end;
                width = 0.0f;
                jaw.xRot = 1.0f;
            }
            case EntityTaintedPhantom.CAGE -> {
                body.xRot = -0.1f;
                beat = 0.85f;
                width = 0.5f;
                jaw.xRot = 0.3f + 0.25f * Mth.sin(age * 0.7f);
                // Shut around whoever is inside, tighter with each crush.
                float crush = 0.18f * Math.max(0.0f, Mth.sin((time - 5.0f) / 9.0f * Mth.TWO_PI));
                r0 = 0.0f;
                r1 = 1.25f + crush;
                r2 = 0.75f + crush;
                squeeze = 0.0f;
            }
            case EntityTaintedPhantom.DROP -> {
                beat = 0.6f;
                width = 0.35f;
            }
            case EntityTaintedPhantom.STAGGER -> {
                // On its belly, beating the floor.
                body.y += 6.0f * ramp(time, 0.0f, 4.0f);
                body.zRot = 0.12f * Mth.sin(age * 0.5f);
                width = 0.16f;
                beat = 0.9f;
                lift = 0.1f;
                jaw.xRot = 0.5f;
                r0 = -0.25f;
                r1 = 0.3f;
                r2 = 0.4f;
            }
            default -> {
                if (attackTime > 0.0f) {
                    jaw.xRot += 0.9f * Mth.sin(attackTime * Mth.PI);
                }
            }
        }
        if (phase != EntityTaintedPhantom.STAGGER && phase != EntityTaintedPhantom.CAGE) {
            float k = Mth.clamp(open, 0.0f, 1.2f);
            r0 = Mth.lerp(k, r0, 0.0f);
            r1 = Mth.lerp(k, r1, 0.35f);
            r2 = Mth.lerp(k, r2, 0.3f);
        }
        float t = age * beat + entity.getId() * 3;
        for (int s = 0; s < 2; s++) {
            float side = s == 0 ? 1.0f : -1.0f;
            wingBase[s].zRot = side * (lift + width * Mth.cos(t) + flutter);
            wingTip[s].zRot = side * (lift * 0.7f + width * 1.2f * Mth.cos(t - 0.7f) + flutter);
            if (phase == EntityTaintedPhantom.DIVE) {
                wingBase[s].yRot = -side * 0.5f;
                wingTip[s].yRot = -side * 0.4f;
            }
            for (int i = 0; i < RIBS; i++) {
                ModelPart[] rib = ribs[s][i];
                rib[0].zRot = r0 + squeeze + 0.03f * Mth.sin(age * 0.3f + i);
                rib[1].zRot = r1;
                rib[2].zRot = r2;
            }
        }
        tailBase.xRot = -0.09f - 0.09f * Mth.cos(t * 2.0f);
        tailTip.xRot = -0.09f - 0.09f * Mth.cos(t * 2.0f - 0.6f);
        for (int i = 0; i < GUTS; i++) {
            wave(guts[i], phase == EntityTaintedPhantom.CAGE ? 0.0f : 0.45f + 0.5f * Mth.clamp(open, 0.0f, 1.0f), 0.06f, 0.17f, age * 0.25f + i * 2.0f);
        }
    }
}
