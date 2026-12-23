package voidexpeditions.client.gate;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import voidexpeditions.VoidExpeditions;

/** The render types of the void gate: its glowing parts, the horizon with its own shader, and the burst of its opening. */
@EventBusSubscriber(modid = VoidExpeditions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class GateRenderTypes extends RenderType {
    private static final Map<ResourceLocation, RenderType> GLOW = new HashMap<>();
    private static ShaderInstance horizonShader;

    /** The disc of the horizon, POSITION_TEX_COLOR: the texture coordinates are blocks from its middle. */
    static final RenderType HORIZON = create("voidexpeditions_horizon", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
            1536, false, false, CompositeState.builder().setShaderState(new ShaderStateShard(() -> horizonShader))
                    .setCullState(NO_CULL).createCompositeState(false));

    /** Plain coloured quads seen from both sides, blended, for the burst. */
    static final RenderType BURST = create("voidexpeditions_burst", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            131072, false, true, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));

    private GateRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                            Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** Textured quads at full brightness whatever the light, without shading, POSITION_TEX_COLOR. */
    static RenderType glow(ResourceLocation texture) {
        return GLOW.computeIfAbsent(texture, t -> create("voidexpeditions_glow", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(t, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL).createCompositeState(false)));
    }

    /** Whether the horizon's shader loaded; without it the disc is drawn as a dark veil. */
    static boolean hasHorizonShader() {
        return horizonShader != null;
    }

    @SubscribeEvent
    static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), VoidExpeditions.id("void_horizon"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), s -> horizonShader = s);
        } catch (Exception e) {
            VoidExpeditions.LOGGER.error("Void Expeditions: could not load the horizon shader", e);
            horizonShader = null;
        }
    }
}
