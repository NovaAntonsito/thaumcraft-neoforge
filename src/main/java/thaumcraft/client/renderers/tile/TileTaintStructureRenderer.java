package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.client.renderers.models.taint.TaintModels;
import thaumcraft.client.renderers.models.taint.TaintPart;
import thaumcraft.common.taint.TaintStructure;
import thaumcraft.common.tiles.taint.TileTaintStructure;

/** The moving parts of the taint structures. The heart draws itself: it is an entity. */
public class TileTaintStructureRenderer implements BlockEntityRenderer<TileTaintStructure> {
    private final TaintModels.Mortar mortar = new TaintModels.Mortar();
    private final TaintModels.Siphon siphon = new TaintModels.Siphon();
    private final TaintModels.Womb womb = new TaintModels.Womb();
    private final TaintModels.Watcher watcher = new TaintModels.Watcher();
    private final TaintModels.Tentacles tentacles = new TaintModels.Tentacles();
    private final TaintModels.Bellows bellows = new TaintModels.Bellows();
    private final TaintModels.Ribcage ribcage = new TaintModels.Ribcage();

    public TileTaintStructureRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TileTaintStructure tile, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = tile.getLevel();
        TaintStructure kind = tile.getKind();
        if (level == null || kind == TaintStructure.HEART) return;
        // Each one on its own beat.
        float time = (level.getGameTime() % 24000 + partialTicks) / 20.0f + (tile.getBlockPos().asLong() & 15) * 0.37f;
        float ticks = tile.getActionTicks(partialTicks);
        float action = ticks < 0 ? -1 : ticks / 20.0f;
        TaintPart model;
        switch (kind) {
            case MORTAR -> {
                mortar.pose(time, action);
                model = mortar.root;
            }
            case SIPHON -> {
                siphon.pose(time);
                model = siphon.root;
            }
            case WOMB -> {
                womb.pose(time, action);
                model = womb.root;
            }
            case WATCHER -> {
                float turn = Mth.wrapDegrees((tile.lookYaw - tile.lookYawO) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                watcher.pose(time, tile.lookYawO + turn * partialTicks, Mth.lerp(partialTicks, tile.lookPitchO, tile.lookPitch),
                        Mth.lerp(partialTicks, tile.alertO, tile.alert));
                model = watcher.root;
                Vec3 target = tile.getTarget();
                if (action >= 0 && target != null) {
                    tentacles.pose(time, action, TileTaintStructure.WATCHER_STRIKE / 20.0f);
                    BlockPos p = tile.getBlockPos();
                    pose.pushPose();
                    pose.translate(target.x - p.getX(), target.y - p.getY() + 0.02, target.z - p.getZ());
                    tentacles.root.render(pose, buffers, LevelRenderer.getLightColor(level, BlockPos.containing(target).above()), OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }
            }
            case BELLOWS -> {
                bellows.pose((level.getGameTime() % TileTaintStructure.BREATH + partialTicks) / TileTaintStructure.BREATH);
                model = bellows.root;
            }
            default -> {
                ribcage.pose(time, action);
                model = ribcage.root;
            }
        }
        // The core is solid, so it is dark inside: take the light from beside the moving parts.
        BlockPos origin = tile.getOrigin();
        BlockPos lit = kind.free.isEmpty() ? origin.above(2) : origin.offset(kind.free.get(kind.free.size() - 1).rotate(tile.getRotation()));
        int partLight = LevelRenderer.getLightColor(level, lit);

        pose.pushPose();
        float grown = Math.min(1.0f, (tile.age + partialTicks) / 15.0f);
        if (grown < 1.0f) {
            pose.translate(0.5, 0.5, 0.5);
            pose.scale(grown, grown, grown);
            pose.translate(-0.5, -0.5, -0.5);
        }
        BlockPos core = tile.getBlockPos();
        pose.translate(origin.getX() - core.getX() + 0.5, origin.getY() - core.getY(), origin.getZ() - core.getZ() + 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-90.0f * tile.getRotation().ordinal()));
        pose.translate(-0.5, 0.0, -0.5);
        model.render(pose, buffers, partLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(TileTaintStructure tile) {
        AABB box = new AABB(tile.getBlockPos()).inflate(6.0);
        Vec3 target = tile.getTarget();
        return tile.getKind() == TaintStructure.WATCHER && target != null ? box.minmax(new AABB(target, target).inflate(3.0)) : box;
    }
}
