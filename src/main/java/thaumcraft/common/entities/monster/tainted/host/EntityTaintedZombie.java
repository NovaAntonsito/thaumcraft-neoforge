package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
 * The split zombie: torn from the shoulder to the hip, the whole torso is a mouth. Its special attack is the split
 * embrace: it stops, opens and roars, charges down the marked lane, closes on whoever it catches, chews four times and
 * spits the victim away. Stepping out of the lane makes it run past and stagger.
 */
public class EntityTaintedZombie extends EntityTaintedHost {
    public static final int CHARGE = 2;
    public static final int CHEW = 3;
    public static final int SPIT = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int CHARGE_TICKS = 13;
    public static final int CHEW_EVERY = 8;
    public static final int CHEW_TICKS = CHEW_EVERY * 4;
    private static final int SPIT_TICKS = 14;
    private static final int STAGGER_TICKS = 25;
    private static final double CHARGE_SPEED = 0.5;
    public static final float LANE = 6.5f;

    private Vec3 dir = Vec3.ZERO;
    private LivingEntity victim;

    public EntityTaintedZombie(EntityType<? extends EntityTaintedZombie> type, Level world) {
        super(type, world);
    }

    /** A zombie with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 25.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < 6.0 * 6.0 && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        dir = new Vec3(target.getX() - getX(), 0.0, target.getZ() - getZ()).normalize();
        victim = null;
        face(target.position());
        mark(PacketFXTelegraph.Shape.LANE, position(), getYRot(), LANE, 1.6f, WARN_TICKS);
        playGore(0.8f);
        playSound(SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.7f, 0.6f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        switch (phase) {
            case WARN -> {
                stand();
                if (ticks >= WARN_TICKS) {
                    setPhase(CHARGE);
                    playSound(SoundEvents.ZOMBIE_AMBIENT, 1.2f, 0.6f);
                }
            }
            case CHARGE -> {
                LivingEntity caught = findVictim();
                if (caught != null) {
                    victim = caught;
                    setPhase(CHEW);
                } else if (ticks >= CHARGE_TICKS || horizontalCollision && ticks > 1) {
                    setPhase(STAGGER);
                } else {
                    setDeltaMovement(dir.x * CHARGE_SPEED, getDeltaMovement().y, dir.z * CHARGE_SPEED);
                }
            }
            case CHEW -> chew(ticks);
            case SPIT -> {
                stand();
                if (ticks >= SPIT_TICKS) {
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

    private LivingEntity findVictim() {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3).move(dir.scale(0.4)), this::canHit)) {
            return e;
        }
        return null;
    }

    private void chew(int ticks) {
        stand();
        if (victim == null || !victim.isAlive() || !canHit(victim) || distanceToSqr(victim) > 9.0) {
            if (victim != null) {
                release(victim);
            }
            setPhase(STAGGER);
            return;
        }
        if (ticks >= CHEW_TICKS) {
            release(victim);
            victim.knockback(1.0, -dir.x, -dir.z);
            victim.hurtMarked = true;
            playSound(SoundEvents.PLAYER_BURP, 1.0f, 0.5f);
            setPhase(SPIT);
            return;
        }
        hold(victim, false);
        face(victim.position());
        // Draw the victim into the wound and keep it there.
        Vec3 pull = position().add(dir.scale(0.75)).subtract(victim.position());
        if (pull.horizontalDistanceSqr() > 0.04) {
            victim.setDeltaMovement(pull.x * 0.4, victim.getDeltaMovement().y, pull.z * 0.4);
            victim.hurtMarked = true;
        }
        if (ticks % CHEW_EVERY == 1) {
            strike(victim, 0.6f);
            playSound(SoundsTC.GORE.get(), 0.8f, 1.1f + random.nextFloat() * 0.2f);
        }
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
            case WARN, CHARGE -> 1.0f;
            case CHEW -> (getPhaseTicks() - 1) % CHEW_EVERY < CHEW_EVERY / 2 ? 0.25f : 0.8f;
            case SPIT -> 1.1f;
            case STAGGER -> 0.6f;
            default -> 0.15f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ZOMBIE_STEP, 0.15f, 0.8f);
    }
}
