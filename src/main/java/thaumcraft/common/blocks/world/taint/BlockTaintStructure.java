package thaumcraft.common.blocks.world.taint;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.taint.TaintStructure;
import thaumcraft.common.taint.TaintTerrain;
import thaumcraft.common.tiles.taint.TileTaintStructure;

/**
 * The core of a taint structure: its weak spot. {@link TileTaintStructure} does the work and draws the moving parts.
 * Breaking it brings the structure down and drops flux crystals. The core of the heart cannot be broken while its
 * heart beats. Placed by hand, the structure grows at once on that spot.
 */
public class BlockTaintStructure extends Block implements EntityBlock, ITaintBlock {
    public final TaintStructure kind;

    public BlockTaintStructure(TaintStructure kind) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(6.0f, 60.0f).sound(SoundsTC.SOUND_TYPE_GORE)
                .pushReaction(PushReaction.BLOCK).lightLevel(s -> 9));
        this.kind = kind;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileTaintStructure(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != thaumcraft.common.registry.TCBlockEntities.TAINT_STRUCTURE.get()) return null;
        BlockEntityTicker<TileTaintStructure> ticker = level.isClientSide ? TileTaintStructure::clientTick : TileTaintStructure::serverTick;
        return (BlockEntityTicker<T>) ticker;
    }

    @Override
    public void die(Level world, BlockPos pos, BlockState state) {
        world.destroyBlock(pos, false);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TileTaintStructure tile && tile.isProtected()) return 0.0f;
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        return level.getBlockEntity(pos) instanceof TileTaintStructure tile && tile.isProtected() ? 3600000.0f
                : super.getExplosionResistance(state, level, pos, explosion);
    }

    /** The clicked spot is the origin: the blueprint grows there and the core goes to its place in it. */
    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!(world instanceof ServerLevel)) return;
        // Blueprints face south; turn them towards whoever places them.
        Rotation rotation = placer == null ? Rotation.NONE : switch (placer.getDirection()) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        BlockPos core = kind.coreAt(pos, rotation);
        if (!core.equals(pos)) world.removeBlock(pos, false);
        for (TaintStructure.Piece piece : kind.pieces) {
            TaintTerrain.placePiece(world, pos, rotation, piece, true);
        }
        world.setBlockAndUpdate(core, state);
        if (world.getBlockEntity(core) instanceof TileTaintStructure tile) tile.setUp(rotation, null);
    }

    @Override
    protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !world.isClientSide && world.getBlockEntity(pos) instanceof TileTaintStructure tile) {
            super.onRemove(state, world, pos, newState, isMoving);
            tile.collapse((ServerLevel) world);
            return;
        }
        super.onRemove(state, world, pos, newState, isMoving);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(ConfigItems.crystalEssence.get().makeCrystal(Aspect.FLUX, 1 + kind.tier + params.getLevel().random.nextInt(2)));
    }
}
