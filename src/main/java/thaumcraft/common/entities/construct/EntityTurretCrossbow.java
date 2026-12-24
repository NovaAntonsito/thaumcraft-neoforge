package thaumcraft.common.entities.construct;

import java.util.EnumSet;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.blocks.devices.BlockActivatorRail;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerTurretBasic;
import thaumcraft.common.lib.SoundsTC;

/**
 * Port of EntityTurretCrossbow: a crossbow on a tripod that shoots the hostile mobs it sees. It spends the arrows in
 * its hand, takes more from an upward dispenser right below, and an arcane activator rail switches it on and off.
 */
public class EntityTurretCrossbow extends EntityOwnedConstruct implements RangedAttackMob {
    private static final byte EVENT_SHOOT = 16;
    private static final byte EVENT_LOAD = 17;
    private static final int LOAD_TICKS = 10;

    private int loadProgressInt;
    private boolean isLoadInProgress;
    private float loadProgress;
    private float prevLoadProgress;

    public EntityTurretCrossbow(EntityType<? extends EntityTurretCrossbow> type, Level level) {
        super(type, level);
    }

    /** getTotalArmorValue of the original is the armor attribute here. */
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.ARMOR, 2.0).add(Attributes.STEP_HEIGHT, 0.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new RangedAttackGoal(this, 0.0, 20, 60, 24.0f));
        goalSelector.addGoal(2, new WatchTargetGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> e instanceof Enemy && !e.isInvisible()));
    }

    /** It never walks: without a path the goals only aim. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected boolean canUpdatePath() {
                return false;
            }
        };
    }

    // ---- Shooting ----

    @Override
    public void performRangedAttack(LivingEntity target, float range) {
        ItemStack ammo = getMainHandItem();
        if (!(ammo.getItem() instanceof ArrowItem arrowItem)) {
            return;
        }
        AbstractArrow arrow = arrowItem.createArrow(level(), ammo, this, null);
        arrow.setBaseDamage(2.25 + range * 2.0f + random.nextGaussian() * 0.25);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        // It leaves from the back of the crossbow, or ahead of the cart when riding one.
        Vec3 look = getViewVector(1.0f);
        Vec3 from = arrow.position();
        Vec3 start = from.add(look.scale(isPassenger() ? 1.75 : -0.9));
        // With a wall there the arrow would start inside it, so then it leaves from the middle.
        if (level().clip(new ClipContext(from, start, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
            arrow.setPos(start);
        }
        double dx = target.getX() - getX();
        double dy = target.getBoundingBox().minY + target.getEyeHeight() + range * range * 3.0f - arrow.getY();
        double dz = target.getZ() - getZ();
        arrow.shoot(dx, dy, dz, 2.0f, 2.0f);
        level().addFreshEntity(arrow);
        level().broadcastEntityEvent(this, EVENT_SHOOT);
        playSound(SoundEvents.ARROW_SHOOT, 1.0f, 1.0f / (random.nextFloat() * 0.4f + 0.8f));
        ammo.shrink(1);
        if (ammo.isEmpty()) {
            setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    /** Takes a whole stack of arrows from a dispenser (or dropper) facing up right below. */
    private void reload() {
        BlockPos pos = blockPosition().below();
        if (!(level().getBlockEntity(pos) instanceof DispenserBlockEntity dispenser)
                || dispenser.getBlockState().getValue(DispenserBlock.FACING) != Direction.UP) {
            return;
        }
        for (int a = 0; a < dispenser.getContainerSize(); ++a) {
            ItemStack stack = dispenser.getItem(a);
            if (stack.getItem() instanceof ArrowItem) {
                setItemInHand(InteractionHand.MAIN_HAND, dispenser.removeItem(a, stack.getCount()));
                playSound(SoundsTC.TICKS.get(), 1.0f, 1.0f);
                level().broadcastEntityEvent(this, EVENT_LOAD);
                break;
            }
        }
    }

    // ---- Ticking ----

    @Override
    public void baseTick() {
        prevLoadProgress = loadProgress;
        if (!level().isClientSide && isAlive() && getMainHandItem().isEmpty()) {
            reload();
        }
        super.baseTick();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            updateSwingTime();
            updateLoadProgress();
            return;
        }
        if (getTarget() != null && !getTarget().isAlive()) {
            setTarget(null);
        }
        setYRot(getYHeadRot());
        if (tickCount % 80 == 0) {
            heal(1.0f);
        }
        BlockState rail = getRail(this);
        if (rail != null && rail.getBlock() instanceof BlockActivatorRail) {
            setNoAi(rail.getValue(BlockActivatorRail.POWERED));
        }
    }

    /** The rail a construct is on, standing or in a cart. */
    @Nullable
    static BlockState getRail(EntityOwnedConstruct construct) {
        BlockPos pos = construct.blockPosition();
        BlockState below = construct.level().getBlockState(pos.below());
        BlockState state = BaseRailBlock.isRail(below) ? below : construct.level().getBlockState(pos);
        return BaseRailBlock.isRail(state) ? state : null;
    }

    private void updateLoadProgress() {
        if (isLoadInProgress && ++loadProgressInt < LOAD_TICKS) {
            loadProgress = loadProgressInt / (float) LOAD_TICKS;
        } else {
            isLoadInProgress = false;
            loadProgressInt = 0;
            loadProgress = 0.0f;
        }
    }

    /** From 0 to 1 while the loading arm moves (client only). */
    public float getLoadProgress(float partialTicks) {
        float f = loadProgress - prevLoadProgress;
        if (f < 0.0f) {
            ++f;
        }
        return prevLoadProgress + f * partialTicks;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_SHOOT) {
            if (!swinging) {
                swingTime = -1;
                swinging = true;
            }
        } else if (id == EVENT_LOAD) {
            if (!isLoadInProgress) {
                loadProgressInt = -1;
                isLoadInProgress = true;
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- Being hit and moved ----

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

    /** How many times less it moves sideways. */
    protected double getHeaviness() {
        return 20.0;
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        super.move(type, new Vec3(pos.x / getHeaviness(), pos.y, pos.z / getHeaviness()));
    }

    @Override
    public int getMaxHeadXRot() {
        return 20;
    }

    // ---- The owner ----

    /** Whatever arrows it had left always drop. */
    @Override
    public void die(DamageSource cause) {
        boolean first = !dead;
        super.die(cause);
        if (first && dead && !level().isClientSide) {
            dropHeldItem();
        }
    }

    protected Item getPlacer() {
        return ConfigItems.turretBasic.get();
    }

    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ContainerTurretBasic(id, inventory, this);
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

    /** Aims at the target when not shooting, and for a while after losing it (EntityAIWatchTarget). */
    protected static class WatchTargetGoal extends Goal {
        private final PathfinderMob watcher;
        @Nullable
        private LivingEntity closest;
        private int lookTime;

        protected WatchTargetGoal(PathfinderMob watcher) {
            this.watcher = watcher;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (watcher.getTarget() != null) {
                closest = watcher.getTarget();
            }
            return closest != null;
        }

        @Override
        public boolean canContinueToUse() {
            double range = watcher.getAttributeValue(Attributes.FOLLOW_RANGE);
            return closest != null && closest.isAlive() && watcher.distanceToSqr(closest) <= range * range && lookTime > 0;
        }

        @Override
        public void start() {
            lookTime = 40 + watcher.getRandom().nextInt(40);
        }

        @Override
        public void stop() {
            closest = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            watcher.getLookControl().setLookAt(closest, 10.0f, watcher.getMaxHeadXRot());
            --lookTime;
        }
    }
}
