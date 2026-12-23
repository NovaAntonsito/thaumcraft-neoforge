package thaumcraft.common.blocks.crafting;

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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.container.ContainerInfusionGuide;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraft.common.tiles.crafting.TileInfusionGuide;

/**
 * The infusion guide: a book floating over a runic matrix split in two. It lists the infusions the player knows and puts
 * their ingredients on the pedestals of the altar nearby. Sneak and click with an empty hand to clear the marks it left on
 * the altar. Not in Thaumcraft.
 */
public class BlockInfusionGuide extends BaseEntityBlock {
    public static final MapCodec<BlockInfusionGuide> CODEC = simpleCodec(p -> new BlockInfusionGuide());
    /** The side the book is read from. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(4, 3, 4, 12, 7, 12), Block.box(2, 7, 2, 14, 13, 14));

    public BlockInfusionGuide() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f, 12.0f).sound(SoundType.STONE).noOcclusion()
                .lightLevel(s -> 10));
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

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileInfusionGuide(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, TCBlockEntities.INFUSION_GUIDE.get(), level.isClientSide ? TileInfusionGuide::clientTick : TileInfusionGuide::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && world.getBlockEntity(pos) instanceof TileInfusionGuide guide) {
            if (player.isSecondaryUseActive()) {
                guide.clearMarks();
            } else {
                sp.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerInfusionGuide(id, inventory, pos),
                        Component.translatable("block.thaumcraft.infusion_guide")), buf -> buf.writeBlockPos(pos));
            }
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }

    /** The items still in the air drop here. */
    @Override
    protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && world.getBlockEntity(pos) instanceof TileInfusionGuide guide) {
            guide.dropFlying();
        }
        super.onRemove(state, world, pos, newState, isMoving);
    }
}
