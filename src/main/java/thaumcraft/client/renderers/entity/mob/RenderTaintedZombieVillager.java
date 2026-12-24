package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedZombieVillager;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombieVillager;

public class RenderTaintedZombieVillager extends RenderTaintedHost<EntityTaintedZombieVillager, ModelTaintedZombieVillager> {
    public RenderTaintedZombieVillager(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedZombieVillager(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/zombie_villager/zombie_villager.png"));
    }
}
