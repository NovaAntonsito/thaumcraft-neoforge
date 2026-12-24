package thaumcraft.client.renderers.entity.construct;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.obj.ObjModel;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;

/** Port of RenderTurretCrossbowAdvanced: an OBJ model drawn part by part. It shakes and reddens when hurt. */
public class RenderTurretCrossbowAdvanced extends EntityRenderer<EntityTurretCrossbowAdvanced> {
    private static final ResourceLocation TEXTURE = Thaumcraft.id("textures/entity/crossbow_advanced.png");
    private static final String[] BODY = {"mech", "box", "shield", "brain"};
    private static final int WHITE = 0xFFFFFFFF;
    private static final int HURT = 0xFFFF8080;

    private final ObjModel model;

    public RenderTurretCrossbowAdvanced(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
        model = ObjModel.load(Thaumcraft.id("models/obj/crossbow_advanced.obj"), true);
    }

    @Override
    public void render(EntityTurretCrossbowAdvanced turret, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int overlay = OverlayTexture.NO_OVERLAY;
        pose.pushPose();
        pose.translate(0.0, 0.75, 0.0);
        pose.pushPose();
        if (turret.getVehicle() instanceof AbstractMinecart) {
            pose.scale(0.66f, 0.75f, 0.66f);
        }
        model.renderPart("legs", pose, vc, light, overlay, WHITE);
        pose.popPose();
        int color = WHITE;
        if (turret.hurtTime > 0) {
            color = HURT;
            double jiggle = turret.hurtTime / 500.0;
            RandomSource random = turret.getRandom();
            pose.translate(random.nextGaussian() * jiggle, random.nextGaussian() * jiggle, random.nextGaussian() * jiggle);
        }
        pose.mulPose(Axis.YN.rotationDegrees(Mth.rotLerp(partialTicks, turret.yHeadRotO, turret.yHeadRot)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTicks, turret.xRotO, turret.getXRot())));
        for (String part : BODY) {
            model.renderPart(part, pose, vc, light, overlay, color);
        }
        pose.pushPose();
        pose.translate(0.0f, 0.0f, wave(turret.getLoadProgress(partialTicks)) / 12.0f);
        model.renderPart("loader", pose, vc, light, overlay, color);
        pose.popPose();
        float bend = wave(turret.getAttackAnim(partialTicks)) * 20.0f;
        pose.translate(0.0f, 0.0f, 0.375f);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(bend));
        model.renderPart("bow1", pose, vc, light, overlay, color);
        pose.popPose();
        pose.mulPose(Axis.YN.rotationDegrees(bend));
        model.renderPart("bow2", pose, vc, light, overlay, color);
        pose.popPose();
        super.render(turret, yaw, partialTicks, pose, buffers, light);
    }

    private static float wave(float progress) {
        return Mth.sin(Mth.sqrt(progress) * Mth.TWO_PI);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTurretCrossbowAdvanced entity) {
        return TEXTURE;
    }
}
