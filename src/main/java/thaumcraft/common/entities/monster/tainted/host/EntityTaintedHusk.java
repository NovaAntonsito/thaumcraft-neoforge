package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.client.fx.TombBreathFX;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The rib cage husk: its chest opens like two doors with ribs for teeth. Its special attack is the tomb breath: it
 * swells drawing air in, opens and blows a cloud of rotten sand over the marked cone, which blinds, starves and pushes
 * away. It does not turn while it blows, so getting out of the cone or behind it is safe.
 */
public class EntityTaintedHusk extends EntityTaintedHost {
    public static final int BREATH = 2;
    public static final int CLOSE = 3;

    public static final int WARN_TICKS = 30;
    public static final int BREATH_TICKS = 36;
    public static final int HIT_EVERY = 9;
    private static final int CLOSE_TICKS = 14;
    /** The cone: how far it reaches, and its width at the chest and at the far end. */
    public static final float LENGTH = 5.5f;
    public static final float FAR_WIDTH = 5.0f;

    private Vec3 dir = Vec3.ZERO;

    public EntityTaintedHusk(EntityType<? extends EntityTaintedHusk> type, Level world) {
        super(type, world);
    }

    /** A husk with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 25.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < 4.5 * 4.5 && Math.abs(target.getY() - getY()) < 1.5 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        dir = Vec3.directionFromRotation(0.0f, getYRot());
        mark(PacketFXTelegraph.Shape.CONE, position(), getYRot(), LENGTH, FAR_WIDTH, WARN_TICKS);
        playSound(SoundsTC.TAINTED_HUSK_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(BREATH);
                    playSound(SoundsTC.TAINTED_HUSK_BREATH.get(), 1.4f, 1.0f);
                }
            }
            case BREATH -> {
                if (ticks >= BREATH_TICKS) {
                    setPhase(CLOSE);
                } else if (ticks % HIT_EVERY == 3) {
                    blow();
                }
            }
            default -> {
                if (ticks >= CLOSE_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void blow() {
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(LENGTH, 1.0, LENGTH), this::canHit)) {
            if (inCone(victim) && getSensing().hasLineOfSight(victim) && strike(victim, 0.55f)) {
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 35), this);
                victim.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120), this);
                // A steady shove along the wind instead of the usual jolt.
                double push = 0.35 * (1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                victim.setDeltaMovement(dir.x * push, 0.08, dir.z * push);
                victim.hurtMarked = true;
            }
        }
    }

    /** The same shape the mark draws, widened by half the body of the victim. */
    private boolean inCone(LivingEntity victim) {
        Vec3 to = victim.position().subtract(position());
        double body = victim.getBbWidth() / 2.0;
        double along = to.x * dir.x + to.z * dir.z;
        double across = Math.abs(to.x * dir.z - to.z * dir.x);
        return along > 0.0 && to.horizontalDistance() <= LENGTH + body
                && across <= PacketFXTelegraph.coneHalfWidth((float) along, LENGTH, FAR_WIDTH) + body;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && getPhase() == BREATH && getPhaseTicks() < BREATH_TICKS - 4) {
            TombBreathFX.blow(this, LENGTH, FAR_WIDTH);
        }
    }

    /** Its bite starves, like that of a husk. */
    @Override
    public boolean doHurtTarget(Entity victim) {
        boolean hit = super.doHurtTarget(victim);
        if (hit && victim instanceof LivingEntity living) {
            float difficulty = level().getCurrentDifficultyAt(blockPosition()).getEffectiveDifficulty();
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, 140 * Math.max(1, Mth.floor(difficulty))), this);
        }
        return hit;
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
            case WARN -> 0.0f;
            case BREATH -> 1.0f;
            default -> 0.08f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_HUSK_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_HUSK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_HUSK_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HUSK_STEP, 0.15f, 0.8f);
    }
}
