package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.entity.ModelTaintedEndermite;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEndermite;

public class RenderTaintedEndermite extends RenderTaintedHost<EntityTaintedEndermite, ModelTaintedEndermite> {
    public RenderTaintedEndermite(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedEndermite(), 0.45f, ResourceLocation.withDefaultNamespace("textures/entity/endermite.png"));
    }

    /** Swollen: well over the size of an endermite. */
    @Override
    protected void scale(EntityTaintedEndermite entity, PoseStack pose, float partialTick) {
        pose.scale(1.6f, 1.6f, 1.6f);
    }

    /** It ends up on its back, like the original. */
    @Override
    protected float getFlipDegrees(EntityTaintedEndermite entity) {
        return 180.0f;
    }
}
