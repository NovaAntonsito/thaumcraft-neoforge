package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The torn enderman: its jaw has opened the body down to the hip and its arms are split in two. Its special attack are the
 * arms through the portal: it puts them in two portals, others open behind whoever it looks at, and the arms strike the
 * marked circle three times from there, each blow a push towards the enderman. It appears near a target that runs away.
 */
public class EntityTaintedEnderman extends EntityTaintedHost {
    public static final int STRIKE = 2;
    public static final int CLOSE = 3;

    public static final int WARN_TICKS = 34;
    /** Ticks between two blows. The first comes this many ticks after the portals let the arms out. */
    public static final int STRIKE_EVERY = 9;
    public static final int FIRST_STRIKE = 4;
    public static final int STRIKES = 3;
    private static final int CLOSE_TICKS = 25;
    public static final float RADIUS = 1.8f;
    private static final double FAR = 12.0;

    private Vec3 spot = Vec3.ZERO;
    private int farTicks;

    public EntityTaintedEnderman(EntityType<? extends EntityTaintedEnderman> type, Level world) {
        super(type, world);
        xpReward = 20;
    }

    /** An enderman with twice the health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        return onGround() && target.onGround() && distanceToSqr(target) < 196.0 && Math.abs(target.getY() - getY()) < 6.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        spot = target.position();
        face(spot);
        setAim(spot.subtract(position()));
        mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS + FIRST_STRIKE);
        // The hum comes from the portals, at the back of the victim.
        Vec3 back = spot.add(spot.subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.5));
        level().playSound(null, back.x, back.y + 1.5, back.z, SoundsTC.TAINTED_ENDERMAN_WARN.get(), getSoundSource(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(STRIKE);
                }
            }
            case STRIKE -> {
                if (ticks % STRIKE_EVERY == FIRST_STRIKE) {
                    strikeFromBehind();
                }
                if (ticks >= STRIKE_EVERY * STRIKES) {
                    setPhase(CLOSE);
                    playSound(SoundsTC.TAINTED_ENDERMAN_CLOSE.get(), 1.0f, 1.0f);
                }
            }
            default -> {
                if (ticks >= CLOSE_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void strikeFromBehind() {
        Vec3 here = position().subtract(spot).multiply(1.0, 0.0, 1.0).normalize();
        for (LivingEntity e : victimsInCircle(spot, RADIUS)) {
            if (strikeClinging(e, 0.55f)) {
                shove(e, here, 0.15);
            }
        }
        level().playSound(null, spot.x, spot.y + 1.0, spot.z, SoundsTC.TAINTED_ENDERMAN_STRIKE.get(), getSoundSource(), 1.2f, 0.9f + random.nextFloat() * 0.2f);
        groundParticles(spot, 12, 0.6, 0.15);
    }

    // ---- What is left of the enderman ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (getPhase() != IDLE || target == null || isPassenger() || distanceToSqr(target) < FAR * FAR) {
            farTicks = 0;
        } else if (++farTicks >= 40) {
            farTicks = 0;
            appearNear(target);
        }
    }

    /** Teleports to a few blocks from its target. */
    private void appearNear(LivingEntity target) {
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            var event = EventHooks.onEnderTeleport(this, target.getX() + 6.0 * Mth.cos(angle), target.getY() + 1.0, target.getZ() + 6.0 * Mth.sin(angle));
            if (event.isCanceled()) {
                return;
            }
            if (randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.8f);
                return;
            }
        }
    }

    @Override
    public boolean isSensitiveToWater() {
        return true;
    }

    @Override
    public void aiStep() {
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.PORTAL, getRandomX(0.5), getRandomY() - 0.25, getRandomZ(0.5), (random.nextDouble() - 0.5) * 2.0,
                    -random.nextDouble(), (random.nextDouble() - 0.5) * 2.0);
        }
        super.aiStep();
    }

    /** The arms come out next to the victim, however far. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getPhase() == IDLE ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(15.0);
    }

    @Override
    protected int getSpecialCooldown() {
        return 130 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN -> 0.7f;
            case STRIKE -> 1.0f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_ENDERMAN_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_ENDERMAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_ENDERMAN_DEATH.get();
    }
}
