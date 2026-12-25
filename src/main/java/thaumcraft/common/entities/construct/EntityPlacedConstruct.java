package thaumcraft.common.entities.construct;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the turrets and the arcane bore share, which the original repeats in each: they stand where they were put, hold
 * one stack, open a window for their owner and go back to being an item when their owner sneak-clicks them.
 */
public abstract class EntityPlacedConstruct extends EntityOwnedConstruct {
    protected EntityPlacedConstruct(EntityType<? extends EntityPlacedConstruct> type, Level level) {
        super(type, level);
    }

    /** The item that places it. */
    protected abstract Item getPlacer();

    protected abstract AbstractContainerMenu createMenu(int id, Inventory inventory);

    /** How many times less it moves sideways. */
    protected abstract double getHeaviness();

    /** The rail it is on, standing or in a cart. */
    @Nullable
    protected BlockState getRail() {
        BlockPos pos = blockPosition();
        BlockState below = level().getBlockState(pos.below());
        BlockState state = BaseRailBlock.isRail(below) ? below : level().getBlockState(pos);
        return BaseRailBlock.isRail(state) ? state : null;
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        super.move(type, new Vec3(pos.x / getHeaviness(), pos.y, pos.z / getHeaviness()));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        setYRot(getYRot() + (float) (random.nextGaussian() * 45.0));
        setXRot(getXRot() + (float) (random.nextGaussian() * 20.0));
        return super.hurt(source, amount);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        super.knockback(strength, x, z);
        Vec3 motion = getDeltaMovement();
        if (motion.y > 0.1) {
            setDeltaMovement(motion.x, 0.1, motion.z);
        }
    }

    /** What it holds always drops. */
    @Override
    public void die(DamageSource cause) {
        boolean first = !dead;
        super.die(cause);
        if (first && dead && !level().isClientSide) {
            dropHeldItem();
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || !isOwner(player)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            if (player.isShiftKeyDown()) {
                pickUp(getPlacer());
            } else {
                player.openMenu(new SimpleMenuProvider((id, inventory, p) -> createMenu(id, inventory), getDisplayName()),
                        buf -> buf.writeVarInt(getId()));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
