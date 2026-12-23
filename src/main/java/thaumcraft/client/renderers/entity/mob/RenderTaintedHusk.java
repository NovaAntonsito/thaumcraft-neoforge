package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedHusk;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHusk;

public class RenderTaintedHusk extends RenderTaintedHost<EntityTaintedHusk, ModelTaintedHusk> {
    public RenderTaintedHusk(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedHusk(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/zombie/husk.png"));
    }

    /** As tall as a husk. */
    @Override
    protected void scale(EntityTaintedHusk entity, PoseStack pose, float partialTick) {
        pose.scale(1.0625f, 1.0625f, 1.0625f);
    }
}
