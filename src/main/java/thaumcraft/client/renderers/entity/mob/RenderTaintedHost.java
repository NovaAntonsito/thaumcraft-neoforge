package thaumcraft.client.renderers.entity.mob;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;

/** Draws a tainted host: the skin of the original mob, then the flesh and the glowing eyes. It flashes white before it strikes. */
public abstract class RenderTaintedHost<T extends EntityTaintedHost, M extends ModelTaintedHost<T>> extends MobRenderer<T, M> {
    private static final ResourceLocation FLESH = Thaumcraft.id("textures/entity/tainted_flesh.png");

    private final ResourceLocation skin;

    protected RenderTaintedHost(EntityRendererProvider.Context context, M model, float shadow, ResourceLocation skin) {
        this(context, model, shadow, skin, null);
    }

    /** @param second the texture of the other creature in the model, if any */
    protected RenderTaintedHost(EntityRendererProvider.Context context, M model, float shadow, ResourceLocation skin, @Nullable ResourceLocation second) {
        super(context, model, shadow);
        this.skin = skin;
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing, float limbSwingAmount, float partialTick,
                    float age, float yaw, float pitch) {
                if (entity.isInvisible()) {
                    return;
                }
                int overlay = LivingEntityRenderer.getOverlayCoords(entity, getWhiteOverlayProgress(entity, partialTick));
                // While it warns the wound lights up from inside.
                int lit = entity.getPhase() == EntityTaintedHost.WARN ? LightTexture.pack(Math.max(LightTexture.block(light), 13), LightTexture.sky(light)) : light;
                M m = getParentModel();
                m.show(ModelTaintedHost.Pass.FLESH);
                m.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(FLESH)), lit, overlay, -1);
                if (second != null) {
                    m.show(ModelTaintedHost.Pass.SECOND);
                    m.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(second)), lit, overlay, -1);
                }
                m.show(ModelTaintedHost.Pass.GLOW);
                m.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(FLESH)), LightTexture.FULL_BRIGHT, overlay, -1);
                m.show(ModelTaintedHost.Pass.SKIN);
            }
        });
    }

    @Override
    protected float getWhiteOverlayProgress(T entity, float partialTick) {
        return entity.getFlash(partialTick) * 0.8f;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return skin;
    }
}
