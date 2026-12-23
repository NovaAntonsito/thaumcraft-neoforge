package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedSkeleton;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSkeleton;

public class RenderTaintedSkeleton extends RenderTaintedHost<EntityTaintedSkeleton, ModelTaintedSkeleton> {
    public RenderTaintedSkeleton(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedSkeleton(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png"));
    }
}
