package thaumcraft.client.renderers.entity.mob;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedSpider;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSpider;

public class RenderTaintedSpider extends RenderTaintedHost<EntityTaintedSpider, ModelTaintedSpider> {
    public RenderTaintedSpider(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedSpider(), 0.8f, ResourceLocation.withDefaultNamespace("textures/entity/spider/spider.png"));
    }

    @Override
    protected float getFlipDegrees(EntityTaintedSpider entity) {
        return 180.0f;
    }
}
