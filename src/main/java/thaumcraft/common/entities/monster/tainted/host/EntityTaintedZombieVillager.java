package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.client.fx.TwoVoicesFX;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The two-faced villager: two heads grown into one. Its special attack is the scream in two voices: the faces part,
 * draw breath and scream over the marked cone, shoving and dizzying whoever is there and calling the tainted mobs
 * around to the fight. The waves do not go through blocks.
 */
public class EntityTaintedZombieVillager extends EntityTaintedHost {
    public static final int SCREAM = 2;
    public static final int CLOSE = 3;

    public static final int WARN_TICKS = 28;
    public static final int SCREAM_TICKS = 36;
    public static final int WAVE_EVERY = 9;
    private static final int CLOSE_TICKS = 14;
    public static final float LENGTH = 7.0f;
    public static final float FAR_WIDTH = 6.0f;
    /** How far the scream calls other tainted mobs from. */
    private static final double CALL = 24.0;

    private Vec3 dir = Vec3.ZERO;

    public EntityTaintedZombieVillager(EntityType<? extends EntityTaintedZombieVillager> type, Level world) {
        super(type, world);
        xpReward = 12;
    }

    /** A zombie villager with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < 6.0 * 6.0 && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        dir = Vec3.directionFromRotation(0.0f, getYRot());
        mark(PacketFXTelegraph.Shape.CONE, position(), getYRot(), LENGTH, FAR_WIDTH, WARN_TICKS);
        playSound(SoundsTC.TAINTED_ZOMBIE_VILLAGER_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(SCREAM);
                    playSound(SoundsTC.TAINTED_ZOMBIE_VILLAGER_SCREAM.get(), 2.0f, 1.0f);
                    call();
                }
            }
            case SCREAM -> {
                if (ticks >= SCREAM_TICKS) {
                    setPhase(CLOSE);
                } else if (ticks % WAVE_EVERY == 3) {
                    wave();
                }
            }
            default -> {
                if (ticks >= CLOSE_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void wave() {
        for (LivingEntity victim : victimsInCone(dir, LENGTH, FAR_WIDTH)) {
            if (strike(victim, 0.4f)) {
                victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120), this);
                shove(victim, dir, 0.5);
            }
        }
    }

    /** Every tainted mob near that has nobody to fight comes for the same target. */
    private void call() {
        LivingEntity target = getTarget();
        if (target == null) {
            return;
        }
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(CALL, 8.0, CALL),
                m -> m != this && m instanceof ITaintedMob && m.isAlive() && m.getTarget() == null)) {
            mob.setTarget(target);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && getPhase() == SCREAM && getPhaseTicks() < SCREAM_TICKS - 3 && getPhaseTicks() % 3 == 1) {
            TwoVoicesFX.ring(this, LENGTH, FAR_WIDTH, getPhaseTicks() / 3 % 2 == 0);
        }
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
            case WARN -> 0.45f;
            case SCREAM -> 1.0f;
            default -> 0.08f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_ZOMBIE_VILLAGER_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_ZOMBIE_VILLAGER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_ZOMBIE_VILLAGER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ZOMBIE_VILLAGER_STEP, 0.15f, 0.8f);
    }
}
