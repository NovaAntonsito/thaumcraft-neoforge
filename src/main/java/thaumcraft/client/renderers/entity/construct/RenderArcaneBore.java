package thaumcraft.client.renderers.entity.construct;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.UtilsFX;
import thaumcraft.client.lib.render.TCRenderTypes;
import thaumcraft.client.renderers.models.entity.ModelArcaneBore;
import thaumcraft.common.entities.construct.EntityArcaneBore;

/** Port of RenderArcaneBore: the bore, and while it digs a green glow at its tip with a beam that spins. */
public class RenderArcaneBore extends MobRenderer<EntityArcaneBore, ModelArcaneBore> {
    private static final ResourceLocation TEXTURE = Thaumcraft.id("textures/entity/arcanebore.png");
    private static final ResourceLocation BEAM = Thaumcraft.id("textures/misc/beam1.png");
    private static final float BEAM_LENGTH = 5.0f;

    public RenderArcaneBore(EntityRendererProvider.Context context) {
        super(context, new ModelArcaneBore(), 0.5f);
    }

    @Override
    public void render(EntityArcaneBore entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        entity.yBodyRot = 0.0f;
        entity.yBodyRotO = 0.0f;
        super.render(entity, yaw, partialTicks, pose, buffers, light);
        if (entity.showsBeam()) {
            renderBeam(entity, partialTicks, pose, buffers);
        }
    }

    private void renderBeam(EntityArcaneBore bore, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        float yaw = Mth.rotLerp(partialTicks, bore.yHeadRotO, bore.yHeadRot);
        float pitch = Mth.lerp(partialTicks, bore.xRotO, bore.getXRot());
        Vec3 tip = Vec3.directionFromRotation(pitch, yaw).scale(0.5).add(0.0, bore.getEyeHeight() + 0.075, 0.0);
        pose.pushPose();
        pose.translate(tip.x, tip.y, tip.z);

        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        // Row 3 of the 32 x 32 frames of the node texture.
        float u = bore.tickCount % 32 / 32.0f;
        float v = 3.0f / 32.0f;
        float f = 1.0f / 32.0f;
        VertexConsumer glow = buffers.getBuffer(TCRenderTypes.node(UtilsFX.nodeTexture, true, false));
        vertex(glow, pose, -0.5f, -0.5f, u + f, v + f, 0.8f);
        vertex(glow, pose, -0.5f, 0.5f, u + f, v, 0.8f);
        vertex(glow, pose, 0.5f, 0.5f, u, v, 0.8f);
        vertex(glow, pose, 0.5f, -0.5f, u, v + f, 0.8f);
        pose.popPose();

        // From here the beam goes up.
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(90.0f + pitch));
        pose.mulPose(Axis.YP.rotationDegrees(bore.level().getGameTime() % 72L * 5L + 5.0f * partialTicks));
        float time = bore.tickCount + partialTicks;
        float scroll = time * 0.2f - Mth.floor(time * 0.1f);
        VertexConsumer beam = buffers.getBuffer(TCRenderTypes.beam(BEAM, true));
        for (int t = 0; t < 3; ++t) {
            float v1 = -1.0f + scroll + t / 3.0f;
            float v2 = BEAM_LENGTH + v1;
            pose.mulPose(Axis.YP.rotationDegrees(60.0f));
            vertex(beam, pose, 0.0f, BEAM_LENGTH, 1.0f, v2, 0.4f);
            vertex(beam, pose, -0.15f, 0.0f, 1.0f, v1, 0.4f);
            vertex(beam, pose, 0.15f, 0.0f, 0.0f, v1, 0.4f);
            vertex(beam, pose, 0.0f, BEAM_LENGTH, 0.0f, v2, 0.4f);
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack pose, float x, float y, float u, float v, float alpha) {
        vc.addVertex(pose.last(), x, y, 0.0f).setUv(u, v).setColor(0.0f, 1.0f, 0.4f, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityArcaneBore entity) {
        return TEXTURE;
    }
}
