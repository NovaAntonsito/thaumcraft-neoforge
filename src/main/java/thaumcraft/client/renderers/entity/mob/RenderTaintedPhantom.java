package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedPhantom;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPhantom;

public class RenderTaintedPhantom extends RenderTaintedHost<EntityTaintedPhantom, ModelTaintedPhantom> {
    public RenderTaintedPhantom(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedPhantom(), 0.75f, ResourceLocation.withDefaultNamespace("textures/entity/phantom.png"));
    }
}
