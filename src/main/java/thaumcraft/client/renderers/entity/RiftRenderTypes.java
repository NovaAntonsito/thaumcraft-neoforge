package thaumcraft.client.renderers.entity;

import java.util.function.Consumer;

import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import thaumcraft.Thaumcraft;

/** The render types of the tears: the rim, the flaps, the glow and the void inside, which has its own shader. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
final class RiftRenderTypes extends RenderType {
    private static ShaderInstance voidShader;

    /** Plain colour, back faces culled. */
    static final RenderType RIM = create("thaumcraft_rift_rim", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).createCompositeState(false));
    /** Plain colour seen from both sides. */
    static final RenderType FLAPS = create("thaumcraft_rift_flaps", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 32768, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).createCompositeState(false));
    /** Added over what is behind, back faces culled, without writing depth. */
    static final RenderType GLOW = create("thaumcraft_rift_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
    private static final RenderType VOID = create("thaumcraft_rift_void", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false,
            CompositeState.builder().setShaderState(new ShaderStateShard(() -> voidShader)).setCullState(NO_CULL).createCompositeState(false));

    private RiftRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /**
     * Draws the opening. What shows inside depends on the tear, so its batch is finished here, with its own values in
     * the shader. Without the shader (it failed to load) the opening is plain end portal.
     *
     * @param centre the middle of the tear, from the camera
     * @param scale  blocks for each unit of the picture inside
     * @param maze   shows the labyrinth instead of the open void
     */
    static void drawVoid(MultiBufferSource buffers, Vector3f centre, float scale, float eye, float flash, boolean maze, float time, Consumer<VertexConsumer> opening) {
        if (voidShader == null || !(buffers instanceof MultiBufferSource.BufferSource source)) {
            opening.accept(buffers.getBuffer(RenderType.endPortal()));
            return;
        }
        VertexConsumer vc = source.getBuffer(VOID);
        voidShader.safeGetUniform("Centre").set(centre.x, centre.y, centre.z);
        voidShader.safeGetUniform("Look").set(scale, eye, flash, maze ? 1.0f : 0.0f);
        voidShader.safeGetUniform("Seconds").set(time);
        opening.accept(vc);
        source.endBatch(VOID);
    }

    @SubscribeEvent
    static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Thaumcraft.id("rift_void"), DefaultVertexFormat.POSITION_COLOR),
                    s -> voidShader = s);
        } catch (Exception e) {
            Thaumcraft.LOGGER.error("Thaumcraft: could not load the rift shader, using the end portal", e);
            voidShader = null;
        }
    }
}
