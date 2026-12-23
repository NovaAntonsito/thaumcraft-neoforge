package thaumcraft.client.renderers.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.taint.TaintPart;
import thaumcraft.common.entities.projectile.EntityTaintSpore;

/** A tumbling, glowing cube. */
public class RenderTaintSpore extends EntityRenderer<EntityTaintSpore> {
    private final TaintPart model = new TaintPart().lit(7, 7, 7, -3.5f, -3.5f, -3.5f, TaintPart.Tex.SPORE);

    public RenderTaintSpore(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityTaintSpore entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = (entity.tickCount + partialTicks) / 20.0f;
        pose.pushPose();
        pose.translate(0.0, 0.25, 0.0);
        pose.mulPose(Axis.XP.rotation(t * 6.0f));
        pose.mulPose(Axis.YP.rotation(t * 4.0f));
        model.render(pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTaintSpore entity) {
        return TaintPart.SHEET;
    }
}
