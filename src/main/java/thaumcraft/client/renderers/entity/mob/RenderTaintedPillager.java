package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedPillager;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPillager;

public class RenderTaintedPillager extends RenderTaintedHost<EntityTaintedPillager, ModelTaintedPillager> {
    public RenderTaintedPillager(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedPillager(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/illager/pillager.png"));
    }
}
