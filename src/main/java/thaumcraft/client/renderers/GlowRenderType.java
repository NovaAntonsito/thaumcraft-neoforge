package thaumcraft.client.renderers;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The (SRC_ALPHA, ONE) blend of the original's glows. RenderType.eyes is the same but blends (ONE, ONE): it ignores the
 * alpha of the texture, so a glow whose clear pixels are white comes out as a solid white square.
 */
public final class GlowRenderType extends RenderType {
    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create("thaumcraft_glow",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    private GlowRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType glow(ResourceLocation texture) {
        return GLOW.apply(texture);
    }
}
