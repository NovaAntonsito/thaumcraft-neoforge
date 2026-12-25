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
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCultist;

/** The devout cultist: a throat with teeth under the hood, and an eye in the chest that shoots the beam. */
public class ModelTaintedCultist extends ModelTaintedHost<EntityTaintedCultist> {
    private static final int TONGUE = 6;
    private static final int BACK = 5;
    private static final int ROUND = 10;
    private static final float BEAM = 16.0f;

    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart eye;
    private final ModelPart[] tongue;
    private final ModelPart[][] back = new ModelPart[3][];
    private final ModelPart core;
    private final ModelPart shell;
    private final ModelPart twist;

    public ModelTaintedCultist() {
        super(createLayer().bakeRoot());
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        leftArm = body.getChild("left_arm");
        eye = body.getChild("eye");
        tongue = chain(head, "tongue", TONGUE);
        for (int i = 0; i < back.length; i++) {
            back[i] = chain(body, "back" + i + "_", BACK);
        }
        core = root.getChild("core");
        shell = root.getChild("shell");
        twist = shell.getChild("twist");
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition leg = bone(root, "right_leg", PartPose.offset(-1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        leg = bone(root, "left_leg", PartPose.offset(1.9f, 12.0f, 0.0f));
        skin(leg, CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        flesh(leg, f().box(Mat.TAINT, 0.2f, 3.0f, -2.5f, 2.2f, 4.0f, 2.0f));

        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 12.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(16, 16).addBox(-4.0f, -12.0f, -2.0f, 8.0f, 12.0f, 4.0f));
        Flesh chest = f().box(Mat.MEAT, -2.8f, -10.0f, -2.6f, 5.6f, 6.4f, 1.0f).box(Mat.TAINT, 2.0f, -5.0f, -2.5f, 2.4f, 3.0f, 1.0f).box(Mat.TAINT, -3.4f, -5.0f, 1.6f, 6.4f, 3.4f, 1.0f);
        for (int s = -1; s <= 1; s += 2) {
            // Lids of teeth.
            chest.box(Mat.BONE, s * 2.6f - 0.5f, -9.4f, -3.4f, 1.0f, 1.0f, 1.2f).box(Mat.BONE, s * 3.0f - 0.5f, -7.4f, -3.4f, 1.0f, 1.0f, 1.2f).box(Mat.BONE, s * 2.6f - 0.5f, -5.4f, -3.4f, 1.0f, 1.0f, 1.2f)
                    .box(Mat.BONE, s * 1.0f - 0.5f, -10.6f, -3.4f, 1.0f, 1.4f, 1.0f).box(Mat.BONE, s * 1.0f - 0.5f, -4.4f, -3.4f, 1.0f, 1.4f, 1.0f);
        }
        flesh(body, chest);
        PartDefinition eye = bone(body, "eye", PartPose.offset(0.0f, -7.0f, -2.4f));
        flesh(eye, f().box(Mat.BONE, -1.8f, -1.8f, -1.2f, 3.6f, 3.6f, 1.6f).box(Mat.TAINT, -0.5f, -0.5f, -1.7f, 1.0f, 1.0f, 0.4f));
        glow(eye, f().box(Mat.GLOW, -1.1f, -1.1f, -1.5f, 2.2f, 2.2f, 0.4f));

        // The face is gone: rings of teeth around a throat.
        PartDefinition head = bone(body, "head", PartPose.offset(0.0f, -12.0f, 0.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f));
        flesh(head, f().box(Mat.MEAT, -3.2f, -7.2f, -4.4f, 6.4f, 6.4f, 0.8f).box(Mat.TAINT, -4.3f, -8.3f, -1.0f, 2.4f, 4.0f, 3.0f).box(Mat.TAINT, -1.6f, -5.6f, -4.7f, 3.2f, 3.2f, 0.6f));
        for (int i = 0; i < ROUND; i++) {
            PartDefinition tooth = bone(head, "tooth" + i, PartPose.offsetAndRotation(0.0f, -4.0f, -4.4f, 0.0f, 0.0f, i * Mth.TWO_PI / ROUND));
            flesh(tooth, f().box(Mat.BONE, -0.5f, -3.4f, -1.0f, 1.0f, i % 2 == 0 ? 2.0f : 1.4f, 1.0f));
        }
        chain(head, "tongue", PartPose.offset(0.0f, -4.0f, -3.8f), Mat.MEAT, TONGUE, 3.0f, 2.0f, 1.1f, 64, 32);

        PartDefinition arm = bone(body, "right_arm", PartPose.offset(-5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f));
        arm = bone(body, "left_arm", PartPose.offset(5.0f, -10.0f, 0.0f));
        skin(arm, CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0f, -2.0f, -2.0f, 4.0f, 8.0f, 4.0f));
        flesh(arm, f().box(Mat.TAINT, -1.2f, 3.0f, -2.2f, 4.4f, 3.4f, 4.4f).box(Mat.BONE, -0.8f, 6.0f, -1.6f, 1.4f, 7.6f, 1.4f).box(Mat.BONE, 0.9f, 6.0f, -0.4f, 1.4f, 6.4f, 1.4f)
                .box(Mat.BONE, 2.0f, 6.0f, 0.9f, 1.2f, 5.0f, 1.2f));
        for (int i = 0; i < 3; i++) {
            chain(body, "back" + i + "_", PartPose.offset(-2.4f + i * 2.4f, -4.0f, 1.8f), i == 1 ? Mat.TAINT : Mat.MEAT, BACK, 3.4f, 1.8f, 0.9f, 64, 32);
        }

        // Crimson bars around a white core. In the glow set everything shines.
        glow(bone(root, "core", PartPose.ZERO), f().box(Mat.GLOW, -1.2f, -1.2f, 0.0f, 2.4f, 2.4f, BEAM));
        Flesh bars = f();
        for (int s = -1; s <= 1; s += 2) {
            bars.box(Mat.MEAT, s * 2.0f - 0.7f, -0.7f, 0.0f, 1.4f, 1.4f, BEAM).box(Mat.MEAT, -0.7f, s * 2.0f - 0.7f, 0.0f, 1.4f, 1.4f, BEAM);
        }
        glow(bone(bone(root, "shell", PartPose.ZERO), "twist", PartPose.ZERO), bars);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedCultist entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.1f);
        rightLeg.xRot = Mth.cos(swing * 0.6662f) * 1.3f * swingAmount;
        leftLeg.xRot = Mth.cos(swing * 0.6662f + Mth.PI) * 1.3f * swingAmount;
        head.yRot = headYaw;
        head.xRot = headPitch + 0.1f;
        rightArm.xRot = -0.45f + 0.05f * breath + Mth.cos(swing * 0.6662f + Mth.PI) * 0.5f * swingAmount;
        leftArm.xRot = -0.25f - 0.05f * breath + Mth.cos(swing * 0.6662f) * 0.5f * swingAmount;
        rightArm.zRot = 0.12f;
        leftArm.zRot = -0.12f;
        if (attackTime > 0.0f) {
            leftArm.xRot -= 1.9f * Mth.sin(attackTime * Mth.PI);
        }

        // Afloat, with the arms spread like a cross.
        float cross = switch (phase) {
            case EntityTaintedHost.WARN -> ramp(time, 0.0f, 14.0f);
            case EntityTaintedCultist.BEAM -> 1.0f;
            case EntityTaintedCultist.FADE -> 1.0f - ramp(time, 6.0f, 22.0f);
            default -> 0.0f;
        };
        boolean beam = phase == EntityTaintedCultist.BEAM;
        float lift = 3.4f * cross + 0.5f * cross * Mth.sin(age * 0.25f);
        body.y -= lift;
        rightLeg.y -= lift;
        leftLeg.y -= lift;
        rightLeg.xRot += 0.18f * cross;
        leftLeg.xRot += 0.3f * cross;
        body.xRot = 0.02f * breath - 0.1f * cross + (beam ? 0.02f * Mth.sin(age * 3.0f) : 0.0f);
        head.xRot = Mth.lerp(cross, head.xRot, -0.45f);
        rightArm.xRot = Mth.lerp(cross, rightArm.xRot, -0.2f);
        leftArm.xRot = Mth.lerp(cross, leftArm.xRot, -0.2f);
        rightArm.zRot = Mth.lerp(cross, 0.12f, 1.45f);
        leftArm.zRot = Mth.lerp(cross, -0.12f, -1.45f);
        float glare = 1.0f + 0.25f * open + (phase == EntityTaintedHost.WARN ? 0.12f * open * Mth.sin(age * 1.6f) : 0.0f);
        eye.xScale = eye.yScale = glare;
        tongue[0].xRot = 1.45f;
        wave(tongue, Math.max(0.35f, open), -0.12f, 0.16f, age * 0.25f);
        for (int i = 0; i < back.length; i++) {
            back[i][0].xRot = -0.9f;
            back[i][0].zRot = (i - 1) * 0.9f;
            wave(back[i], 0.55f + 0.45f * open, 0.2f, 0.13f, age * 0.17f + i * 2.0f);
        }

        core.visible = beam;
        shell.visible = beam;
        if (beam) {
            Vector3f from = new Vector3f(0.0f, 24.0f - (float) EntityTaintedCultist.EYE * 16.0f, -4.0f);
            Vector3f to = toModel(entity, entity.getAim(), age - entity.tickCount);
            span(core, from, to, BEAM);
            span(shell, from, to, BEAM);
            // It bursts out wide and thins at the end.
            float wide = time < 2.0f ? 1.4f : 1.0f + 0.12f * Mth.sin(age * 2.6f) - 0.8f * ramp(time, 21.0f, 26.0f);
            core.xScale = core.yScale = wide;
            shell.xScale = shell.yScale = wide;
            // Around the beam itself, which is already aimed.
            twist.zRot = age * 0.5f;
        }
    }
}
