package thaumcraft.common.entities.monster.tainted.host;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A tainted host that flies: it circles over its target and swoops down to bite in passing, between special attacks. */
public abstract class EntityTaintedFlier extends EntityTaintedHost {
    private Vec3 home;

    protected EntityTaintedFlier(EntityType<? extends EntityTaintedFlier> type, Level world) {
        super(type, world);
        setNoGravity(true);
    }

    /** How high over its target it circles. */
    protected abstract double circleHeight();

    protected abstract double circleRadius();

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, specialAttackGoal());
        goalSelector.addGoal(3, new SwoopGoal());
        goalSelector.addGoal(4, new CircleGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Turns gently towards a place, nose first. */
    protected void steer(Vec3 to, double speed) {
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
            Vec3 center = target != null ? target.position().add(0.0, circleHeight(), 0.0) : home.add(0.0, circleHeight() * 0.7, 0.0);
            angle += (float) (0.25 / circleRadius());
            steer(center.add(circleRadius() * Mth.cos(angle), circleRadius() * 0.2 * Mth.sin(angle * 0.7f), circleRadius() * Mth.sin(angle)), 0.3);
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
}
