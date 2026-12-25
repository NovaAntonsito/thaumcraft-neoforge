package thaumcraft.common.entities.monster.tainted.host;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The larva vex: a grub with its spine out, whose whole head is the bite. The evoker of maws calls them, and those wither
 * after a while. Its special attack is the drill: it curls up in the air, goes through the marked lane, turns, marks
 * another towards wherever its target is by then, and goes through that too. A wall stops it and leaves it dizzy.
 */
public class EntityTaintedVex extends EntityTaintedFlier {
    public static final int DRILL = 2;
    /** The second warning, shorter. */
    public static final int TURN = 3;
    public static final int RETURN = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int TURN_TICKS = 20;
    public static final int DRILL_TICKS = 9;
    private static final int STAGGER_TICKS = 25;
    public static final float WIDTH = 1.4f;
    private static final double BEYOND = 4.0;
    private static final double REACH = 9.0;

    private Vec3 dir = Vec3.ZERO;
    private double length;
    /** How high it goes through. */
    private double height;
    private final Set<LivingEntity> pierced = new HashSet<>();
    @Nullable
    private UUID ownerId;
    /** Ticks left to live, for those an evoker called. */
    private int life;

    public EntityTaintedVex(EntityType<? extends EntityTaintedVex> type, Level world) {
        super(type, world);
        xpReward = 3;
    }

    /** A vex with twice the health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 28.0).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected double circleHeight() {
        return 2.4;
    }

    @Override
    protected double circleRadius() {
        return 3.5;
    }

    public void setOwner(EntityTaintedEvoker owner) {
        ownerId = owner.getUUID();
        life = 20 * (30 + random.nextInt(30));
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && ownerId != null && --life <= 0) {
            life = 20;
            hurt(damageSources().starve(), 2.0f);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
            tag.putInt("Life", life);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            ownerId = tag.getUUID("Owner");
            life = tag.getInt("Life");
        }
    }

    // ---- The attack ----

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = target.position().subtract(position()).horizontalDistance();
        double up = getY() - target.getY();
        return target.onGround() && d > 1.5 && d < REACH && up > -1.0 && up < 5.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        aimAt(target, WARN_TICKS);
        playSound(SoundsTC.TAINTED_VEX_WARN.get(), 1.4f, 1.0f);
    }

    /** Fixes the lane, from here through the target and beyond, and marks it. */
    private void aimAt(LivingEntity target, int ticks) {
        Vec3 way = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        dir = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0f, getYRot()) : way.normalize();
        length = Math.min(way.length(), REACH) + BEYOND;
        height = target.getY() + Math.min(0.9, target.getBbHeight() * 0.5);
        pierced.clear();
        face(position().add(dir));
        setXRot(0.0f);
        mark(PacketFXTelegraph.Shape.LANE, new Vec3(getX(), target.getY(), getZ()), getYRot(), (float) length, WIDTH, ticks);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        switch (phase) {
            case WARN, TURN -> {
                // Down to the height of the drill, and still.
                setDeltaMovement(0.0, Mth.clamp((height - getY()) * 0.3, -0.4, 0.4), 0.0);
                if (ticks >= (phase == WARN ? WARN_TICKS : TURN_TICKS)) {
                    setPhase(phase == WARN ? DRILL : RETURN);
                    playSound(SoundsTC.TAINTED_VEX_DRILL.get(), 1.2f, phase == WARN ? 1.0f : 1.1f);
                    drill();
                }
            }
            case DRILL, RETURN -> {
                if (horizontalCollision) {
                    playSound(SoundsTC.TAINTED_VEX_HIT.get(), 1.0f, 0.7f);
                    setPhase(STAGGER);
                } else if (ticks < DRILL_TICKS) {
                    drill();
                } else {
                    setDeltaMovement(Vec3.ZERO);
                    LivingEntity target = getTarget();
                    if (phase == DRILL && target != null && canHit(target) && distanceToSqr(target) < 196.0) {
                        setPhase(TURN);
                        aimAt(target, TURN_TICKS);
                        playSound(SoundsTC.TAINTED_VEX_WARN.get(), 1.2f, 1.4f);
                    } else {
                        setPhase(STAGGER);
                    }
                }
            }
            default -> {
                setDeltaMovement(0.0, 0.03 * Mth.sin(ticks * 0.4f), 0.0);
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    /** One step along the lane, through whoever is in it. */
    private void drill() {
        Vec3 step = dir.scale(length / DRILL_TICKS);
        setDeltaMovement(step);
        double grow = (WIDTH - getBbWidth()) / 2.0;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(step).inflate(1.0), this::canHit)) {
            Vec3 to = e.position().subtract(position());
            double half = e.getBbWidth() / 2.0;
            double along = to.x * dir.x + to.z * dir.z;
            double across = Math.abs(to.x * dir.z - to.z * dir.x);
            if (along > -half && along < step.length() + half && across <= grow + (getBbWidth() / 2.0) + half
                    && e.getY() < getY() + getBbHeight() && e.getBoundingBox().maxY > getY() && hasLineOfSight(e) && pierced.add(e)
                    && strike(e, 0.9f)) {
                playSound(SoundsTC.TAINTED_VEX_HIT.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
            }
        }
    }

    @Override
    public boolean isWarning() {
        return super.isWarning() || getPhase() == TURN;
    }

    /** It goes through bodies. */
    @Override
    public boolean isPushable() {
        return getPhase() == IDLE && super.isPushable();
    }

    @Override
    protected int getSpecialCooldown() {
        return 90 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return getPhase() == TURN ? TURN_TICKS : WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN, TURN -> 0.3f;
            case DRILL, RETURN -> 1.0f;
            case STAGGER -> 0.6f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_VEX_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_VEX_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_VEX_DEATH.get();
    }
}
