package thaumcraftcreate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import thaumcraftcreate.essentia.EssentiaTransfuserBlock;
import thaumcraftcreate.essentia.EssentiaTransfuserBlockEntity;

/** The essentia behind the transfuser's glass: a column that grows from the fluid end. */
public class EssentiaTransfuserRenderer implements BlockEntityRenderer<EssentiaTransfuserBlockEntity> {
    /** As bright as the essentia in a jar. */
    private static final int LIGHT = LightTexture.pack(12, 12);
    private static final float SIDE = 3.5f / 16;
    private static final float BOTTOM = 4.0f / 16;
    private static final float HEIGHT = 8.0f / 16;

    @Override
    public void render(EssentiaTransfuserBlockEntity te, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (te.getAspect() == null) return;
        int color = 0xFF000000 | te.getAspect().getColor();
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ThaumcraftCreateClient.GLOW);
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        float fill = HEIGHT * te.getFill();

        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(te.getBlockState().getValue(EssentiaTransfuserBlock.FACING).getRotation());
        pose.translate(-0.5f, -0.5f, -0.5f);
        PoseStack.Pose p = pose.last();
        float a = SIDE, b = 1 - SIDE, y0 = BOTTOM, y1 = BOTTOM + fill;
        float u0 = sprite.getU0(), u1 = sprite.getU(b - a), v0 = sprite.getV0(), vTop = sprite.getV(b - a), vSide = sprite.getV(fill);
        quad(vc, p, color, Direction.UP, new float[][]{{a, y1, a}, {a, y1, b}, {b, y1, b}, {b, y1, a}}, u0, u1, v0, vTop);
        quad(vc, p, color, Direction.NORTH, new float[][]{{b, y1, a}, {b, y0, a}, {a, y0, a}, {a, y1, a}}, u0, u1, v0, vSide);
        quad(vc, p, color, Direction.SOUTH, new float[][]{{a, y1, b}, {a, y0, b}, {b, y0, b}, {b, y1, b}}, u0, u1, v0, vSide);
        quad(vc, p, color, Direction.WEST, new float[][]{{a, y1, a}, {a, y0, a}, {a, y0, b}, {a, y1, b}}, u0, u1, v0, vSide);
        quad(vc, p, color, Direction.EAST, new float[][]{{b, y1, b}, {b, y0, b}, {b, y0, a}, {b, y1, a}}, u0, u1, v0, vSide);
        pose.popPose();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, int color, Direction normal, float[][] corners, float u0, float u1, float v0, float v1) {
        for (int i = 0; i < 4; i++) {
            float[] c = corners[i];
            vc.addVertex(p, c[0], c[1], c[2]).setColor(color).setUv(i < 2 ? u0 : u1, i == 0 || i == 3 ? v0 : v1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT)
                    .setNormal(p, normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }
}
