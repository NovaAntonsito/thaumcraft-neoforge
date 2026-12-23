package thaumcraft.common.entities.monster.tainted.host;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The spider-headed skeleton: its skull has grown legs and hangs from the neck by a tendon. Its special attack is the
 * leaping head: the skull rises chattering, leaps along the marked lane at the height of the face, clings to whoever it
 * meets, bites four times and is pulled back. Ducking lets it pass over, and hitting the skull while it is off the body
 * sends it back and leaves the body stunned.
 */
public class EntityTaintedSkeleton extends EntityTaintedHost {
    public static final int LEAP = 2;
    public static final int BITE = 3;
    public static final int RETURN = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int LEAP_TICKS = 8;
    public static final int BITE_EVERY = 8;
    public static final int BITE_TICKS = BITE_EVERY * 4;
    public static final int RETURN_TICKS = 10;
    private static final int STAGGER_TICKS = 30;
    private static final double ARC = 0.35;
    /** How far past the target the leap ends, and how far the tendon stretches. */
    private static final double OVERSHOOT = 0.8;
    private static final double TENDON = 12.0;
    private static final Vec3 NECK = new Vec3(0.0, 1.5, 0.0);
    private static final float HEAD_SIZE = 0.6f;

    /** Where the leap ends or the return starts, from the feet of this mob: the base of the skull. */
    private static final EntityDataAccessor<Vector3f> SPOT = SynchedEntityData.defineId(EntityTaintedSkeleton.class, EntityDataSerializers.VECTOR3);
    /** Who the skull is clinging to, or 0. */
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(EntityTaintedSkeleton.class, EntityDataSerializers.INT);

    private final Head head = new Head(this);
    private final PartEntity<?>[] parts = { head };
    /** Whether the skull was knocked back or missed. */
    private boolean stunned;

    public EntityTaintedSkeleton(EntityType<? extends EntityTaintedSkeleton> type, Level world) {
        super(type, world);
        // The skull needs an id of its own, next to this one, that both sides agree on.
        setId(ENTITY_COUNTER.getAndAdd(2) + 1);
    }

    /** A skeleton with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 25.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    // ---- The skull ----

    /** What can be hit of the skull while it is away from the body. */
    private static final class Head extends PartEntity<EntityTaintedSkeleton> {
        Head(EntityTaintedSkeleton parent) {
            super(parent);
            refreshDimensions();
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return EntityDimensions.scalable(HEAD_SIZE, HEAD_SIZE);
        }

        @Override
        public boolean isPickable() {
            return getParent().isHeadOff();
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return getParent().hurtHead(source, amount);
        }

        @Override
        public boolean is(Entity other) {
            return this == other || getParent() == other;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        head.setId(id + 1);
    }

    public boolean isHeadOff() {
        int p = getPhase();
        return p == LEAP || p == BITE || p == RETURN;
    }

    /** The base of the skull, from the feet of this mob. */
    public Vec3 getHeadOffset(float partialTick) {
        float time = getPhaseTicks() + partialTick;
        Vec3 spot = new Vec3(entityData.get(SPOT));
        switch (getPhase()) {
            case LEAP -> {
                double k = Mth.clamp(time / LEAP_TICKS, 0.0, 1.0);
                return NECK.lerp(spot, k).add(0.0, ARC * 4.0 * k * (1.0 - k), 0.0);
            }
            case BITE -> {
                if (level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity victim) {
                    Vec3 me = getPosition(partialTick);
                    Vec3 face = victim.getPosition(partialTick).add(0.0, victim.getEyeHeight() - HEAD_SIZE / 2.0, 0.0).subtract(me);
                    Vec3 flat = face.multiply(1.0, 0.0, 1.0);
                    return flat.lengthSqr() < 0.01 ? face : face.subtract(flat.normalize().scale(victim.getBbWidth() / 2.0 + 0.2));
                }
                return spot;
            }
            case RETURN -> {
                double k = Mth.clamp(time / RETURN_TICKS, 0.0, 1.0);
                return spot.lerp(NECK, k * k).add(0.0, ARC * 4.0 * k * (1.0 - k), 0.0);
            }
            default -> {
                return NECK;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 old = head.position();
        head.setPos(position().add(getHeadOffset(0.0f)));
        head.xo = head.xOld = old.x;
        head.yo = head.yOld = old.y;
        head.zo = head.zOld = old.z;
    }

    /** A blow to the skull off the body, besides hurting, breaks the attack. */
    private boolean hurtHead(DamageSource source, float amount) {
        boolean hit = hurt(source, amount);
        if (hit && !level().isClientSide && isAlive() && (getPhase() == LEAP || getPhase() == BITE)) {
            pullBack(true);
        }
        return hit;
    }

    // ---- The attack ----

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < 8.0 * 8.0 && Math.abs(target.getY() - getY()) < 3.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        stunned = false;
        face(target.position());
        Vec3 to = target.position().subtract(position());
        Vec3 flat = to.multiply(1.0, 0.0, 1.0);
        Vec3 end = to.add(flat.normalize().scale(OVERSHOOT)).add(0.0, target.getEyeHeight() - HEAD_SIZE / 2.0, 0.0);
        entityData.set(SPOT, end.toVector3f());
        mark(PacketFXTelegraph.Shape.LANE, position(), getYRot(), (float) (flat.length() + OVERSHOOT), 0.9f, WARN_TICKS + LEAP_TICKS);
        mark(PacketFXTelegraph.Shape.CIRCLE, target.position(), 0.0f, 0.9f, 0.9f, WARN_TICKS + LEAP_TICKS);
        playSound(SoundsTC.TAINTED_SKELETON_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(LEAP);
                    playSound(SoundsTC.TAINTED_SKELETON_LEAP.get(), 1.2f, 1.0f);
                }
            }
            case LEAP -> leap(ticks);
            case BITE -> bite(ticks);
            case RETURN -> {
                if (ticks >= RETURN_TICKS) {
                    setPhase(stunned ? STAGGER : IDLE);
                }
            }
            default -> {
                if (ticks >= STAGGER_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void leap(int ticks) {
        Vec3 mid = position().add(0.0, HEAD_SIZE / 2.0, 0.0);
        Vec3 from = mid.add(getHeadOffset(-1.0f));
        Vec3 to = mid.add(getHeadOffset(0.0f));
        HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        // The middle of the skull has to touch the body: over a ducking player it just passes.
        LivingEntity caught = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), this::canHit)) {
            AABB box = e.getBoundingBox().inflate(0.3, 0.05, 0.3);
            double d = e.distanceToSqr(from);
            if (d < nearest && (box.contains(from) || box.clip(from, to).isPresent())) {
                nearest = d;
                caught = e;
            }
        }
        if (caught != null) {
            // A raised shield stops it.
            if (strikeClinging(caught, 0.6f)) {
                entityData.set(VICTIM, caught.getId());
                setPhase(BITE);
                playBite();
            } else {
                pullBack(true);
            }
        } else if (ticks >= LEAP_TICKS || wall.getType() != HitResult.Type.MISS) {
            pullBack(true);
        }
    }

    private void bite(int ticks) {
        if (!(level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity victim) || !canHit(victim) || distanceToSqr(victim) > TENDON * TENDON) {
            pullBack(false);
            return;
        }
        face(victim.position());
        if (ticks >= BITE_TICKS) {
            pullBack(false);
        } else if (ticks % BITE_EVERY == 0) {
            strikeClinging(victim, 0.6f);
            playBite();
        }
    }

    private void playBite() {
        level().playSound(null, head.getX(), head.getY(), head.getZ(), SoundsTC.TAINTED_SKELETON_BITE.get(), getSoundSource(), 1.0f,
                0.9f + random.nextFloat() * 0.2f);
    }

    /** The tendon brings the skull home from wherever it is. */
    private void pullBack(boolean stun) {
        stunned = stun;
        entityData.set(SPOT, getHeadOffset(0.0f).toVector3f());
        entityData.set(VICTIM, 0);
        setPhase(RETURN);
        playSound(SoundsTC.TAINTED_SKELETON_RETURN.get(), 1.0f, 1.0f);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPOT, NECK.toVector3f());
        builder.define(VICTIM, 0);
    }

    /** The skull is drawn along with the body, however far it is. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        return isHeadOff() ? box.minmax(head.getBoundingBox()).inflate(1.0) : box;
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
            case WARN, LEAP, BITE -> 1.0f;
            case RETURN -> 0.7f;
            case STAGGER -> 0.3f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_SKELETON_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_SKELETON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_SKELETON_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SKELETON_STEP, 0.15f, 0.8f);
    }
}
