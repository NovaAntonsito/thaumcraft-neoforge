package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedInhabitedZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedInhabitedZombie;

public class RenderTaintedInhabitedZombie extends RenderTaintedHost<EntityTaintedInhabitedZombie, ModelTaintedInhabitedZombie> {
    public RenderTaintedInhabitedZombie(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedInhabitedZombie(), 0.5f, Thaumcraft.id("textures/entity/czombie.png"),
                Thaumcraft.id("textures/entity/crab.png"));
    }
}
