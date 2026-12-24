package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The digesting slime: what it ate still floats inside and bites. Its special attack is swallow and spit: it flattens
 * and trembles, leaps onto the marked circle, and whoever is there ends up inside, without air, being digested until it
 * is spat out. Enough damage to the slime, from inside or outside, makes it spit early.
 */
public class EntityTaintedSlime extends EntityTaintedHost {
    public static final int LEAP = 2;
    public static final int DIGEST = 3;
    public static final int SPIT = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int LEAP_TICKS = 11;
    public static final int BITE_EVERY = 11;
    public static final int DIGEST_TICKS = BITE_EVERY * 4;
    private static final int SPIT_TICKS = 16;
    private static final int STAGGER_TICKS = 25;
    private static final double LEAP_HEIGHT = 1.9;
    public static final float RADIUS = 1.6f;
    /** The damage that makes it let go. */
    public static final float LET_GO = 6.0f;

    private Vec3 from = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private LivingEntity victim;
    private float hurtWhileFull;

    /** Client only: how flat (below 0) or tall (above 0) it is, as in the vanilla slime. */
    private float squish;
    private float squishO;
    private float squishTarget;
    private boolean wasOnGround;

    public EntityTaintedSlime(EntityType<? extends EntityTaintedSlime> type, Level world) {
        super(type, world);
        moveControl = new HopControl();
        xpReward = 12;
    }

    /** A big slime with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.45)
                .add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    /** It goes where the paths say, but in hops, like any slime. */
    private class HopControl extends MoveControl {
        private int rest;

        HopControl() {
            super(EntityTaintedSlime.this);
        }

        @Override
        public void tick() {
            if (operation != Operation.MOVE_TO) {
                mob.setZza(0.0f);
                return;
            }
            operation = Operation.WAIT;
            float yaw = (float) (Mth.atan2(wantedZ - mob.getZ(), wantedX - mob.getX()) * Mth.RAD_TO_DEG) - 90.0f;
            mob.setYRot(rotlerp(mob.getYRot(), yaw, 90.0f));
            mob.yBodyRot = mob.getYRot();
            if (!mob.onGround()) {
                mob.setSpeed((float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
            } else if (--rest <= 0) {
                rest = 8 + random.nextInt(8);
                mob.setSpeed((float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
                mob.getJumpControl().jump();
                playSound(SoundsTC.TAINTED_SLIME_HOP.get(), 0.6f, 0.9f + random.nextFloat() * 0.2f);
            } else {
                mob.setSpeed(0.0f);
            }
        }
    }

    // ---- The attack ----

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d < 49.0 && target.onGround() && Math.abs(target.getY() - getY()) < 2.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        spot = target.position();
        victim = null;
        hurtWhileFull = 0.0f;
        face(spot);
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS + LEAP_TICKS);
        playSound(SoundsTC.TAINTED_SLIME_WARN.get(), 1.5f, 1.0f);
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
                    playSound(SoundsTC.TAINTED_SLIME_LEAP.get(), 1.2f, 1.0f);
                }
            }
            case LEAP -> {
                if (ticks >= LEAP_TICKS) {
                    land();
                } else {
                    leap(ticks);
                }
            }
            case DIGEST -> digest(ticks);
            default -> {
                stand();
                if (ticks >= (phase == SPIT ? SPIT_TICKS : STAGGER_TICKS)) {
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
        groundParticles(position(), 30, 1.0, 0.2);
        playSound(SoundsTC.TAINTED_SLIME_SWALLOW.get(), 1.2f, 1.0f);
        for (LivingEntity e : victimsInCircle(spot, RADIUS)) {
            // One fits, unless it is too big or stops the fall with a shield. The others are only crushed.
            if (strikeClinging(e, 0.5f) && e.isAlive() && fits(e) && (victim == null || e == getTarget())) {
                victim = e;
            }
        }
        if (victim != null && distanceToSqr(victim) < 9.0) {
            hold(victim, false);
            setPhase(DIGEST);
        } else {
            victim = null;
            setPhase(STAGGER);
        }
    }

    private boolean fits(LivingEntity e) {
        return e.getBbWidth() < getBbWidth() && e.getBbHeight() <= getBbHeight() && !e.isPassenger();
    }

    private void digest(int ticks) {
        stand();
        if (victim == null || !victim.isAlive() || !canHit(victim) || distanceToSqr(victim) > 9.0) {
            if (victim != null) {
                release(victim);
                victim = null;
            }
            setPhase(STAGGER);
            return;
        }
        if (ticks >= DIGEST_TICKS || hurtWhileFull >= LET_GO) {
            spit();
            return;
        }
        hold(victim, false);
        Vec3 pull = position().subtract(victim.position());
        if (pull.horizontalDistanceSqr() > 0.04) {
            victim.setDeltaMovement(pull.x * 0.4, victim.getDeltaMovement().y, pull.z * 0.4);
            victim.hurtMarked = true;
        }
        // There is no air inside: the bubbles run out as it is digested.
        victim.setAirSupply(Math.min(victim.getAirSupply(), victim.getMaxAirSupply() * (DIGEST_TICKS - ticks) / DIGEST_TICKS));
        if (ticks % BITE_EVERY == BITE_EVERY / 2) {
            strikeClinging(victim, 0.45f);
            playSound(SoundsTC.TAINTED_SLIME_DIGEST.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    private void spit() {
        release(victim);
        Vec3 out = Vec3.directionFromRotation(0.0f, getYRot());
        victim.setDeltaMovement(out.x * 0.95, 0.5, out.z * 0.95);
        victim.hurtMarked = true;
        victim = null;
        setPhase(SPIT);
        playSound(SoundsTC.TAINTED_SLIME_SPIT.get(), 1.2f, 1.0f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean hit = super.hurt(source, amount);
        if (hit && getPhase() == DIGEST) {
            hurtWhileFull += before - getHealth();
        }
        return hit;
    }

    /** With somebody inside, or on the way out, bodies do not push each other. */
    private boolean isFull() {
        return getPhase() == DIGEST || getPhase() == SPIT;
    }

    @Override
    protected void doPush(Entity other) {
        if (!isFull()) {
            super.doPush(other);
        }
    }

    @Override
    public void push(Entity other) {
        if (!isFull()) {
            super.push(other);
        }
    }

    // ---- Shape ----

    @Override
    public void tick() {
        squishO = squish;
        squish += (squishTarget - squish) * 0.5f;
        super.tick();
        if (level().isClientSide) {
            if (onGround() && !wasOnGround) {
                squishTarget = -0.5f;
            } else if (!onGround() && wasOnGround) {
                squishTarget = 1.0f;
            }
            wasOnGround = onGround();
            squishTarget *= 0.6f;
        }
    }

    public float getSquish(float partialTick) {
        return Mth.lerp(partialTick, squishO, squish);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected int getSpecialCooldown() {
        return 160 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN -> 0.4f;
            case LEAP, SPIT -> 1.0f;
            case DIGEST -> 0.0f;
            default -> 0.2f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_SLIME_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_SLIME_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_SLIME_DEATH.get();
    }

    /** The hops sound by themselves. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
