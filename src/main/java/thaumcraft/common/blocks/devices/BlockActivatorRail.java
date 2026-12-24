package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * The arcane activator rail: powered, it switches off the turrets and bores that pass over it; unpowered, it switches
 * them back on. It was a plain BlockRailPowered in 1.12, where carts only knew the vanilla rails by identity. Now they
 * treat any PoweredRailBlock as a booster or an activator (which would throw the turret out of its cart), so this
 * extends BaseRailBlock and carries the redstone signal along the track itself.
 */
public class BlockActivatorRail extends BaseRailBlock {
    public static final MapCodec<BlockActivatorRail> CODEC = simpleCodec(BlockActivatorRail::new);
    public static final EnumProperty<RailShape> SHAPE = PoweredRailBlock.SHAPE;
    public static final BooleanProperty POWERED = PoweredRailBlock.POWERED;
    /** How many rails away a signal reaches, like the vanilla powered rail. */
    private static final int SIGNAL_RANGE = 8;

    public BlockActivatorRail() {
        this(BlockBehaviour.Properties.of().noCollission().strength(0.7f).sound(SoundType.METAL));
    }

    private BlockActivatorRail(BlockBehaviour.Properties properties) {
        super(true, properties);
        registerDefaultState(stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(POWERED, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseRailBlock> codec() {
        return CODEC;
    }

    @Override
    public Property<RailShape> getShapeProperty() {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, POWERED, WATERLOGGED);
    }

    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
        boolean powered = level.hasNeighborSignal(pos) || findSignal(level, pos, state, true, 0) || findSignal(level, pos, state, false, 0);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            level.updateNeighborsAt(pos.below(), this);
            if (state.getValue(SHAPE).isAscending()) {
                level.updateNeighborsAt(pos.above(), this);
            }
        }
    }

    /** Follows the track one way, looking for a rail like this one with a signal. */
    private boolean findSignal(Level level, BlockPos pos, BlockState state, boolean forward, int distance) {
        if (distance >= SIGNAL_RANGE) {
            return false;
        }
        RailShape shape = state.getValue(SHAPE);
        boolean alongX = isAlongX(shape);
        Direction dir = alongX ? (forward ? Direction.WEST : Direction.EAST) : (forward ? Direction.SOUTH : Direction.NORTH);
        BlockPos next = pos.relative(dir);
        if (climbs(shape, dir)) {
            return isRailWithSignal(level, next.above(), alongX, forward, distance);
        }
        return isRailWithSignal(level, next, alongX, forward, distance) || isRailWithSignal(level, next.below(), alongX, forward, distance);
    }

    private boolean isRailWithSignal(Level level, BlockPos pos, boolean alongX, boolean forward, int distance) {
        BlockState state = level.getBlockState(pos);
        return state.is(this) && isAlongX(state.getValue(SHAPE)) == alongX
                && (level.hasNeighborSignal(pos) || findSignal(level, pos, state, forward, distance + 1));
    }

    private static boolean isAlongX(RailShape shape) {
        return shape == RailShape.EAST_WEST || shape == RailShape.ASCENDING_EAST || shape == RailShape.ASCENDING_WEST;
    }

    private static boolean climbs(RailShape shape, Direction dir) {
        return switch (shape) {
            case ASCENDING_EAST -> dir == Direction.EAST;
            case ASCENDING_WEST -> dir == Direction.WEST;
            case ASCENDING_NORTH -> dir == Direction.NORTH;
            case ASCENDING_SOUTH -> dir == Direction.SOUTH;
            default -> false;
        };
    }

    /** The turns of the vanilla activator rail. */
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SHAPE, vanilla(state).rotate(rotation).getValue(SHAPE));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SHAPE, vanilla(state).mirror(mirror).getValue(SHAPE));
    }

    private static BlockState vanilla(BlockState state) {
        return Blocks.ACTIVATOR_RAIL.defaultBlockState().setValue(SHAPE, state.getValue(SHAPE));
    }
}
