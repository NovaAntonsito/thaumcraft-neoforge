package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedVex;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVex;

public class RenderTaintedVex extends RenderTaintedHost<EntityTaintedVex, ModelTaintedVex> {
    public RenderTaintedVex(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedVex(), 0.3f, ResourceLocation.withDefaultNamespace("textures/entity/illager/vex.png"));
    }
}
