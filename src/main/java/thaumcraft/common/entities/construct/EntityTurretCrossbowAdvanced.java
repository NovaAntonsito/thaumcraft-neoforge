package thaumcraft.common.entities.construct;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.container.ContainerTurretAdvanced;

/**
 * Port of EntityTurretCrossbowAdvanced: sturdier, faster, and its owner chooses what it shoots: animals, mobs,
 * players. "Friendly" turns the filter around: of those, it only shoots the owner's allies and pets.
 */
public class EntityTurretCrossbowAdvanced extends EntityTurretCrossbow {
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(EntityTurretCrossbowAdvanced.class, EntityDataSerializers.BYTE);
    private static final int ANIMAL = 0;
    private static final int MOB = 1;
    private static final int PLAYER = 2;
    private static final int FRIENDLY = 3;

    public EntityTurretCrossbowAdvanced(EntityType<? extends EntityTurretCrossbowAdvanced> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityTurretCrossbow.createAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ARMOR, 8.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new RangedAttackGoal(this, 0.0, 20, 40, 24.0f));
        goalSelector.addGoal(2, new WatchTargetGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestValidTargetGoal(this));
    }

    /** A new turret shoots mobs. */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLAGS, (byte) (1 << MOB));
    }

    private boolean getFlag(int bit) {
        return (entityData.get(FLAGS) & 1 << bit) != 0;
    }

    private void setFlag(int bit, boolean on) {
        byte flags = entityData.get(FLAGS);
        entityData.set(FLAGS, (byte) (on ? flags | 1 << bit : flags & ~(1 << bit)));
        setTarget(null);
    }

    public boolean getTargetAnimal() {
        return getFlag(ANIMAL);
    }

    public void setTargetAnimal(boolean on) {
        setFlag(ANIMAL, on);
    }

    public boolean getTargetMob() {
        return getFlag(MOB);
    }

    public void setTargetMob(boolean on) {
        setFlag(MOB, on);
    }

    public boolean getTargetPlayer() {
        return getFlag(PLAYER);
    }

    /** With PvP off in the server it cannot be switched on. */
    public void setTargetPlayer(boolean on) {
        setFlag(PLAYER, on && isPvpAllowed());
    }

    public boolean getTargetFriendly() {
        return getFlag(FRIENDLY);
    }

    public void setTargetFriendly(boolean on) {
        setFlag(FRIENDLY, on);
    }

    private boolean isPvpAllowed() {
        return level().getServer() == null || level().getServer().isPvpAllowed();
    }

    /** canAttackClass and isGoodTarget of the original. Never its owner. */
    public boolean isValidTarget(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || !entity.canBeSeenAsEnemy() || isOwner(entity)) {
            return false;
        }
        boolean kind;
        if (entity instanceof Player) {
            kind = getTargetPlayer() && isPvpAllowed();
        } else if (entity instanceof Enemy) {
            kind = getTargetMob();
        } else {
            // What implemented IAnimals in 1.12.
            kind = getTargetAnimal() && (entity instanceof Animal || entity instanceof WaterAnimal || entity instanceof AmbientCreature
                    || entity instanceof AbstractGolem);
        }
        return kind && isFriend(entity) == getTargetFriendly();
    }

    private boolean isFriend(LivingEntity entity) {
        return isAlliedTo(entity) || getOwnerUUID() != null && entity instanceof OwnableEntity pet && getOwnerUUID().equals(pet.getOwnerUUID());
    }

    /** The original dropped its allies every tick even when told to shoot them. */
    @Override
    protected boolean mustSpare(LivingEntity target) {
        if (target instanceof Player && !isPvpAllowed()) {
            return true;
        }
        return getTargetFriendly() ? isOwner(target) : super.mustSpare(target);
    }

    @Override
    protected double getHeaviness() {
        return 15.0;
    }

    @Override
    protected Item getPlacer() {
        return ConfigItems.turretAdvanced.get();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ContainerTurretAdvanced(id, inventory, this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("targets", entityData.get(FLAGS));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("targets")) {
            entityData.set(FLAGS, tag.getByte("targets"));
        }
    }

    /** EntityAINearestValidTarget: the closest thing it sees that isValidTarget, allies included. */
    private static class NearestValidTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
        private final EntityTurretCrossbowAdvanced turret;
        private int unseenTicks;

        NearestValidTargetGoal(EntityTurretCrossbowAdvanced turret) {
            super(turret, LivingEntity.class, 5, true, false, null);
            this.turret = turret;
            // Not "for combat", which rules allies out: isValidTarget does that check.
            targetConditions = TargetingConditions.forNonCombat().range(getFollowDistance()).selector(turret::isValidTarget);
        }

        @Override
        public void start() {
            super.start();
            unseenTicks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = turret.getTarget();
            double range = getFollowDistance();
            if (target == null || !turret.isValidTarget(target) || turret.distanceToSqr(target) > range * range) {
                return false;
            }
            if (turret.getSensing().hasLineOfSight(target)) {
                unseenTicks = 0;
                return true;
            }
            return ++unseenTicks <= reducedTickDelay(unseenMemoryTicks);
        }
    }
}
