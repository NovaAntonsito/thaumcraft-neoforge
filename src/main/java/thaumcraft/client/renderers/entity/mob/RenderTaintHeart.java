package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.client.renderers.models.taint.TaintModels;
import thaumcraft.client.renderers.models.taint.TaintPart;
import thaumcraft.common.entities.monster.boss.EntityTaintHeart;

/** The mother heart: beats in time with the veins, and shows its eye while it is open. */
public class RenderTaintHeart extends EntityRenderer<EntityTaintHeart> {
    private final TaintModels.Heart model = new TaintModels.Heart();

    public RenderTaintHeart(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityTaintHeart entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        long time = entity.level().getGameTime();
        model.pose((time % EntityTaintHeart.BEAT + partialTicks) / EntityTaintHeart.BEAT, EntityTaintHeart.openTicks(time, partialTicks) / 20.0f);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0f * entity.getStructureRotation().ordinal()));
        pose.translate(0.0, 2.5, 0.0);
        if (entity.deathTime > 0) {
            float s = Math.max(0.0f, 1.0f - (entity.deathTime + partialTicks) / 20.0f);
            pose.scale(s, s, s);
        }
        model.root.render(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(entity, 0.0f));
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTaintHeart entity) {
        return TaintPart.SHEET;
    }
}
