package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.construct.EntityArcaneBore;

/** Port of ModelArcaneBore: a box with a tip and a glass dome with a crystal on four legs. Only the box turns. */
public class ModelArcaneBore extends HierarchicalModel<EntityArcaneBore> {
    private final ModelPart root;
    private final ModelPart base;

    public ModelArcaneBore() {
        super(RenderType::entityTranslucent);
        root = createLayer().bakeRoot();
        base = root.getChild("base");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("tripod", CubeListBuilder.create().texOffs(13, 0).addBox(-1.5f, 0.0f, -1.5f, 3, 2, 3),
                PartPose.offset(0.0f, 12.0f, 0.0f));
        for (int a = 0; a < 4; ++a) {
            parts.addOrReplaceChild("leg" + a, CubeListBuilder.create().texOffs(20, 10).addBox(-1.0f, 1.0f, -1.0f, 2, 13, 2),
                    PartPose.offsetAndRotation(0.0f, 12.0f, 0.0f, 0.5235988f, a * Mth.HALF_PI, 0.0f));
        }
        PartDefinition base = parts.addOrReplaceChild("base", CubeListBuilder.create().texOffs(32, 0).addBox(-3.0f, -6.0f, -3.0f, 6, 6, 6),
                PartPose.offset(0.0f, 13.0f, 0.0f));
        base.addOrReplaceChild("crystal", CubeListBuilder.create().texOffs(32, 25).addBox(-1.0f, -4.0f, 5.0f, 2, 2, 2), PartPose.ZERO);
        base.addOrReplaceChild("domebase", CubeListBuilder.create().texOffs(32, 19).addBox(-2.0f, -5.0f, 3.0f, 4, 4, 1), PartPose.ZERO);
        base.addOrReplaceChild("dome", CubeListBuilder.create().texOffs(44, 16).addBox(-2.0f, -5.0f, 4.0f, 4, 4, 4), PartPose.ZERO);
        base.addOrReplaceChild("magbase", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0f, -4.0f, -6.0f, 2, 2, 3), PartPose.ZERO);
        base.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 9).addBox(-1.5f, 0.0f, -1.5f, 3, 3, 3),
                PartPose.offsetAndRotation(0.0f, -3.0f, -6.0f, -Mth.HALF_PI, 0.0f, 0.0f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(EntityArcaneBore entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        base.yRot = headYaw * Mth.DEG_TO_RAD;
        base.xRot = headPitch * Mth.DEG_TO_RAD;
    }
}
