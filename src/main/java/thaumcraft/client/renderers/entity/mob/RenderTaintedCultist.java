package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedCultist;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCultist;

public class RenderTaintedCultist extends RenderTaintedHost<EntityTaintedCultist, ModelTaintedCultist> {
    public RenderTaintedCultist(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedCultist(), 0.5f, Thaumcraft.id("textures/entity/cultist.png"));
    }
}
