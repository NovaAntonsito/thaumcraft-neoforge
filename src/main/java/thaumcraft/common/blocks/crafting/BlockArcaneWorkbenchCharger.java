package thaumcraft.common.blocks.crafting;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.world.aura.AuraHandler;

/**
 * Port of BlockArcaneWorkbenchCharger: sits on an arcane workbench or a focal manipulator and lets it use the vis of
 * the 3x3 chunks around it. The original repeats the chunk loops in both tiles; here they are shared.
 */
public class BlockArcaneWorkbenchCharger extends Block {
    public static final MapCodec<BlockArcaneWorkbenchCharger> CODEC = simpleCodec(p -> new BlockArcaneWorkbenchCharger());

    /** The model's boxes: four corner supports, the ring and the crystal in the middle. */
    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 0, 0, 6, 12.5, 6),
            box(10, 0, 0, 16, 12.5, 6),
            box(0, 0, 10, 6, 12.5, 16),
            box(10, 0, 10, 16, 12.5, 16),
            box(5.5, 8, 5.5, 10.5, 16, 10.5));

    /** Vis below this is rounding error of the floats, not something left to pay. */
    private static final float EPSILON = 0.001f;

    public BlockArcaneWorkbenchCharger() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.25f, 10.0f).sound(SoundType.WOOD).noOcclusion());
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(ConfigBlocks.arcaneWorkbench.get()) || below.is(ConfigBlocks.wandWorkbench.get());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Opens the workbench below. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos below = pos.below();
        return world.getBlockState(below).useWithoutItem(world, player, hit.withPosition(below));
    }

    /** If the workbench at this position has a charger on top. */
    public static boolean isCharged(Level level, BlockPos workbench) {
        return level.getBlockState(workbench.above()).is(ConfigBlocks.arcaneWorkbenchCharger.get());
    }

    /** Vis in the 3x3 chunks around the position. The original drops the decimals of each chunk, up to 9 vis in total. */
    public static float getVisAround(Level level, BlockPos pos) {
        float total = 0.0f;
        for (int xx = -1; xx <= 1; ++xx) {
            for (int zz = -1; zz <= 1; ++zz) {
                total += AuraHandler.getVis(level, pos.offset(xx * 16, 0, zz * 16));
            }
        }
        return total;
    }

    /** One round over the 3x3 chunks, taking up to a ninth of the amount from each. Returns the vis taken. */
    public static float drainVisAround(Level level, BlockPos pos, float amount) {
        float left = amount;
        float share = amount / 9.0f;
        for (int xx = -1; xx <= 1; ++xx) {
            for (int zz = -1; zz <= 1; ++zz) {
                left -= AuraHandler.drainVis(level, pos.offset(xx * 16, 0, zz * 16), Math.min(share, left), false);
                if (left <= EPSILON) {
                    return amount;
                }
            }
        }
        return amount - left;
    }

    /**
     * Rounds of {@link #drainVisAround} until the whole amount is paid or the chunks are empty. The original counts the
     * vis paid in whole numbers, so chunks with little vis are drained without paying anything.
     */
    public static void drainAllVisAround(Level level, BlockPos pos, float amount) {
        float left = amount;
        while (left > EPSILON) {
            float taken = drainVisAround(level, pos, left);
            if (taken <= EPSILON) {
                return;
            }
            left -= taken;
        }
    }
}
