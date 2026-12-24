package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSlime;

/**
 * The digesting slime: a cube of slime around what it ate, with a ring of teeth in front. The cube itself is a "shell"
 * bone, which the renderer draws last because it is see-through.
 */
public class ModelTaintedSlime extends ModelTaintedHost<EntityTaintedSlime> {
    private static final int TEETH = 14;
    private static final int FEET = 4;

    private final ModelPart cube;
    private final ModelPart shell;
    private final ModelPart mouth;
    private final ModelPart gullet;
    private final ModelPart guts;
    private final ModelPart skull;
    private final ModelPart head;
    private final ModelPart arm;
    private final ModelPart eyes;
    private final ModelPart[][] feet = new ModelPart[FEET][];

    public ModelTaintedSlime() {
        super(createLayer().bakeRoot());
        cube = root.getChild("cube");
        shell = cube.getChild("shell");
        mouth = cube.getChild("mouth");
        gullet = mouth.getChild("gullet");
        guts = cube.getChild("guts");
        skull = cube.getChild("skull");
        head = cube.getChild("head");
        arm = cube.getChild("arm");
        eyes = cube.getChild("eyes");
        for (int i = 0; i < FEET; i++) {
            feet[i] = chain(cube, "foot" + i + "_", 3);
        }
        showShell(false);
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition cube = bone(root, "cube", PartPose.offset(0.0f, 24.0f, 0.0f));
        // The outer cube of the vanilla slime, 8 pixels of texture over 16 of model.
        cube.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0f, -16.0f, -8.0f, 16.0f, 16.0f, 16.0f, CubeDeformation.NONE, 2.0f, 2.0f),
                PartPose.ZERO);

        PartDefinition mouth = bone(cube, "mouth", PartPose.offset(0.0f, -6.6f, -8.0f));
        PartDefinition gullet = bone(mouth, "gullet", PartPose.ZERO);
        flesh(gullet, f().box(Mat.MEAT, -5.0f, -2.6f, -0.1f, 10.0f, 5.2f, 1.6f).box(Mat.MEAT, -3.6f, -4.4f, -0.05f, 7.2f, 8.8f, 1.6f)
                .box(Mat.TAINT, -3.2f, -2.0f, -0.25f, 6.4f, 4.0f, 0.4f).box(Mat.TAINT, -2.0f, -2.8f, -0.2f, 4.0f, 5.6f, 0.4f));
        for (int i = 0; i < TEETH; i++) {
            float a = i * Mth.TWO_PI / TEETH;
            float len = i % 2 == 0 ? 3.0f : 2.4f;
            flesh(bone(mouth, "tooth" + i, PartPose.offsetAndRotation(Mth.sin(a) * 5.6f, -Mth.cos(a) * 4.6f, 0.0f, 0.0f, 0.0f, a)),
                    f().box(Mat.BONE, -0.8f, -0.8f, -0.8f, 1.6f, len - 1.0f, 1.4f).box(Mat.BONE, -0.5f, len - 1.8f, -1.0f, 1.0f, 1.8f, 1.0f));
        }

        flesh(bone(cube, "guts", PartPose.offset(0.0f, -5.0f, 2.4f)), f().box(Mat.MEAT, -4.0f, -2.4f, -2.4f, 7.0f, 4.0f, 5.0f)
                .box(Mat.TAINT, -1.0f, -4.4f, -1.4f, 4.4f, 3.0f, 3.6f).box(Mat.MEAT, 1.6f, 0.0f, -3.4f, 3.0f, 3.0f, 3.6f));
        PartDefinition skull = bone(cube, "skull", PartPose.offsetAndRotation(-3.6f, -11.4f, 2.0f, 0.3f, 0.5f, 0.4f));
        flesh(skull, f().box(Mat.BONE, -2.5f, -2.5f, -2.5f, 5.0f, 4.0f, 5.0f).box(Mat.BONE, -2.0f, 1.7f, -2.4f, 4.0f, 1.0f, 3.6f)
                .box(Mat.TAINT, -1.8f, -0.8f, -2.7f, 1.2f, 1.2f, 0.4f).box(Mat.TAINT, 0.6f, -0.8f, -2.7f, 1.2f, 1.2f, 0.4f));
        PartDefinition head = bone(cube, "head", PartPose.offsetAndRotation(4.0f, -11.6f, 3.0f, -0.4f, 2.6f, 0.3f));
        flesh(head, f().box(Mat.GREEN, -2.5f, -2.5f, -2.5f, 5.0f, 5.0f, 5.0f).box(Mat.TAINT, 0.6f, -2.9f, -1.0f, 2.2f, 2.2f, 3.0f)
                .box(Mat.MEAT, -1.4f, 2.3f, -1.4f, 2.8f, 1.2f, 2.8f));
        glow(head, f().box(Mat.GLOW, -1.6f, -0.4f, -2.7f, 1.0f, 0.8f, 0.4f).box(Mat.GLOW, 0.6f, -0.4f, -2.7f, 1.0f, 0.8f, 0.4f));
        // A bone arm that sticks out of the side.
        PartDefinition arm = bone(cube, "arm", PartPose.offsetAndRotation(-5.0f, -8.0f, 1.0f, 0.2f, 0.0f, 1.2f));
        flesh(arm, f().box(Mat.BONE, -0.7f, 0.0f, -0.7f, 1.4f, 7.0f, 1.4f).box(Mat.BONE, -1.2f, 6.6f, -0.4f, 0.7f, 2.0f, 0.7f).box(Mat.BONE, 0.0f, 6.8f, -0.6f, 0.7f, 2.4f, 0.7f));
        PartDefinition eyes = bone(cube, "eyes", PartPose.offset(0.0f, -13.0f, -5.6f));
        flesh(eyes, f().box(Mat.BONE, 2.4f, -1.4f, -1.4f, 2.8f, 2.8f, 2.8f).box(Mat.BONE, -5.0f, -0.8f, -1.2f, 2.4f, 2.4f, 2.4f));
        glow(eyes, f().box(Mat.GLOW, 3.2f, -0.6f, -1.8f, 1.2f, 1.2f, 0.6f).box(Mat.GLOW, -4.3f, -0.1f, -1.6f, 1.0f, 1.0f, 0.6f));
        for (int i = 0; i < FEET; i++) {
            float x = -6.0f + i * 4.0f;
            chain(cube, "foot" + i + "_", PartPose.offsetAndRotation(x, -1.4f, -7.0f, 1.75f, x * -0.05f, 0.0f), Mat.TAINT, 3, 1.6f, 1.8f, 1.1f, 64, 32);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Only the shell, or everything but the shell. */
    public void showShell(boolean only) {
        shell.visible = only;
        if (only) {
            // The bones stay, but none of their own cubes: SKIN draws nothing in this model.
            show(Pass.SKIN);
        }
    }

    @Override
    protected void animate(EntityTaintedSlime entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float partial = age - entity.tickCount;
        float squish = entity.getSquish(partial) * 0.6f;
        float tremble = 0.0f;
        float full = 0.0f;
        float bite = 0.06f * Mth.sin(age * 0.15f);
        switch (phase) {
            case EntityTaintedHost.WARN -> {
                // It flattens on the floor and trembles, more and more.
                float k = ramp(time, 0.0f, 14.0f);
                squish = -0.45f * k;
                tremble = k * 0.035f * Mth.sin(age * 2.4f) * (0.5f + time / EntityTaintedSlime.WARN_TICKS);
                bite = 0.35f * k;
            }
            case EntityTaintedSlime.LEAP -> {
                squish = 0.3f * Mth.cos(time / EntityTaintedSlime.LEAP_TICKS * Mth.PI);
                bite = 0.6f;
            }
            case EntityTaintedSlime.DIGEST -> {
                full = ramp(time, 0.0f, 4.0f);
                squish = -0.4f * (1.0f - ramp(time, 0.0f, 7.0f)) + 0.1f * Mth.sin(time * Mth.TWO_PI / EntityTaintedSlime.BITE_EVERY);
                tremble = 0.02f * Mth.sin(age * 1.7f);
                bite = -0.35f;
            }
            case EntityTaintedSlime.SPIT -> {
                float k = 1.0f - ramp(time, 5.0f, 14.0f);
                squish = 0.35f * k * Mth.cos(time * 0.7f);
                bite = 0.75f * k;
            }
            case EntityTaintedSlime.STAGGER -> {
                squish = -0.3f + 0.12f * Mth.sin(age * 0.5f);
                bite = 0.2f;
            }
            default -> {
            }
        }
        if (attackTime > 0.0f) {
            bite = 0.6f * Mth.sin(attackTime * Mth.PI);
        }
        float wide = 1.0f / (squish * 0.5f + 1.0f);
        cube.xScale = wide + tremble;
        cube.zScale = wide - tremble;
        cube.yScale = 1.0f / wide;

        mouth.xScale = 1.0f + 0.35f * bite;
        mouth.yScale = 1.0f + 0.35f * bite;
        for (int i = 0; i < TEETH; i++) {
            mouth.getChild("tooth" + i).xRot = 0.25f * bite + 0.06f * Mth.sin(age * 0.3f + i * 1.9f);
        }
        gullet.zRot = 0.05f * Mth.sin(age * 0.2f);
        // What floats inside turns slowly, and moves to the corners to make room for the next one.
        float t = age * 0.05f;
        guts.y += 0.5f * Mth.sin(t * 1.3f);
        guts.z += 1.6f * full;
        guts.xScale = guts.yScale = guts.zScale = 1.0f - 0.4f * full + 0.04f * Mth.sin(age * 0.25f);
        skull.y += 0.7f * Mth.sin(t);
        skull.x -= 1.4f * full;
        skull.z += 1.6f * full;
        skull.yRot += 0.4f * Mth.sin(t * 0.7f);
        head.y += 0.7f * Mth.sin(t + 2.0f);
        head.x += 1.2f * full;
        head.z += 1.2f * full;
        head.zRot += 0.3f * Mth.sin(t * 0.9f);
        arm.zRot += 0.15f * Mth.sin(t * 1.6f);
        eyes.y += 0.3f * Mth.sin(t * 1.7f);
        eyes.yRot = headYaw * 0.15f;
        for (int i = 0; i < FEET; i++) {
            wave(feet[i], 0.9f, 0.05f, 0.14f, age * 0.2f + i * 1.5f);
        }
    }
}
