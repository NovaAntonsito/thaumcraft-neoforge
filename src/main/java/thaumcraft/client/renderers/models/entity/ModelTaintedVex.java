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
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVex;

/** The larva vex: the whole head is a bite, the spine hangs out behind, and the wings are fingers of bone. */
public class ModelTaintedVex extends ModelTaintedHost<EntityTaintedVex> {
    private static final int TAIL = 6;

    private final ModelPart whole;
    private final ModelPart turning;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart body;
    private final ModelPart[] arms = new ModelPart[2];
    private final ModelPart[][] wings = new ModelPart[2][];
    private final ModelPart[] tail;

    public ModelTaintedVex() {
        super(createLayer().bakeRoot());
        whole = root.getChild("whole");
        turning = whole.getChild("turning");
        head = turning.getChild("head");
        jaw = turning.getChild("jaw");
        body = turning.getChild("body");
        tail = chain(body, "tail", TAIL);
        for (int s = 0; s < 2; s++) {
            arms[s] = body.getChild("arm" + s);
            wings[s] = chain(body, "wing" + s + "_", 3);
        }
    }

    private static Flesh f() {
        return new Flesh(32, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition whole = bone(root, "whole", PartPose.offset(0.0f, 17.0f, 0.0f));
        PartDefinition turning = bone(whole, "turning", PartPose.ZERO);
        PartDefinition head = bone(turning, "head", PartPose.offset(0.0f, -1.6f, 2.0f));
        skin(head, CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -3.0f, -4.5f, 5.0f, 3.0f, 5.0f));
        Flesh bite = f().box(Mat.MEAT, -2.2f, -0.3f, -4.2f, 4.4f, 0.6f, 4.4f).box(Mat.BONE, -2.4f, -4.0f, -5.1f, 1.8f, 1.8f, 1.4f)
                .box(Mat.BONE, 0.7f, -4.3f, -5.1f, 1.6f, 1.6f, 1.4f).box(Mat.BONE, -0.6f, -5.0f, -4.9f, 1.2f, 1.2f, 1.2f).box(Mat.TAINT, 0.6f, -3.3f, -1.0f, 2.2f, 2.0f, 1.8f);
        for (int i = 0; i < 4; i++) {
            bite.box(Mat.BONE, -2.4f + i * 1.35f, 0.0f, -4.9f, 0.8f, i % 2 == 0 ? 1.8f : 1.3f, 0.8f);
        }
        flesh(head, bite);
        glow(head, f().box(Mat.GLOW, -1.9f, -3.5f, -5.3f, 0.8f, 0.8f, 0.4f).box(Mat.GLOW, 1.1f, -3.9f, -5.3f, 0.8f, 0.8f, 0.4f).box(Mat.GLOW, -0.3f, -4.7f, -5.1f, 0.6f, 0.6f, 0.4f));
        PartDefinition jaw = bone(turning, "jaw", PartPose.offset(0.0f, -1.4f, 2.0f));
        skin(jaw, CubeListBuilder.create().texOffs(0, 3).addBox(-2.5f, 0.0f, -4.5f, 5.0f, 2.0f, 5.0f));
        flesh(jaw, f().box(Mat.MEAT, -2.2f, -0.3f, -4.2f, 4.4f, 0.6f, 4.4f).box(Mat.BONE, -1.8f, -1.3f, -4.9f, 0.8f, 1.5f, 0.8f).box(Mat.BONE, 0.0f, -1.6f, -4.9f, 0.8f, 1.8f, 0.8f)
                .box(Mat.BONE, 1.4f, -1.2f, -4.9f, 0.8f, 1.4f, 0.8f));

        PartDefinition body = bone(turning, "body", PartPose.offset(0.0f, 0.6f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 10).addBox(-1.5f, 0.0f, -1.0f, 3.0f, 4.0f, 2.0f));
        flesh(body, f().box(Mat.MEAT, -1.1f, 0.6f, -1.3f, 2.2f, 3.4f, 1.0f).box(Mat.BONE, -2.0f, 1.0f, -1.7f, 1.6f, 0.6f, 0.8f).box(Mat.BONE, 0.4f, 1.0f, -1.7f, 1.6f, 0.6f, 0.8f)
                .box(Mat.BONE, -1.8f, 2.4f, -1.7f, 1.4f, 0.6f, 0.8f).box(Mat.BONE, 0.4f, 2.4f, -1.7f, 1.4f, 0.6f, 0.8f));
        // It grows upwards, so it is turned over.
        chain(body, "tail", PartPose.offsetAndRotation(0.0f, 3.6f, 0.2f, Mth.PI, 0.0f, 0.0f), Mat.MEAT, TAIL, 1.7f, 1.7f, 0.8f, 32, 32);
        for (int s = 0; s < 2; s++) {
            PartDefinition arm = bone(body, "arm" + s, PartPose.offset(s == 0 ? -1.75f : 1.75f, 0.25f, 0.0f));
            skin(arm, CubeListBuilder.create().texOffs(23, s == 0 ? 0 : 6).addBox(s == 0 ? -1.25f : -0.75f, -0.5f, -1.0f, 2.0f, 3.0f, 2.0f, new CubeDeformation(-0.1f)));
            flesh(arm, f().box(Mat.BONE, s == 0 ? -0.9f : 0.1f, 2.2f, -0.6f, 0.8f, 2.4f, 0.8f));
            limb(body, "wing" + s + "_", PartPose.offset(s == 0 ? -0.6f : 0.6f, 0.6f, 1.0f), new Mat[] { Mat.BONE, Mat.PINK, Mat.BONE }, new float[] { 4.0f, 4.0f, 3.0f }, 1.0f, 0.6f, 32, 32);
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    protected void animate(EntityTaintedVex entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.18f);
        // Leaning ahead, head first, and spinning around itself.
        float lean = 0.12f;
        float spin = 0.0f;
        switch (phase) {
            case EntityTaintedHost.WARN, EntityTaintedVex.TURN -> {
                float k = ramp(time, 0.0f, entity.getWarnTicks() - 6.0f);
                lean = Mth.lerp(k, 0.12f, 1.4f);
                // It winds up: faster and faster.
                spin = time * time * 0.02f;
                whole.z = 4.0f * k;
            }
            case EntityTaintedVex.DRILL, EntityTaintedVex.RETURN -> {
                lean = 1.45f;
                spin = 16.0f + time * 1.6f;
            }
            case EntityTaintedVex.STAGGER -> {
                lean = Mth.lerp(ramp(time, 0.0f, 6.0f), 1.4f, 0.0f);
                whole.zRot = 0.35f * Mth.sin(age * 0.5f);
                head.zRot = 0.2f * Mth.sin(age * 0.5f + 1.0f);
            }
            default -> {
                whole.zRot = 0.08f * Mth.sin(age * 0.11f);
                whole.y += 0.6f * breath;
                turning.yRot = headYaw * 0.6f;
                lean += headPitch * 0.4f;
            }
        }
        whole.xRot = lean;
        turning.yRot += spin;
        float bite = Math.max(open, attackTime > 0.0f ? Mth.sin(attackTime * Mth.PI) : 0.0f);
        head.xRot = -0.06f - 0.05f * breath - 0.7f * bite;
        jaw.xRot = 0.06f + 0.05f * breath + 0.6f * bite;
        boolean curled = phase == EntityTaintedHost.WARN || phase == EntityTaintedVex.TURN;
        boolean drilling = phase == EntityTaintedVex.DRILL || phase == EntityTaintedVex.RETURN;
        for (int i = 0; i < TAIL; i++) {
            float straight = drilling ? 0.2f : 1.0f;
            tail[i].xRot += curled ? 0.42f * ramp(time, 0.0f, 14.0f) : straight * ((i == 0 ? -0.35f : -0.1f) + 0.16f * Mth.sin(age * 0.3f - i * 0.8f));
        }
        for (int s = 0; s < 2; s++) {
            float q = s == 0 ? -1.0f : 1.0f;
            arms[s].xRot = -0.5f + 0.1f * breath * q - 0.9f * bite;
            arms[s].zRot = -q * 0.3f;
            float flap = 0.45f * Mth.sin(age * 1.5f);
            float folded = curled || drilling ? 1.0f : 0.0f;
            // The limb grows along x: to its side and a little back.
            wings[s][0].yRot = s == 0 ? Mth.PI + 0.55f + 0.5f * folded : -0.55f - 0.5f * folded;
            wings[s][0].zRot = Mth.lerp(folded, q * (-0.45f + flap), 0.9f * q);
            wings[s][1].zRot = 0.5f - 0.3f * flap;
            wings[s][2].zRot = 0.5f;
        }
    }
}
