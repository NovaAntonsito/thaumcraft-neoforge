package thaumcraft.common.entities.monster.tainted.host;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;
import thaumcraft.common.registry.TCEntities;

/**
 * The evoker of maws: its robe is a mouth of fangs and its hands open like flowers. It keeps its distance. Its special attack
 * is the maw in the ground: a mouth opens under the marked circle, shuts on whoever is there, chews and spits them up.
 * Enough damage to the evoker makes it spit early. When it has none left, it calls larva vexes instead.
 */
public class EntityTaintedEvoker extends EntityTaintedHost {
    public static final int MAW = 2;
    public static final int SPIT = 3;
    public static final int SUMMON = 4;

    public static final int WARN_TICKS = 28;
    /** Ticks between two bites, and before the first. */
    public static final int BITE_EVERY = 9;
    public static final int BITES = 3;
    private static final int SPIT_TICKS = 18;
    public static final int SUMMON_TICKS = 32;
    public static final float RADIUS = 1.6f;
    /** The damage that makes the maw spit. */
    public static final float LET_GO = 8.0f;
    private static final int VEXES = 2;

    private Vec3 spot = Vec3.ZERO;
    private List<LivingEntity> chewed = List.of();

    public EntityTaintedEvoker(EntityType<? extends EntityTaintedEvoker> type, Level world) {
        super(type, world);
        xpReward = 20;
    }

    /** An evoker with twice the health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 48.0).add(Attributes.MOVEMENT_SPEED, 0.45)
                .add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.FOLLOW_RANGE, 35.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, specialAttackGoal());
        goalSelector.addGoal(3, new KeepDistanceGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Comes within reach of its target, and backs off if it gets near. */
    private class KeepDistanceGoal extends Goal {
        KeepDistanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0f, 30.0f);
            double d = distanceToSqr(target);
            if (d > 81.0 || !getSensing().hasLineOfSight(target)) {
                getNavigation().moveTo(target, 0.6);
            } else if (d < 25.0) {
                if (getNavigation().isDone()) {
                    Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(EntityTaintedEvoker.this, 10, 5, target.position());
                    if (away != null) {
                        getNavigation().moveTo(away.x, away.y, away.z, 0.7);
                    }
                }
            } else {
                getNavigation().stop();
            }
        }
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 1.0 && d < 144.0 && target.onGround() && Math.abs(target.getY() - getY()) < 5.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        if (random.nextBoolean() && vexes() == 0) {
            setPhase(SUMMON);
            playSound(SoundsTC.TAINTED_EVOKER_SUMMON.get(), 1.5f, 1.0f);
            return;
        }
        spot = target.position();
        setAim(spot.subtract(position()));
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS);
        playSound(SoundsTC.TAINTED_EVOKER_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    open();
                }
            }
            case MAW -> chew(ticks);
            case SUMMON -> {
                if (ticks >= SUMMON_TICKS) {
                    summon();
                    setPhase(IDLE);
                }
            }
            default -> {
                if (ticks >= SPIT_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void open() {
        chewed = victimsInCircle(spot, RADIUS).stream().filter(EntityTaintedHost::canCarry).toList();
        resetSuffered();
        setPhase(MAW);
        level().playSound(null, spot.x, spot.y, spot.z, SoundsTC.TAINTED_EVOKER_OPEN.get(), getSoundSource(), 1.5f, 1.0f);
        groundParticles(spot, 40, 0.9, 0.25);
    }

    private void chew(int ticks) {
        if (chewed.isEmpty() ? ticks >= BITE_EVERY : ticks > BITE_EVERY * BITES + 4 || getSuffered() >= LET_GO) {
            spit();
            return;
        }
        boolean bite = ticks % BITE_EVERY == 0;
        if (bite) {
            level().playSound(null, spot.x, spot.y, spot.z, SoundsTC.TAINTED_EVOKER_BITE.get(), getSoundSource(), 1.2f, 0.9f + random.nextFloat() * 0.2f);
            groundParticles(spot, 12, 0.5, 0.15);
        }
        for (LivingEntity e : chewed) {
            if (canHit(e) && e.position().distanceToSqr(spot) < 9.0) {
                hold(e, false);
                carry(e, new Vec3(spot.x, e.getY(), spot.z), Vec3.ZERO, 0.25);
                if (bite) {
                    strikeClinging(e, 0.45f);
                }
            }
        }
    }

    private void spit() {
        for (LivingEntity e : chewed) {
            release(e);
            if (canHit(e) && e.position().distanceToSqr(spot) < 9.0) {
                e.setDeltaMovement(0.0, 0.75, 0.0);
                e.hurtMarked = true;
            }
        }
        if (!chewed.isEmpty()) {
            level().playSound(null, spot.x, spot.y, spot.z, SoundsTC.TAINTED_EVOKER_SPIT.get(), getSoundSource(), 1.3f, 1.0f);
        }
        chewed = List.of();
        setPhase(SPIT);
    }

    /** How many of its larvae are around. */
    private int vexes() {
        return level().getEntitiesOfClass(EntityTaintedVex.class, getBoundingBox().inflate(32.0), v -> v.isAlive() && getUUID().equals(v.getOwnerId())).size();
    }

    private void summon() {
        for (int i = 0; i < VEXES; i++) {
            EntityTaintedVex vex = TCEntities.TAINTED_VEX.get().create(level());
            if (vex != null) {
                float side = (i * 2 - 1) * 1.2f;
                float yaw = getYRot() * Mth.DEG_TO_RAD;
                vex.moveTo(getX() + side * Mth.cos(yaw), getY() + 1.6, getZ() + side * Mth.sin(yaw), getYRot(), 0.0f);
                vex.setOwner(this);
                vex.setTarget(getTarget());
                level().addFreshEntity(vex);
            }
        }
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1.6, getZ(), 30, 1.0, 0.5, 1.0, 0.0);
        }
    }

    /** The maw opens where the victim stands, however far. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getPhase() == IDLE ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(13.0);
    }

    @Override
    protected int getSpecialCooldown() {
        return 110 + random.nextInt(50);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN, SUMMON -> 1.0f;
            case MAW -> 0.7f;
            case SPIT -> 0.9f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_EVOKER_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_EVOKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_EVOKER_DEATH.get();
    }
}
