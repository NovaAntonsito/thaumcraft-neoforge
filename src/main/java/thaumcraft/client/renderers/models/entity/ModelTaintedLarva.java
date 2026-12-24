package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedLarva;

/** A larva of the cluster: three segments of an endermite with a toothed mouth and six legs. It stands up to cling. */
public class ModelTaintedLarva extends ModelTaintedHost<EntityTaintedLarva> {
    private static final int LEGS = 3;

    private final ModelPart body;
    private final ModelPart face;
    private final ModelPart tail;

    public ModelTaintedLarva() {
        super(createLayer().bakeRoot());
        body = root.getChild("body");
        face = body.getChild("face");
        tail = body.getChild("tail");
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = bone(root, "body", PartPose.offset(0.0f, 24.0f, 0.0f));
        skin(body, CubeListBuilder.create().texOffs(0, 5).addBox(-2.0f, -3.4f, -1.5f, 4.0f, 3.0f, 3.0f));
        flesh(body, f().box(Mat.MEAT, -1.4f, -3.7f, -1.0f, 2.8f, 0.6f, 2.2f).box(Mat.TAINT, 0.8f, -3.0f, 0.2f, 1.6f, 1.6f, 1.6f));
        PartDefinition face = bone(body, "face", PartPose.offset(0.0f, -1.8f, -1.5f));
        skin(face, CubeListBuilder.create().texOffs(0, 0).addBox(-2.0f, -1.3f, -2.0f, 4.0f, 3.0f, 2.0f));
        flesh(face, f().box(Mat.BONE, -1.6f, 0.8f, -2.7f, 0.7f, 0.7f, 1.0f).box(Mat.BONE, -0.35f, 1.0f, -2.9f, 0.7f, 0.7f, 1.2f).box(Mat.BONE, 0.9f, 0.8f, -2.7f, 0.7f, 0.7f, 1.0f));
        glow(face, f().box(Mat.GLOW, -0.6f, -0.9f, -2.3f, 1.2f, 1.2f, 0.6f));
        skin(bone(body, "tail", PartPose.offset(0.0f, 0.0f, 1.5f)), CubeListBuilder.create().texOffs(0, 14).addBox(-1.5f, -3.0f, 0.0f, 3.0f, 3.0f, 1.0f));
        for (int i = 0; i < LEGS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                PartDefinition up = bone(body, "leg" + i + (s < 0 ? "r" : "l"), PartPose.offset(s * 1.7f, -1.3f, -1.1f + i * 1.1f));
                flesh(up, f().box(Mat.MEAT, s < 0 ? -1.8f : 0.0f, -0.3f, -0.3f, 1.8f, 0.6f, 0.6f));
                PartDefinition low = bone(up, "low", PartPose.offset(s * 1.6f, 0.0f, 0.0f));
                flesh(low, f().box(Mat.BONE, -0.25f, -0.2f, -0.25f, 0.5f, 2.0f, 0.5f));
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedLarva entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        boolean clinging = phase == EntityTaintedLarva.CLING;
        boolean flying = !clinging && !entity.onGround();
        float amount = Math.min(1.0f, swingAmount * 2.0f);
        // Each one moves at its own pace.
        float t = age + entity.getId() * 3.0f;
        body.zRot = clinging ? 0.12f * Mth.sin(t * 0.9f) : 0.12f * Mth.sin(swing * 2.0f) * amount;
        body.y -= clinging ? 0.0f : 0.5f * Math.abs(Mth.sin(swing * 2.0f)) * amount;
        tail.yRot = 0.3f * Mth.sin(t * 0.7f);
        if (clinging) {
            body.xRot = -1.35f;
            face.xRot = 0.5f + 0.45f * Mth.sin(t * 0.52f);
        } else if (flying) {
            body.xRot = -0.5f;
            face.xRot = -0.3f;
        }
        for (int i = 0; i < LEGS; i++) {
            for (int s = -1; s <= 1; s += 2) {
                ModelPart up = body.getChild("leg" + i + (s < 0 ? "r" : "l"));
                float step = (flying ? t * 1.2f : swing * 2.4f) + i * 1.9f + (s < 0 ? 0.0f : Mth.PI);
                float lift = flying ? 0.6f : amount * 0.5f;
                up.zRot = -s * (0.4f + lift * Math.max(0.0f, Mth.sin(step)));
                up.yRot = Mth.cos(step) * lift;
                up.getChild("low").zRot = s * (clinging ? 0.7f : 0.25f);
            }
        }
    }
}
