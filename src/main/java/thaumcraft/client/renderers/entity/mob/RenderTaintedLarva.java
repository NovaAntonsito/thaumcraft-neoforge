package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedLarva;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedLarva;

public class RenderTaintedLarva extends RenderTaintedHost<EntityTaintedLarva, ModelTaintedLarva> {
    public RenderTaintedLarva(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedLarva(), 0.2f, ResourceLocation.withDefaultNamespace("textures/entity/endermite.png"));
    }

    /** About the size of an endermite. */
    @Override
    protected void scale(EntityTaintedLarva entity, PoseStack pose, float partialTick) {
        pose.scale(1.3f, 1.3f, 1.3f);
    }

    @Override
    protected float getFlipDegrees(EntityTaintedLarva entity) {
        return 180.0f;
    }
}
