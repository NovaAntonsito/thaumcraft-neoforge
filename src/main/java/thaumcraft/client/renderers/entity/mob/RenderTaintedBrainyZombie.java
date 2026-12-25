package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedBrainyZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedBrainyZombie;

public class RenderTaintedBrainyZombie extends RenderTaintedHost<EntityTaintedBrainyZombie, ModelTaintedBrainyZombie> {
    public RenderTaintedBrainyZombie(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedBrainyZombie(), 0.5f, Thaumcraft.id("textures/entity/bzombie.png"));
    }
}
