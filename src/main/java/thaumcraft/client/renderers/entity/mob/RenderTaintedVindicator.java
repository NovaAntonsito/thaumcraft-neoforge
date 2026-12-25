package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedVindicator;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVindicator;

public class RenderTaintedVindicator extends RenderTaintedHost<EntityTaintedVindicator, ModelTaintedVindicator> {
    public RenderTaintedVindicator(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedVindicator(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/illager/vindicator.png"));
    }
}
