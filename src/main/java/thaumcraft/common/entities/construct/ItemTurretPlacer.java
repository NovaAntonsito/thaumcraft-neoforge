package thaumcraft.common.entities.construct;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of ItemTurretPlacer: a packed construct, one item for each kind (they were metadata 0-2). */
public class ItemTurretPlacer extends Item {
    private final Supplier<? extends EntityType<? extends EntityOwnedConstruct>> construct;

    public ItemTurretPlacer(Supplier<? extends EntityType<? extends EntityOwnedConstruct>> construct, Properties properties) {
        super(properties);
        this.construct = construct;
    }

    /** Before the block's own click, so it can go on top of a dispenser. It needs two free blocks with nothing in them. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() == Direction.DOWN) {
            return InteractionResult.PASS;
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockPos pos = place.getClickedPos();
        BlockPos above = pos.above();
        if (!player.mayUseItemAt(pos, context.getClickedFace(), stack)
                || !isFree(level, pos, place) || !isFree(level, above, place)
                || !level.getEntities(null, new AABB(pos).expandTowards(0.0, 1.0, 0.0)).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            EntityOwnedConstruct entity = construct.get().create(server);
            if (entity == null) {
                return InteractionResult.PASS;
            }
            level.removeBlock(pos, false);
            level.removeBlock(above, false);
            entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0f, 0.0f);
            // Before it joins the world: without this it vanishes on its first tick.
            entity.setOwned(true);
            entity.setValidSpawn();
            entity.setOwnerId(player.getUUID());
            entity.onPlacedBy(player);
            server.addFreshEntity(entity);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.75f, 0.8f);
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean isFree(Level level, BlockPos pos, BlockPlaceContext place) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced(BlockPlaceContext.at(place, pos, place.getClickedFace()));
    }
}
