package thaumcraft.client.renderers.entity.construct;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelCrossbow;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;

/** Port of RenderTurretCrossbow. The tripod never turns, only the crossbow does. */
public class RenderTurretCrossbow extends MobRenderer<EntityTurretCrossbow, ModelCrossbow> {
    private static final ResourceLocation TEXTURE = Thaumcraft.id("textures/entity/crossbow.png");

    public RenderTurretCrossbow(EntityRendererProvider.Context context) {
        super(context, new ModelCrossbow(), 0.5f);
    }

    @Override
    public void render(EntityTurretCrossbow entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        entity.yBodyRot = 0.0f;
        entity.yBodyRotO = 0.0f;
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityTurretCrossbow entity) {
        return TEXTURE;
    }
}
