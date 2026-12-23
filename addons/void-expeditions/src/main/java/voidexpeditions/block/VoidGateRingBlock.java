package voidexpeditions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import thaumcraft.api.casters.IInteractWithCaster;

/** A segment of the void gate's ring (see {@link GateStructure}). While its ring is formed the block itself is
 * invisible: the terminal's renderer draws the round gate in its place.
 * Each segment bears one of sixteen runes, another one than those near it, so a ring built by hand has them all.
 */
public class VoidGateRingBlock extends Block implements IInteractWithCaster {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final int RUNES = 16;
    public static final IntegerProperty RUNE = IntegerProperty.create("rune", 0, RUNES - 1);

    public VoidGateRingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false).setValue(RUNE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED, RUNE);
    }

    /** The least used rune among the segments a ring's width around, starting from one that depends on the place. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        int[] used = new int[RUNES];
        int reach = 2 * GateStructure.RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach), pos.offset(reach, reach, reach))) {
            BlockState s = context.getLevel().getBlockState(p);
            if (s.is(this)) used[s.getValue(RUNE)]++;
        }
        int first = Math.floorMod(Mth.getSeed(pos) >> 16, RUNES), best = first;
        for (int i = 1; i < RUNES; i++) {
            int rune = (first + i) % RUNES;
            if (used[rune] < used[best]) best = rune;
        }
        return defaultBlockState().setValue(RUNE, best);
    }

    @Override
    public boolean onCasterRightClick(Level world, ItemStack casterStack, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        if (world.getBlockState(pos).getValue(FORMED)) return false;
        return GateStructure.tryFormFromSegment(world, pos, player);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        boolean wasFormed = state.getValue(FORMED);
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (wasFormed && !newState.is(this)) GateStructure.collapse(level, pos);
    }
}
