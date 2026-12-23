package thaumcraftcreate.essentia;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;

/**
 * Turns essentia into liquid essentia and back. {@link #FACING} is the end for jars and tubes, the opposite end is
 * for fluid pipes. A click with an empty hand switches the direction, a wrench turns it, and redstone stops it.
 */
public class EssentiaTransfuserBlock extends BaseEntityBlock implements IWrenchable {
    public static final MapCodec<EssentiaTransfuserBlock> CODEC = simpleCodec(p -> new EssentiaTransfuserBlock());
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** True when it turns essentia into fluid, false when it turns fluid into essentia. */
    public static final BooleanProperty LIQUEFYING = BooleanProperty.create("liquefying");

    private static final VoxelShape SHAPE_X = Shapes.box(0, 0.125, 0.125, 1, 0.875, 0.875);
    private static final VoxelShape SHAPE_Y = Shapes.box(0.125, 0, 0.125, 0.875, 1, 0.875);
    private static final VoxelShape SHAPE_Z = Shapes.box(0.125, 0.125, 0, 0.875, 0.875, 1);

    public EssentiaTransfuserBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f, 6.0f).sound(SoundType.COPPER).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(LIQUEFYING, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIQUEFYING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    /** The essentia end goes against the clicked block, unless that block is one for fluids. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        BlockPos against = context.getClickedPos().relative(clicked.getOpposite());
        Level level = context.getLevel();
        boolean fluids = !(level.getBlockEntity(against) instanceof IEssentiaTransport)
                && level.getCapability(Capabilities.FluidHandler.BLOCK, against, clicked) != null;
        return defaultBlockState().setValue(FACING, fluids ? clicked : clicked.getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssentiaTransfuserBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CCEssentia.TRANSFUSER_BE.get(), EssentiaTransfuserBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockState switched = state.cycle(LIQUEFYING);
            level.setBlock(pos, switched, UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, switched.getValue(LIQUEFYING) ? 0.6f : 0.5f);
            player.displayClientMessage(Component.translatable(switched.getValue(LIQUEFYING)
                    ? "thaumcraftcreate.transfuser.liquefying" : "thaumcraftcreate.transfuser.precipitating"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The fluid end moves when the block is turned, and pipes remember what they found there. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState.is(this)) level.invalidateCapabilities(pos);
    }

    /** What is left inside leaks into the aura, as with an alembic. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof EssentiaTransfuserBlockEntity te
                && te.getPoints() > 0) {
            AuraHelper.polluteAura(level, pos, te.getPoints(), true);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof EssentiaTransfuserBlockEntity te ? te.getComparatorLevel() : 0;
    }
}
