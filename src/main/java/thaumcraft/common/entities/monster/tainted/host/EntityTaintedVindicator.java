package thaumcraft.common.entities.monster.tainted.host;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The guillotine vindicator: it has come apart at the waist and its arms are axes of bone. Its special attack is the whirl:
 * it winds its torso up to the limit and then goes down the marked lane spinning like a saw. After that it stands dizzy,
 * which is the moment to hit it.
 */
public class EntityTaintedVindicator extends EntityTaintedHost {
    public static final int SPIN = 2;
    public static final int STAGGER = 3;

    public static final int WARN_TICKS = 32;
    public static final int SPIN_TICKS = 36;
    /** Ticks before the axes find the same victim again: one turn. */
    public static final int TURN_TICKS = 9;
    private static final int STAGGER_TICKS = 40;
    public static final float WIDTH = 3.0f;
    private static final float REACH = 8.0f;

    private Vec3 dir = Vec3.ZERO;
    private double speed;
    private final Map<LivingEntity, Integer> cut = new HashMap<>();

    public EntityTaintedVindicator(EntityType<? extends EntityTaintedVindicator> type, Level world) {
        super(type, world);
        xpReward = 20;
    }

    /** A vindicator with twice the health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 48.0).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.FOLLOW_RANGE, 35.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        return onGround() && distanceToSqr(target) < 36.0 && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        Vec3 way = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        dir = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0f, getYRot()) : way.normalize();
        float length = Math.min((float) way.length() + 3.0f, REACH);
        // The edge of the axes ends where the lane does.
        speed = (length - WIDTH / 2.0) / SPIN_TICKS;
        cut.clear();
        face(position().add(dir));
        mark(PacketFXTelegraph.Shape.LANE, position(), getYRot(), length, WIDTH, WARN_TICKS);
        playSound(SoundsTC.TAINTED_VINDICATOR_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        if (phase != SPIN) {
            stand();
        }
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(SPIN);
                    playSound(SoundsTC.TAINTED_VINDICATOR_SPIN.get(), 1.4f, 1.0f);
                }
            }
            case SPIN -> {
                if (ticks >= SPIN_TICKS) {
                    setPhase(STAGGER);
                } else {
                    setDeltaMovement(dir.x * speed, Math.min(getDeltaMovement().y, 0.0), dir.z * speed);
                    saw(ticks);
                }
            }
            default -> {
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void saw(int ticks) {
        for (LivingEntity e : victimsInCircle(position(), WIDTH / 2.0)) {
            // Only what the lane marked: the first turn does not reach behind.
            Vec3 to = e.position().subtract(position());
            if (to.x * dir.x + to.z * dir.z < -0.6 || ticks < cut.getOrDefault(e, 0) || !hasLineOfSight(e)) {
                continue;
            }
            cut.put(e, ticks + TURN_TICKS);
            if (strikeClinging(e, 0.6f)) {
                shove(e, dir, 0.25);
                playSound(SoundsTC.TAINTED_VINDICATOR_CUT.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
            }
        }
        if (ticks % 4 == 0) {
            groundParticles(position(), 5, 0.7, 0.1);
        }
    }

    /** Nothing turns the saw aside. */
    @Override
    public boolean isPushable() {
        return getPhase() != SPIN && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (getPhase() != SPIN) {
            super.knockback(strength, x, z);
        }
    }

    /** The axes reach far out of the body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getPhase() == IDLE ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(1.5);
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
            case WARN -> 0.4f;
            case SPIN -> 0.7f;
            case STAGGER -> 0.5f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_VINDICATOR_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_VINDICATOR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_VINDICATOR_DEATH.get();
    }
}
