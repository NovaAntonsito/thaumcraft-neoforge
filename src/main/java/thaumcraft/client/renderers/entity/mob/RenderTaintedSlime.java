package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedSlime;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSlime;

/**
 * The slime around it is see-through and may have somebody inside, so in the world it is drawn after all the entities:
 * otherwise it would hide whoever is drawn later.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public class RenderTaintedSlime extends RenderTaintedHost<EntityTaintedSlime, ModelTaintedSlime> {
    private static final ResourceLocation SLIME = ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");
    private static final float SCALE = 2.0f;
    private static final MultiBufferSource.BufferSource SHELLS = MultiBufferSource.immediate(new ByteBufferBuilder(1536));
    /** Between the solid blocks and the end of the entities of a frame of the world. */
    private static boolean inWorld;

    public RenderTaintedSlime(EntityRendererProvider.Context context) {
        super(context, new ModelTaintedSlime(), 0.25f * 4.0f, SLIME);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffer, int light, EntityTaintedSlime entity, float limbSwing, float limbSwingAmount,
                    float partialTick, float age, float yaw, float pitch) {
                if (entity.isInvisible()) {
                    return;
                }
                int overlay = LivingEntityRenderer.getOverlayCoords(entity, getWhiteOverlayProgress(entity, partialTick));
                ModelTaintedSlime m = getParentModel();
                m.showShell(true);
                m.renderToBuffer(pose, (inWorld ? SHELLS : buffer).getBuffer(RenderType.entityTranslucent(SLIME)), light, overlay, -1);
                m.showShell(false);
            }
        });
    }

    @Override
    protected void scale(EntityTaintedSlime entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @SubscribeEvent
    static void stage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            inWorld = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            inWorld = false;
            SHELLS.endBatch();
        }
    }
}
