package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedEnderman;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEnderman;

public class RenderTaintedEnderman extends RenderTaintedHost<EntityTaintedEnderman, ModelTaintedEnderman> {
    public RenderTaintedEnderman(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedEnderman(), 0.5f, ResourceLocation.withDefaultNamespace("textures/entity/enderman/enderman.png"));
    }
}
