package thaumcraft.common.blocks.essentia;

import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.container.ContainerEssentiaTerminal;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraft.common.tiles.essentia.TileEssentiaTerminal;

/**
 * The essentia terminal block: a console with a slanted screen and three small jars behind it, which show what the
 * network holds most of. Faces the player who places it and opens the terminal screen. Not in Thaumcraft.
 */
public class BlockEssentiaTerminal extends BaseEntityBlock {
    public static final MapCodec<BlockEssentiaTerminal> CODEC = simpleCodec(p -> new BlockEssentiaTerminal());
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Base, slanted screen (in two steps), jars and rail, facing north. */
    private static final VoxelShape NORTH = Shapes.or(Block.box(0, 0, 0.5, 16, 7, 16), Block.box(0, 7, 5, 16, 9, 16),
            Block.box(0.5, 9, 10, 15.5, 15, 16));
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(Direction.NORTH, NORTH, Direction.EAST, turn(NORTH, 1),
            Direction.SOUTH, turn(NORTH, 2), Direction.WEST, turn(NORTH, 3));

    public BlockEssentiaTerminal() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(2.0f, 12.0f).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The shape after that many quarter turns clockwise, seen from above. */
    private static VoxelShape turn(VoxelShape shape, int quarters) {
        VoxelShape out = shape;
        for (int i = 0; i < quarters; i++) {
            VoxelShape next = Shapes.empty();
            for (AABB b : out.toAabbs()) {
                next = Shapes.or(next, Shapes.box(1 - b.maxZ, b.minY, b.minX, 1 - b.minZ, b.maxY, b.maxX));
            }
            out = next;
        }
        return out;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, TCBlockEntities.ESSENTIA_TERMINAL.get(), TileEssentiaTerminal::tick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileEssentiaTerminal(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide && player instanceof ServerPlayer sp) {
            sp.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerEssentiaTerminal(id, inventory, pos),
                    Component.translatable("block.thaumcraft.essentia_terminal")), buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }
}
