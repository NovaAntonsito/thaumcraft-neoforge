package thaumcraft.common.entities.monster.tainted.host;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;
import thaumcraft.common.registry.TCEntities;

/**
 * The endermite cluster: a burst body with several larvae fighting for the same place. Its special attack is the
 * split: it swells over the marked circle and bursts into five larvae ({@link EntityTaintedLarva}) that run, climb the
 * victim and bite, and then come back. Each larva killed hurts the body, which cannot move meanwhile.
 */
public class EntityTaintedEndermite extends EntityTaintedHost {
    public static final int SPLIT = 2;
    public static final int GATHER = 3;

    public static final int WARN_TICKS = 26;
    public static final int LARVAE = 5;
    private static final int SPLIT_MAX = 220;
    private static final int GATHER_TICKS = 12;
    /** What the death of a larva takes from the body. */
    public static final float LARVA_LOSS = 1.5f;
    public static final float RADIUS = 1.5f;

    private final List<EntityTaintedLarva> larvae = new ArrayList<>();

    public EntityTaintedEndermite(EntityType<? extends EntityTaintedEndermite> type, Level world) {
        super(type, world);
        xpReward = 6;
    }

    /** An endermite with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        return onGround() && distanceToSqr(target) < 36.0 && Math.abs(target.getY() - getY()) < 2.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        mark(PacketFXTelegraph.Shape.CIRCLE, position(), 0.0f, RADIUS, RADIUS, WARN_TICKS);
        playSound(SoundsTC.TAINTED_ENDERMITE_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    burst();
                }
            }
            case SPLIT -> {
                larvae.removeIf(EntityTaintedLarva::isRemoved);
                if (larvae.isEmpty() || ticks >= SPLIT_MAX) {
                    discardLarvae();
                    setPhase(GATHER);
                    playSound(SoundsTC.TAINTED_ENDERMITE_GATHER.get(), 1.0f, 1.0f);
                }
            }
            default -> {
                if (ticks >= GATHER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void burst() {
        setPhase(SPLIT);
        playSound(SoundsTC.TAINTED_ENDERMITE_BURST.get(), 1.2f, 1.0f);
        for (LivingEntity victim : victimsInCircle(position(), RADIUS)) {
            strike(victim, 0.5f);
        }
        for (int i = 0; i < LARVAE; i++) {
            EntityTaintedLarva larva = TCEntities.TAINTED_LARVA.get().create(level());
            if (larva == null) {
                return;
            }
            // They come out in a fan towards the target.
            float yaw = getYRot() + (i - (LARVAE - 1) / 2.0f) * 35.0f;
            Vec3 out = Vec3.directionFromRotation(0.0f, yaw);
            larva.moveTo(getX(), getY() + 0.3, getZ(), yaw, 0.0f);
            larva.setYBodyRot(yaw);
            larva.setYHeadRot(yaw);
            larva.setDeltaMovement(out.x * 0.28, 0.32, out.z * 0.28);
            larva.release(this, i, getTarget());
            level().addFreshEntity(larva);
            larvae.add(larva);
        }
    }

    /** Called by a larva that dies away from the body. */
    void larvaKilled(DamageSource source) {
        if (isAlive()) {
            invulnerableTime = 0;
            hurt(source, LARVA_LOSS);
        }
    }

    private void discardLarvae() {
        larvae.forEach(EntityTaintedLarva::discard);
        larvae.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        discardLarvae();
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
            case WARN -> Mth.clamp(getPhaseTicks() / (float) WARN_TICKS, 0.3f, 1.0f);
            case SPLIT -> 0.9f;
            default -> 0.1f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_ENDERMITE_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_ENDERMITE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_ENDERMITE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENDERMITE_STEP, 0.15f, 0.8f);
    }
}
