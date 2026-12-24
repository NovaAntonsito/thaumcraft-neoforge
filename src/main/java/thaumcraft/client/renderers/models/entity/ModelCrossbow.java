package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;

/** Port of ModelCrossbow: a crossbow with an ammo box on four legs. The bow bends when it shoots, the lever moves when it loads. */
public class ModelCrossbow extends HierarchicalModel<EntityTurretCrossbow> {
    private final ModelPart root;
    private final ModelPart crossbow;
    private final ModelPart[] left;
    private final ModelPart[] right;
    private final ModelPart[] lever;
    private final ModelPart[] legs;
    private float loadProgress;

    public ModelCrossbow() {
        root = createLayer().bakeRoot();
        crossbow = root.getChild("crossbow");
        left = parts(crossbow, "crossl1", "crossl2", "crossl3");
        right = parts(crossbow, "crossr1", "crossr2", "crossr3");
        lever = parts(crossbow, "loadbarcross", "loadbarl", "loadbarr");
        legs = parts(root, "leg1", "leg2", "leg3", "leg4");
    }

    private static ModelPart[] parts(ModelPart parent, String... names) {
        ModelPart[] parts = new ModelPart[names.length];
        for (int a = 0; a < names.length; ++a) {
            parts[a] = parent.getChild(names[a]);
        }
        return parts;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition crossbow = parts.addOrReplaceChild("crossbow", CubeListBuilder.create().texOffs(28, 14).addBox(-2.0f, 0.0f, -7.0f, 4, 2, 14),
                PartPose.offset(0.0f, 10.0f, 0.0f));
        crossbow.addOrReplaceChild("ammobox", CubeListBuilder.create().texOffs(38, 0).addBox(-2.0f, -5.0f, -6.0f, 4, 5, 9),
                PartPose.ZERO);
        crossbow.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(20, 28).addBox(-1.0f, -1.0f, -8.0f, 2, 2, 2),
                PartPose.ZERO);
        crossbow.addOrReplaceChild("basebarcross", CubeListBuilder.create().texOffs(0, 13).addBox(-2.0f, 0.5f, 10.0f, 4, 1, 1),
                PartPose.ZERO);
        crossbow.addOrReplaceChild("basebarr", CubeListBuilder.create().texOffs(40, 23).addBox(-1.0f, 0.0f, 7.0f, 1, 2, 5),
                PartPose.rotation(0.0f, -0.1396263f, 0.0f));
        crossbow.addOrReplaceChild("basebarl", CubeListBuilder.create().texOffs(40, 23).addBox(0.0f, 0.0f, 7.0f, 1, 2, 5),
                PartPose.rotation(0.0f, 0.1396263f, 0.0f));
        crossbow.addOrReplaceChild("loadbarcross", CubeListBuilder.create().texOffs(0, 13).addBox(-2.0f, -8.5f, -0.5f, 4, 1, 1),
                PartPose.rotation(-0.5585054f, 0.0f, 0.0f));
        crossbow.addOrReplaceChild("loadbarl", CubeListBuilder.create().texOffs(0, 15).addBox(2.0f, -9.0f, -1.0f, 1, 11, 2),
                PartPose.rotation(-0.5585054f, 0.0f, 0.0f));
        crossbow.addOrReplaceChild("loadbarr", CubeListBuilder.create().texOffs(0, 15).addBox(-3.0f, -9.0f, -1.0f, 1, 11, 2),
                PartPose.rotation(-0.5585054f, 0.0f, 0.0f));
        crossbow.addOrReplaceChild("crossl1", CubeListBuilder.create().texOffs(0, 0).addBox(0.0f, 0.0f, -6.0f, 5, 2, 1),
                PartPose.rotation(0.0f, -0.2443461f, 0.0f));
        crossbow.addOrReplaceChild("crossl2", CubeListBuilder.create().texOffs(0, 0).addBox(4.0f, 0.0f, -5.0f, 3, 2, 1),
                PartPose.rotation(0.0f, -0.2443461f, 0.0f));
        crossbow.addOrReplaceChild("crossl3", CubeListBuilder.create().texOffs(0, 0).addBox(6.0f, 0.0f, -4.0f, 2, 2, 1),
                PartPose.rotation(0.0f, -0.2443461f, 0.0f));
        crossbow.addOrReplaceChild("crossr1", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0f, 0.0f, -6.0f, 5, 2, 1),
                PartPose.rotation(0.0f, 0.2443461f, 0.0f));
        crossbow.addOrReplaceChild("crossr2", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0f, 0.0f, -5.0f, 3, 2, 1),
                PartPose.rotation(0.0f, 0.2443461f, 0.0f));
        crossbow.addOrReplaceChild("crossr3", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0f, 0.0f, -4.0f, 2, 2, 1),
                PartPose.rotation(0.0f, 0.2443461f, 0.0f));
        parts.addOrReplaceChild("tripod", CubeListBuilder.create().texOffs(13, 0).addBox(-1.5f, 0.0f, -1.5f, 3, 2, 3),
                PartPose.offset(0.0f, 12.0f, 0.0f));
        parts.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(20, 10).addBox(-1.0f, 1.0f, -1.0f, 2, 13, 2),
                PartPose.offsetAndRotation(0.0f, 12.0f, 0.0f, 0.5235988f, 0.0f, 0.0f));
        parts.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(20, 10).addBox(-1.0f, 1.0f, -1.0f, 2, 13, 2),
                PartPose.offsetAndRotation(0.0f, 12.0f, 0.0f, 0.5235988f, 1.570796f, 0.0f));
        parts.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(20, 10).addBox(-1.0f, 1.0f, -1.0f, 2, 13, 2),
                PartPose.offsetAndRotation(0.0f, 12.0f, 0.0f, 0.5235988f, 3.141593f, 0.0f));
        parts.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(20, 10).addBox(-1.0f, 1.0f, -1.0f, 2, 13, 2),
                PartPose.offsetAndRotation(0.0f, 12.0f, 0.0f, 0.5235988f, 4.712389f, 0.0f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(EntityTurretCrossbow entity, float limbSwing, float limbSwingAmount, float partialTicks) {
        loadProgress = entity.getLoadProgress(partialTicks);
    }

    @Override
    public void setupAnim(EntityTurretCrossbow entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        crossbow.yRot = headYaw * Mth.DEG_TO_RAD;
        crossbow.xRot = headPitch * Mth.DEG_TO_RAD;
        float bend = 0.2f - Mth.sin(Mth.sqrt(attackTime) * Mth.TWO_PI) * 0.2f;
        for (ModelPart part : left) {
            part.yRot = -bend;
        }
        for (ModelPart part : right) {
            part.yRot = bend;
        }
        for (ModelPart part : lever) {
            part.xRot = -0.5f + Mth.sin(Mth.sqrt(loadProgress) * Mth.TWO_PI) * 0.5f;
        }
        // In a cart the legs are folded.
        boolean cart = entity.getVehicle() instanceof AbstractMinecart;
        for (ModelPart leg : legs) {
            leg.y = cart ? 4.0f : 12.0f;
            leg.xRot = cart ? 0.1f : 0.5f;
        }
    }
}
