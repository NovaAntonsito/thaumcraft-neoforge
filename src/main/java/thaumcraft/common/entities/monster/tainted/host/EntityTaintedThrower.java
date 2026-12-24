package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * A tainted host that throws a piece of itself, tied to the body by a tendon, down a marked lane. The piece clings to
 * whoever it meets, and the tendon brings it home. The piece is a part of the entity, so it can be hit where it is seen.
 */
public abstract class EntityTaintedThrower extends EntityTaintedHost {
    public static final int THROW = 2;
    public static final int CLING = 3;
    public static final int RETURN = 4;
    public static final int STAGGER = 5;

    public static final int WARN_TICKS = 28;
    public static final int THROW_TICKS = 8;
    public static final int RETURN_TICKS = 10;
    private static final int STAGGER_TICKS = 30;
    /** How far past the target the throw ends, and how far the tendon stretches. */
    private static final double OVERSHOOT = 0.8;
    private static final double TENDON = 12.0;

    private final Piece piece = new Piece(this);
    private final PartEntity<?>[] parts = { piece };
    /** Whether the piece was knocked back or missed. */
    private boolean stunned;

    protected EntityTaintedThrower(EntityType<? extends EntityTaintedThrower> type, Level world) {
        super(type, world);
        // The piece needs an id of its own, next to this one, that both sides agree on.
        setId(ENTITY_COUNTER.getAndAdd(2) + 1);
    }

    // ---- What each thrower defines ----

    /** The place of the piece on the body, from the feet. */
    protected abstract Vec3 getSocket();

    protected abstract float getPieceSize();

    /** How far the target may be. */
    protected abstract double getReach();

    /** How high over its middle the throw rises. */
    protected abstract double getArc();

    /** How high on the target it aims, for the base of the piece. */
    protected abstract double getAimHeight(LivingEntity target);

    /** Whether the piece can be hit while it is off the body. */
    protected abstract boolean isPieceExposed();

    /** One tick clinging to a victim that is still there. End it with {@link #pullBack}. */
    protected abstract void tickCling(int ticks, LivingEntity victim);

    protected abstract SoundEvent getWarnSound();

    protected abstract SoundEvent getThrowSound();

    protected abstract SoundEvent getBiteSound();

    protected abstract SoundEvent getReturnSound();

    // ---- The piece ----

    private static final class Piece extends PartEntity<EntityTaintedThrower> {
        Piece(EntityTaintedThrower parent) {
            super(parent);
            refreshDimensions();
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return EntityDimensions.scalable(getParent().getPieceSize(), getParent().getPieceSize());
        }

        @Override
        public boolean isPickable() {
            return getParent().isPieceOff() && getParent().isPieceExposed();
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return getParent().hurtPiece(source, amount);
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
        piece.setId(id + 1);
    }

    public boolean isPieceOff() {
        int p = getPhase();
        return p == THROW || p == RETURN || isClinging();
    }

    /** Whether the piece is on its victim. */
    protected boolean isClinging() {
        return getPhase() == CLING;
    }

    /** The base of the piece, from the feet of this mob. */
    public Vec3 getPieceOffset(float partialTick) {
        float time = getPhaseTicks() + partialTick;
        Vec3 socket = getSocket();
        if (isClinging()) {
            LivingEntity victim = getCaught();
            if (victim == null) {
                return getAim();
            }
            // On the near side of its body.
            Vec3 at = victim.getPosition(partialTick).add(0.0, getAimHeight(victim), 0.0).subtract(getPosition(partialTick));
            Vec3 flat = at.multiply(1.0, 0.0, 1.0);
            return flat.lengthSqr() < 0.01 ? at : at.subtract(flat.normalize().scale(victim.getBbWidth() / 2.0 + getPieceSize() / 3.0));
        }
        return switch (getPhase()) {
            case THROW -> {
                double k = Mth.clamp(time / THROW_TICKS, 0.0, 1.0);
                yield socket.lerp(getAim(), k).add(0.0, getArc() * 4.0 * k * (1.0 - k), 0.0);
            }
            case RETURN -> {
                double k = Mth.clamp(time / RETURN_TICKS, 0.0, 1.0);
                yield getAim().lerp(socket, k * k).add(0.0, getArc() * 4.0 * k * (1.0 - k), 0.0);
            }
            default -> socket;
        };
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 old = piece.position();
        piece.setPos(position().add(getPieceOffset(0.0f)));
        piece.xo = piece.xOld = old.x;
        piece.yo = piece.yOld = old.y;
        piece.zo = piece.zOld = old.z;
    }

    /** A blow to the piece off the body, besides hurting, breaks the attack. */
    private boolean hurtPiece(DamageSource source, float amount) {
        boolean hit = hurt(source, amount);
        if (hit && !level().isClientSide && isAlive() && (getPhase() == THROW || isClinging())) {
            pullBack(true);
        }
        return hit;
    }

    // ---- The attack ----

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 0.25 && d < getReach() * getReach() && Math.abs(target.getY() - getY()) < 3.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        stunned = false;
        face(target.position());
        Vec3 to = target.position().subtract(position());
        Vec3 flat = to.multiply(1.0, 0.0, 1.0);
        setAim(to.add(flat.normalize().scale(OVERSHOOT)).add(0.0, getAimHeight(target), 0.0));
        mark(PacketFXTelegraph.Shape.LANE, position(), getYRot(), (float) (flat.length() + OVERSHOOT), getPieceSize() + 0.3f, WARN_TICKS + THROW_TICKS);
        playSound(getWarnSound(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        if (isClinging()) {
            LivingEntity victim = getCaught();
            if (victim == null || !canHit(victim) || distanceToSqr(victim) > TENDON * TENDON) {
                pullBack(false);
                return;
            }
            face(victim.position());
            tickCling(ticks, victim);
            return;
        }
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(THROW);
                    playSound(getThrowSound(), 1.2f, 1.0f);
                }
            }
            case THROW -> fly(ticks);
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

    private void fly(int ticks) {
        Vec3 mid = position().add(0.0, getPieceSize() / 2.0, 0.0);
        Vec3 from = mid.add(getPieceOffset(-1.0f));
        Vec3 to = mid.add(getPieceOffset(0.0f));
        HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        // The middle of the piece has to touch the body: the skull just passes over a ducking player.
        LivingEntity caught = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), this::canHit)) {
            AABB box = e.getBoundingBox().inflate(getPieceSize() / 2.0, 0.05, getPieceSize() / 2.0);
            double d = e.distanceToSqr(from);
            if (d < nearest && (box.contains(from) || box.clip(from, to).isPresent())) {
                nearest = d;
                caught = e;
            }
        }
        if (caught != null) {
            // A raised shield stops it.
            if (strikeClinging(caught, 0.6f)) {
                setCaught(caught);
                resetSuffered();
                setPhase(CLING);
                playBite();
            } else {
                pullBack(true);
            }
        } else if (ticks >= THROW_TICKS || wall.getType() != HitResult.Type.MISS) {
            pullBack(true);
        }
    }

    protected void playBite() {
        level().playSound(null, piece.getX(), piece.getY(), piece.getZ(), getBiteSound(), getSoundSource(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
    }

    /** The tendon brings the piece home from wherever it is, and lets go of the victim. */
    protected void pullBack(boolean stun) {
        stunned = stun;
        LivingEntity victim = getCaught();
        if (victim != null) {
            release(victim);
        }
        setAim(getPieceOffset(0.0f));
        setCaught(null);
        setPhase(RETURN);
        playSound(getReturnSound(), 1.0f, 1.0f);
    }

    /** The piece is drawn along with the body, however far it is. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        return isPieceOff() ? box.minmax(piece.getBoundingBox()).inflate(1.0) : box;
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
            case IDLE -> 0.0f;
            case RETURN -> 0.7f;
            case STAGGER -> 0.3f;
            default -> 1.0f;
        };
    }
}
