package thaumcraft.common.entities.monster.tainted.host;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;

/**
 * One of the larvae an {@link EntityTaintedEndermite} bursts into. It runs to the victim, climbs on it, bites a few
 * times and goes back to its body. It is not saved, and does not outlive the body.
 */
public class EntityTaintedLarva extends EntityTaintedHost {
    public static final int RUN = 2;
    public static final int CLING = 3;
    public static final int BACK = 4;

    private static final int RUN_MAX = 60;
    public static final int BITES = 3;
    public static final int BITE_EVERY = 12;
    private static final int CLING_TICKS = BITES * BITE_EVERY;
    private static final int BACK_MAX = 60;
    /** Where each one clings: degrees from the front of the victim, and part of its height. */
    private static final float[][] PLACES = { { -30.0f, 0.55f }, { 30.0f, 0.35f }, { 0.0f, 0.68f }, { -65.0f, 0.3f }, { 65.0f, 0.6f } };

    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(EntityTaintedLarva.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> PLACE = SynchedEntityData.defineId(EntityTaintedLarva.class, EntityDataSerializers.BYTE);

    @Nullable
    private EntityTaintedEndermite body;
    @Nullable
    private LivingEntity prey;

    public EntityTaintedLarva(EntityType<? extends EntityTaintedLarva> type, Level world) {
        super(type, world);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 2.0).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ATTACK_DAMAGE, 1.0);
    }

    /** It only does what its phase says. */
    @Override
    protected void registerGoals() {
    }

    void release(EntityTaintedEndermite body, int place, @Nullable LivingEntity prey) {
        this.body = body;
        this.prey = prey;
        entityData.set(PLACE, (byte) (place % PLACES.length));
        setPhase(RUN);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (body == null || !body.isAlive()) {
            discard();
            return;
        }
        tickSpecial(getPhase(), getPhaseTicks());
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        switch (phase) {
            case RUN -> {
                if (prey == null || !canHit(prey) || ticks > RUN_MAX) {
                    goBack();
                } else if (ticks > 5 && getBoundingBox().inflate(0.5).intersects(prey.getBoundingBox())) {
                    getNavigation().stop();
                    entityData.set(VICTIM, prey.getId());
                    setPhase(CLING);
                } else if (onGround() && ticks % 5 == 1) {
                    getNavigation().moveTo(prey, 1.0);
                }
            }
            case CLING -> {
                if (prey == null || !canHit(prey) || ticks > CLING_TICKS) {
                    goBack();
                } else if (ticks % BITE_EVERY == BITE_EVERY / 2 + entityData.get(PLACE)) {
                    // Each at its own moment.
                    if (strikeClinging(prey, 0.5f)) {
                        playSound(SoundsTC.TAINTED_ENDERMITE_BITE.get(), 0.7f, 0.9f + random.nextFloat() * 0.3f);
                    }
                }
            }
            default -> {
                if (ticks > BACK_MAX || body != null && ticks > 5 && getBoundingBox().inflate(0.7).intersects(body.getBoundingBox())) {
                    discard();
                } else if (onGround() && ticks % 5 == 1) {
                    getNavigation().moveTo(body, 1.2);
                }
            }
        }
    }

    private void goBack() {
        if (getPhase() == CLING && body != null) {
            Vec3 to = body.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            setDeltaMovement(to.x * 0.25, 0.25, to.z * 0.25);
        }
        entityData.set(VICTIM, 0);
        setPhase(BACK);
    }

    /** Both sides keep a clinging larva on its place of the victim, so that it does not lag behind. */
    @Override
    public void tick() {
        super.tick();
        if (getPhase() == CLING && level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity victim) {
            float[] place = PLACES[entityData.get(PLACE)];
            float yaw = victim.yBodyRot + place[0];
            Vec3 out = Vec3.directionFromRotation(0.0f, yaw).scale(victim.getBbWidth() / 2.0 + 0.08);
            setPos(victim.getX() + out.x, victim.getY() + victim.getBbHeight() * place[1], victim.getZ() + out.z);
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0.0f;
            faceYaw(yaw + 180.0f);
        }
    }

    @Override
    public boolean isNoGravity() {
        return getPhase() == CLING || super.isNoGravity();
    }

    /** Leaves a clinging larva where it is instead of moving it to where the server saw the victim. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (getPhase() != CLING) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && body != null) {
            body.larvaKilled(source);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VICTIM, 0);
        builder.define(PLACE, (byte) 0);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel world, DamageSource source, boolean recentlyHit) {
    }

    // It has no attack of its own to choose or announce: its body does that.

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        return false;
    }

    @Override
    protected void startSpecial(LivingEntity target) {
    }

    @Override
    protected int getSpecialCooldown() {
        return 0;
    }

    @Override
    public int getWarnTicks() {
        return 0;
    }

    @Override
    public float getOpenTarget() {
        return getPhase() == CLING ? 1.0f : 0.2f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_ENDERMITE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_ENDERMITE_HURT.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENDERMITE_STEP, 0.12f, 1.4f);
    }
}
