package thaumcraft.common.entities.monster.tainted.host;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The flayed phantom: hands of bone for wings, and a belly that opens into ribs. It circles over its target and bites in
 * passing. Its special attack is the rib cage: it stops in the air and shrieks, dives on the marked circle, shuts its
 * ribs around whoever is there, carries them up and drops them. Enough damage makes it let go, and if it misses it lies
 * on the ground for a while.
 */
public class EntityTaintedPhantom extends EntityTaintedHost {
    public static final int DIVE = 2;
    public static final int CAGE = 3;
    public static final int DROP = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int DIVE_TICKS = 8;
    public static final int CAGE_TICKS = 28;
    private static final int DROP_TICKS = 12;
    private static final int STAGGER_TICKS = 35;
    private static final double CLIMB = 0.18;
    public static final float RADIUS = 1.6f;
    /** The damage that makes it let go. */
    public static final float LET_GO = 6.0f;
    /** How much of the victim goes into the cage, from the top. */
    private static final double INSIDE = 0.5;

    private Vec3 from = Vec3.ZERO;
    private Vec3 spot = Vec3.ZERO;
    private Vec3 home;

    public EntityTaintedPhantom(EntityType<? extends EntityTaintedPhantom> type, Level world) {
        super(type, world);
        setNoGravity(true);
        xpReward = 10;
    }

    /** A phantom with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // ---- Flight ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, specialAttackGoal());
        goalSelector.addGoal(3, new SwoopGoal());
        goalSelector.addGoal(4, new CircleGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Turns gently towards a place, nose first. */
    private void steer(Vec3 to, double speed) {
        Vec3 way = to.subtract(position());
        Vec3 want = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(speed);
        Vec3 motion = getDeltaMovement().lerp(want, 0.15);
        setDeltaMovement(motion);
        if (motion.horizontalDistanceSqr() > 1.0E-4) {
            faceYaw(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0f, 12.0f));
            setXRot((float) (-Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG) * 0.6f);
        }
    }

    /** Rounds over the target, or over the place it was born in. */
    private class CircleGoal extends Goal {
        private float angle = random.nextFloat() * Mth.TWO_PI;

        CircleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (home == null) {
                home = position();
            }
            LivingEntity target = getTarget();
            Vec3 center = target != null ? target.position().add(0.0, 4.5, 0.0) : home.add(0.0, 3.0, 0.0);
            angle += 0.05f;
            steer(center.add(5.0 * Mth.cos(angle), Mth.sin(angle * 0.7f), 5.0 * Mth.sin(angle)), 0.3);
        }
    }

    /** A bite in passing. */
    public class SwoopGoal extends Goal {
        private int rest = 60;
        private int time;

        SwoopGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && --rest <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 50;
        }

        @Override
        public void stop() {
            rest = 40 + random.nextInt(30);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            steer(target.position().add(0.0, target.getBbHeight() * 0.5, 0.0), 0.55);
            time--;
            if (getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                time = 0;
            }
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.95));
        }
        calculateEntityAnimation(true);
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && getPhase() != STAGGER && (tickCount + getId()) % (getPhase() == CAGE ? 8 : 24) == 0) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, getSoundSource(), 0.9f, 0.7f + random.nextFloat() * 0.1f, false);
        }
    }

    // ---- The attack ----

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double up = getY() - target.getY();
        return target.onGround() && up > 1.2 && up < 9.0 && target.position().subtract(position()).horizontalDistanceSqr() < 81.0
                && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        spot = target.position();
        face(spot);
        setXRot(0.0f);
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS + DIVE_TICKS);
        playSound(SoundsTC.TAINTED_PHANTOM_WARN.get(), 2.0f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        switch (phase) {
            case WARN -> {
                setDeltaMovement(getDeltaMovement().scale(0.6));
                if (ticks >= WARN_TICKS) {
                    from = position();
                    setPhase(DIVE);
                    dive(0);
                    playSound(SoundsTC.TAINTED_PHANTOM_DIVE.get(), 1.5f, 1.0f);
                }
            }
            case DIVE -> {
                if (ticks >= DIVE_TICKS) {
                    shut();
                } else {
                    dive(ticks);
                }
            }
            case CAGE -> climb(ticks);
            case DROP -> {
                setDeltaMovement(0.0, 0.05, 0.0);
                if (ticks >= DROP_TICKS) {
                    setPhase(IDLE);
                }
            }
            default -> {
                setDeltaMovement(0.0, -0.4, 0.0);
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    /** One step of the straight way to the mark, faster and faster. */
    private void dive(int tick) {
        double k = (tick + 1.0) / DIVE_TICKS;
        setDeltaMovement(from.lerp(spot.add(0.0, 1.3, 0.0), k * k).subtract(position()));
    }

    private void shut() {
        LivingEntity caught = null;
        for (LivingEntity e : victimsInCircle(spot, RADIUS)) {
            if (hasLineOfSight(e) && (caught == null || e == getTarget())) {
                caught = e;
            }
        }
        playSound(SoundsTC.TAINTED_PHANTOM_SHUT.get(), 1.2f, 1.0f);
        // A raised shield stops the ribs.
        if (caught != null && strikeClinging(caught, 0.5f) && canCarry(caught)) {
            setCaught(caught);
            resetSuffered();
            hold(caught, false);
            setPhase(CAGE);
        } else {
            groundParticles(spot, 20, 0.8, 0.15);
            setPhase(STAGGER);
        }
    }

    private void climb(int ticks) {
        LivingEntity victim = getCaught();
        if (victim == null || !canHit(victim) || distanceToSqr(victim) > 25.0 || ticks >= CAGE_TICKS || getSuffered() >= LET_GO) {
            if (victim != null) {
                release(victim);
                victim.setDeltaMovement(Vec3.ZERO);
                victim.hurtMarked = true;
            }
            setCaught(null);
            setPhase(DROP);
            playSound(SoundsTC.TAINTED_PHANTOM_DROP.get(), 1.0f, 1.0f);
            return;
        }
        hold(victim, false);
        setDeltaMovement(0.0, CLIMB, 0.0);
        carry(victim, position().add(0.0, CLIMB + INSIDE - victim.getBbHeight(), 0.0), new Vec3(0.0, CLIMB, 0.0), 1.0);
        if (ticks % 9 == 8) {
            strikeClinging(victim, 0.3f);
            playSound(SoundsTC.TAINTED_PHANTOM_CRUSH.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    /** With somebody in the cage, or on the way out, bodies do not push each other. */
    private boolean isFull() {
        return getPhase() == CAGE || getPhase() == DROP;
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

    /** The wings stretch far out of the body. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.5);
    }

    @Override
    protected int getSpecialCooldown() {
        return 140 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN -> 0.8f;
            case DIVE, DROP -> 1.1f;
            case STAGGER -> 0.6f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_PHANTOM_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_PHANTOM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_PHANTOM_DEATH.get();
    }
}
