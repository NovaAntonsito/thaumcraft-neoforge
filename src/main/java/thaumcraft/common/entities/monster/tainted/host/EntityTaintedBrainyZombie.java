package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The free brain: it has climbed out of the skull on legs and drives the body with its nerves. Its special attack is the
 * puppet: the brain rises beating, lashes its nerves at the marked circle, lifts whoever is there, shakes them about and
 * slams them on the floor. One good blow to the zombie cuts the nerves.
 */
public class EntityTaintedBrainyZombie extends EntityTaintedHost {
    public static final int LASH = 2;
    public static final int PUPPET = 3;
    public static final int SLAM = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int LASH_TICKS = 6;
    public static final int PUPPET_TICKS = 26;
    /** Ticks the victim takes to hit the floor. */
    public static final int FALL_TICKS = 4;
    private static final int SLAM_TICKS = 16;
    private static final int STAGGER_TICKS = 25;
    private static final double HEIGHT = 1.4;
    private static final double SWING = 1.1;
    public static final float RADIUS = 1.5f;
    /** The damage that cuts the nerves. */
    public static final float LET_GO = 4.0f;

    private Vec3 spot = Vec3.ZERO;

    public EntityTaintedBrainyZombie(EntityType<? extends EntityTaintedBrainyZombie> type, Level world) {
        super(type, world);
        xpReward = 10;
    }

    /** An angry zombie with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 38.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 3.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < 49.0 && target.onGround() && Math.abs(target.getY() - getY()) < 2.5 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        spot = target.position();
        face(spot);
        setAim(spot.subtract(position()).add(0.0, target.getBbHeight() * 0.7, 0.0));
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS + LASH_TICKS);
        playSound(SoundsTC.TAINTED_BRAINY_ZOMBIE_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(LASH);
                    playSound(SoundsTC.TAINTED_BRAINY_ZOMBIE_LASH.get(), 1.2f, 1.0f);
                }
            }
            case LASH -> {
                if (ticks >= LASH_TICKS) {
                    grab();
                }
            }
            case PUPPET, SLAM -> {
                LivingEntity victim = getCaught();
                if (victim == null || !canHit(victim) || distanceToSqr(victim) > 144.0) {
                    letGo(STAGGER);
                } else if (phase == PUPPET) {
                    puppet(ticks, victim);
                } else {
                    slam(ticks, victim);
                }
            }
            default -> {
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void grab() {
        LivingEntity caught = null;
        for (LivingEntity e : victimsInCircle(spot, RADIUS)) {
            if (canCarry(e) && hasLineOfSight(e) && (caught == null || e == getTarget())) {
                caught = e;
            }
        }
        // A raised shield stops the nerves.
        if (caught != null && strikeClinging(caught, 0.3f)) {
            setCaught(caught);
            resetSuffered();
            hold(caught, false);
            setPhase(PUPPET);
        } else {
            setPhase(STAGGER);
        }
    }

    private void puppet(int ticks, LivingEntity victim) {
        if (getSuffered() >= LET_GO) {
            letGo(STAGGER);
            return;
        }
        if (ticks >= PUPPET_TICKS) {
            setPhase(SLAM);
            return;
        }
        hold(victim, false);
        // Up, and from side to side of where it was caught.
        Vec3 out = spot.subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
        double up = HEIGHT * Math.min(1.0, ticks / 7.0);
        double side = SWING * Mth.sin(ticks * 0.42f) * Math.min(1.0, ticks / 7.0);
        carry(victim, spot.add(out.z * side, up, -out.x * side), Vec3.ZERO, 0.7);
        if (ticks % 9 == 8) {
            strikeClinging(victim, 0.25f);
            playSound(SoundsTC.TAINTED_BRAINY_ZOMBIE_JERK.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    private void slam(int ticks, LivingEntity victim) {
        hold(victim, true);
        victim.fallDistance = 0.0f;
        if (ticks < FALL_TICKS) {
            victim.setDeltaMovement(0.0, -0.9, 0.0);
            victim.hurtMarked = true;
        } else if (ticks == FALL_TICKS) {
            strikeClinging(victim, 0.8f);
            groundParticles(victim.position(), 30, 0.6, 0.25);
            playSound(SoundsTC.TAINTED_BRAINY_ZOMBIE_SLAM.get(), 1.2f, 1.0f);
        } else if (ticks >= SLAM_TICKS) {
            letGo(IDLE);
        }
    }

    private void letGo(int next) {
        LivingEntity victim = getCaught();
        if (victim != null) {
            release(victim);
        }
        setCaught(null);
        setPhase(next);
    }

    /** The nerves are drawn along with the body, however far they reach. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getPhase() == IDLE ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(7.0);
    }

    @Override
    protected int getSpecialCooldown() {
        return 150 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN, LASH, PUPPET -> 1.0f;
            case SLAM -> 0.7f;
            case STAGGER -> 0.3f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_BRAINY_ZOMBIE_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_BRAINY_ZOMBIE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_BRAINY_ZOMBIE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ZOMBIE_STEP, 0.15f, 0.8f);
    }
}
