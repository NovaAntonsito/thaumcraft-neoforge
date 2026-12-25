package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedEvoker;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEvoker;

public class RenderTaintedEvoker extends RenderTaintedHost<EntityTaintedEvoker, ModelTaintedEvoker> {
    public RenderTaintedEvoker(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedEvoker(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/illager/evoker.png"));
    }
}
