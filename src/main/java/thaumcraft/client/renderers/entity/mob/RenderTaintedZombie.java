package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombie;

public class RenderTaintedZombie extends RenderTaintedHost<EntityTaintedZombie, ModelTaintedZombie> {
    public RenderTaintedZombie(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedZombie(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png"));
    }
}
