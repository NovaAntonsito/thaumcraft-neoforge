package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedCreeper;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCreeper;

public class RenderTaintedCreeper extends RenderTaintedHost<EntityTaintedCreeper, ModelTaintedCreeper> {
    public RenderTaintedCreeper(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedCreeper(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper.png"));
    }
}
