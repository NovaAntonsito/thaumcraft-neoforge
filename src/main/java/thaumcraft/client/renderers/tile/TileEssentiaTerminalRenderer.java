package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import thaumcraft.common.blocks.essentia.BlockEssentiaTerminal;
import thaumcraft.common.tiles.essentia.TileEssentiaTerminal;

/** The essentia in the three little jars of the terminal; the jars themselves are part of the block model. */
public class TileEssentiaTerminalRenderer implements BlockEntityRenderer<TileEssentiaTerminal> {
    /** Jar centres in the north-facing model, in pixels: left to right for whoever looks at the screen. */
    private static final float[] JAR_X = {13.1f, 8.0f, 2.9f};
    private static final float JAR_Z = 12.6f;
    private static final float BOTTOM = 8.95f;
    private static final float HEIGHT = 4.9f;
    private static final float RADIUS = 1.8f;

    public TileEssentiaTerminalRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TileEssentiaTerminal tile, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (tile.shown.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5f, 0.0f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - tile.getBlockState().getValue(BlockEssentiaTerminal.FACING).toYRot()));
        pose.translate(-0.5f, 0.0f, -0.5f);
        pose.scale(0.0625f, 0.0625f, 0.0625f);
        for (int i = 0; i < Math.min(tile.shown.size(), JAR_X.length); i++) {
            TileEssentiaTerminal.Shown s = tile.shown.get(i);
            float height = HEIGHT * s.fill() / 16.0f;
            TileJarRenderer.liquidBox(pose, buffers, s.aspect().getColor(), JAR_X[i] - RADIUS, BOTTOM, JAR_Z - RADIUS,
                    JAR_X[i] + RADIUS, BOTTOM + height, JAR_Z + RADIUS, 0.4f, 0.4f * height / (2 * RADIUS));
        }
        pose.popPose();
    }
}
