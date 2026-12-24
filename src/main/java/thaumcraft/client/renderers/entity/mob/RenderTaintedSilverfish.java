package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedSilverfish;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSilverfish;

public class RenderTaintedSilverfish extends RenderTaintedHost<EntityTaintedSilverfish, ModelTaintedSilverfish> {
    public RenderTaintedSilverfish(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedSilverfish(), 0.35f, ResourceLocation.withDefaultNamespace("textures/entity/silverfish.png"));
    }

    @Override
    protected void scale(EntityTaintedSilverfish entity, PoseStack pose, float partialTick) {
        pose.scale(1.25f, 1.25f, 1.25f);
    }

    /** No shadow for the mound: it is part of the floor. */
    @Override
    protected float getShadowRadius(EntityTaintedSilverfish entity) {
        return entity.isUnderground() ? 0.0f : super.getShadowRadius(entity);
    }

    @Override
    protected float getFlipDegrees(EntityTaintedSilverfish entity) {
        return 180.0f;
    }
}
