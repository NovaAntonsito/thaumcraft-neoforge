package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedEldritchCrab;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEldritchCrab;

public class RenderTaintedEldritchCrab extends RenderTaintedHost<EntityTaintedEldritchCrab, ModelTaintedEldritchCrab> {
    public RenderTaintedEldritchCrab(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedEldritchCrab(), 0.6f, Thaumcraft.id("textures/entity/crab.png"));
    }
}
