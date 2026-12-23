package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The spider with arms: its abdomen is a mouth that human arms reach out of. Its special attack is the leap and
 * beating: it crouches, leaps onto the marked circle, knocks down whoever is there and beats them with the arms of its
 * back, then hops away. It always lands on the circle, so leaving it dodges everything.
 */
public class EntityTaintedSpider extends EntityTaintedHost {
    public static final int LEAP = 2;
    public static final int BEAT = 3;
    public static final int BACK_OFF = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 22;
    public static final int LEAP_TICKS = 10;
    public static final int BEAT_EVERY = 7;
    public static final int BEAT_TICKS = BEAT_EVERY * 4 + 2;
    private static final int BACK_OFF_TICKS = 12;
    private static final int STAGGER_TICKS = 25;
    private static final double LEAP_HEIGHT = 1.3;
    public static final float RADIUS = 1.6f;

    private Vec3 from = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private LivingEntity victim;

    public EntityTaintedSpider(EntityType<? extends EntityTaintedSpider> type, Level world) {
        super(type, world);
    }

    /** A spider with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.5);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 2.25 && d < 49.0 && target.onGround() && Math.abs(target.getY() - getY()) < 2.0
                && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        spot = target.position();
        victim = null;
        face(spot);
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS + LEAP_TICKS);
        playGore(1.0f);
        playSound(SoundEvents.SPIDER_AMBIENT, 1.2f, 0.5f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        switch (phase) {
            case WARN -> {
                stand();
                if (ticks >= WARN_TICKS) {
                    from = position();
                    setPhase(LEAP);
                    leap(0);
                    playSound(SoundEvents.SPIDER_HURT, 1.0f, 0.6f);
                }
            }
            case LEAP -> {
                if (ticks >= LEAP_TICKS) {
                    land();
                } else {
                    leap(ticks);
                }
            }
            case BEAT -> beat(ticks);
            case BACK_OFF -> {
                if (ticks >= BACK_OFF_TICKS && onGround()) {
                    setPhase(IDLE);
                }
            }
            default -> {
                stand();
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    /** One step along the arc that ends on the mark, whatever slowed the last one down. */
    private void leap(int tick) {
        double k = (tick + 1.0) / LEAP_TICKS;
        Vec3 next = from.lerp(spot, k).add(0.0, LEAP_HEIGHT * 4.0 * k * (1.0 - k), 0.0);
        setDeltaMovement(next.subtract(position()));
        fallDistance = 0.0f;
    }

    private void land() {
        stand();
        groundParticles(position(), 25, 0.8, 0.2);
        playSound(SoundEvents.GENERIC_BIG_FALL, 1.0f, 0.7f);
        for (LivingEntity e : victimsInCircle(spot, RADIUS)) {
            // Held first, so that the blow does not push it out of reach. A shield saves from the beating too.
            boolean chosen = victim == null || e == getTarget();
            if (chosen) {
                hold(e, true);
            }
            if (strike(e, 1.0f) && chosen) {
                if (victim != null) {
                    release(victim);
                }
                victim = e;
            } else if (chosen) {
                release(e);
            }
        }
        // It may have hit a wall on the way: no beating from afar.
        if (victim != null && victim.isAlive() && distanceToSqr(victim) < 9.0) {
            hold(victim, true);
            setPhase(BEAT);
        } else {
            victim = null;
            setPhase(STAGGER);
        }
    }

    private void beat(int ticks) {
        stand();
        if (victim == null || !victim.isAlive() || !canHit(victim) || distanceToSqr(victim) > 9.0) {
            if (victim != null) {
                release(victim);
            }
            setPhase(STAGGER);
            return;
        }
        if (ticks >= BEAT_TICKS) {
            release(victim);
            Vec3 away = position().subtract(victim.position()).multiply(1.0, 0.0, 1.0);
            away = away.horizontalDistanceSqr() < 0.01 ? getLookAngle().scale(-1.0) : away.normalize();
            setDeltaMovement(away.x * 0.7, 0.35, away.z * 0.7);
            setPhase(BACK_OFF);
            return;
        }
        hold(victim, true);
        if (distanceToSqr(victim) > 0.25) {
            face(victim.position());
        }
        if (ticks > 0 && ticks % BEAT_EVERY == 0) {
            strike(victim, 0.6f);
            playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 0.7f + random.nextFloat() * 0.2f);
        }
    }

    /** Held and holder share the place: they do not push each other. */
    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {
        if (other != victim || getPhase() != BEAT) {
            super.doPush(other);
        }
    }

    @Override
    protected int getSpecialCooldown() {
        return 120 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN -> 0.45f;
            case LEAP -> 0.7f;
            case BEAT -> 1.0f;
            default -> 0.2f;
        };
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motion) {
        if (!state.is(Blocks.COBWEB)) {
            super.makeStuckInBlock(state, motion);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.15f, 0.8f);
    }
}
