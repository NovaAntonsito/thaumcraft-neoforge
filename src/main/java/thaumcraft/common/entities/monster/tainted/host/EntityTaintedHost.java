package thaumcraft.common.entities.monster.tainted.host;

import java.util.EnumSet;
import java.util.List;

import org.joml.Vector3f;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;
import thaumcraft.common.registry.TCMobEffects;

/**
 * A vanilla mob the taint has torn open and taken over. Besides its bite, each host has one special attack made of
 * phases. The first phase always warns: the mob holds its loaded pose, and pink fibres on the floor mark where the
 * blow will land ({@link PacketFXTelegraph}). The place is fixed when the mark appears, so leaving it dodges the attack.
 * <p>
 * The phase is synced; both sides count its ticks on their own, which is what the models animate with.
 */
public abstract class EntityTaintedHost extends Monster implements ITaintedMob {
    /** No special attack going on. */
    public static final int IDLE = 0;
    /** The warning, common to every host. */
    public static final int WARN = 1;
    /** How many ticks before the blow the mark and the mob flash white. */
    public static final int FLASH = 4;

    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(EntityTaintedHost.class, EntityDataSerializers.BYTE);
    /** Who the attack has caught, or 0. */
    private static final EntityDataAccessor<Integer> CAUGHT = SynchedEntityData.defineId(EntityTaintedHost.class, EntityDataSerializers.INT);
    /** Where the attack goes, from the feet of this mob. */
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(EntityTaintedHost.class, EntityDataSerializers.VECTOR3);

    private int phaseTicks;
    private int specialCooldown = 40;
    private float suffered;
    /** Client only: how open the wound is, 0 to 1 or a little more, eased towards {@link #getOpenTarget()}. */
    private float open;
    private float openO;

    protected EntityTaintedHost(EntityType<? extends EntityTaintedHost> type, Level world) {
        super(type, world);
        xpReward = 8;
    }

    // ---- What each host defines ----

    /** Whether the special attack can start on this target from where the mob stands. */
    protected abstract boolean canUseSpecial(LivingEntity target);

    /** Start of the attack, already in the WARN phase: fix the place and show the mark. */
    protected abstract void startSpecial(LivingEntity target);

    /** One server tick of the attack. Move on with {@link #setPhase}; setPhase(IDLE) ends it. */
    protected abstract void tickSpecial(int phase, int ticks);

    /** Ticks between two special attacks. */
    protected abstract int getSpecialCooldown();

    /** How open the wound should be now (client animation). */
    public abstract float getOpenTarget();

    /** Ticks the WARN phase lasts, for the white flash at its end. */
    public abstract int getWarnTicks();

    // ---- Goals ----

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, specialAttackGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected final Goal specialAttackGoal() {
        return new SpecialAttackGoal();
    }

    /** Runs the special attack over the normal movement and melee. */
    private class SpecialAttackGoal extends Goal {
        SpecialAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return specialCooldown <= 0 && target != null && target.isAlive() && !isPassenger() && !isInWater() && canAttack(target)
                    && canUseSpecial(target);
        }

        @Override
        public boolean canContinueToUse() {
            return getPhase() != IDLE;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            suffered = 0.0f;
            setPhase(WARN);
            startSpecial(getTarget());
        }

        @Override
        public void tick() {
            tickSpecial(getPhase(), phaseTicks);
        }

        @Override
        public void stop() {
            setPhase(IDLE);
            setCaught(null);
            specialCooldown = getSpecialCooldown();
        }
    }

    // ---- Phases ----

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, (byte) IDLE);
        builder.define(CAUGHT, 0);
        builder.define(AIM, new Vector3f());
    }

    /** Who the attack has caught, on both sides, or null. */
    @Nullable
    public LivingEntity getCaught() {
        int id = entityData.get(CAUGHT);
        return id != 0 && level().getEntity(id) instanceof LivingEntity victim ? victim : null;
    }

    protected void setCaught(@Nullable LivingEntity victim) {
        entityData.set(CAUGHT, victim == null ? 0 : victim.getId());
    }

    /** Where the attack goes, from the feet of this mob. */
    public Vec3 getAim() {
        return new Vec3(entityData.get(AIM));
    }

    protected void setAim(Vec3 aim) {
        entityData.set(AIM, aim.toVector3f());
    }

    public int getPhase() {
        return entityData.get(PHASE);
    }

    public int getPhaseTicks() {
        return phaseTicks;
    }

    protected void setPhase(int phase) {
        entityData.set(PHASE, (byte) phase);
        phaseTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key) && level().isClientSide) {
            phaseTicks = 0;
        }
    }

    public void setSpecialCooldown(int ticks) {
        specialCooldown = ticks;
    }

    @Override
    public void tick() {
        super.tick();
        if (getPhase() != IDLE) {
            phaseTicks++;
        }
        if (level().isClientSide) {
            openO = open;
            open += (getOpenTarget() - open) * 0.35f;
        } else if (specialCooldown > 0) {
            specialCooldown--;
        }
    }

    public float getOpen(float partialTick) {
        return Mth.lerp(partialTick, openO, open);
    }

    /** Whether it is about to strike. An attack may warn again before its later blows. */
    public boolean isWarning() {
        return getPhase() == WARN;
    }

    /** 0 to 1 in the last ticks of the warning. */
    public float getFlash(float partialTick) {
        if (!isWarning()) {
            return 0.0f;
        }
        return Mth.clamp((phaseTicks + partialTick - (getWarnTicks() - FLASH)) / FLASH, 0.0f, 1.0f);
    }

    /** During an attack the body points where the blow goes instead of drifting after the head. */
    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        if (getPhase() != IDLE) {
            yBodyRot = getYRot();
            return animStep;
        }
        return super.tickHeadTurn(yRot, animStep);
    }

    // ---- Tools for the attacks ----

    /** The damage this mob has taken since the attack began, or since {@link #resetSuffered()}. */
    protected float getSuffered() {
        return suffered;
    }

    protected void resetSuffered() {
        suffered = 0.0f;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean hit = super.hurt(source, amount);
        if (hit) {
            suffered += before - getHealth();
        }
        return hit;
    }

    /** Whether a victim is light enough to be carried about. */
    protected static boolean canCarry(LivingEntity victim) {
        return victim.getBbWidth() <= 1.4f && victim.getBbHeight() <= 2.5f && !victim.isPassenger();
    }

    /**
     * Takes a held victim to a place, in steps no longer than the given one. It does not count as a fall.
     *
     * @param drift how much that place moves each tick
     */
    protected static void carry(LivingEntity victim, Vec3 to, Vec3 drift, double step) {
        Vec3 way = to.subtract(victim.position());
        if (victim instanceof Player) {
            // Players move on their own side and tell late where they are: correcting all of it at once makes them bounce.
            way = drift.add(way.subtract(drift).scale(0.35));
        }
        double length = way.length();
        victim.setDeltaMovement(length > step ? way.scale(step / length) : way);
        victim.hurtMarked = true;
        victim.fallDistance = 0.0f;
    }

    /** Shows a mark on the floor to everyone near. It goes away by itself, or at once if this mob dies. */
    protected void mark(PacketFXTelegraph.Shape shape, Vec3 pos, float yaw, float length, float width, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntity(this,
                new PacketFXTelegraph(getId(), shape, pos.x, pos.y, pos.z, yaw, length, width, ticks));
    }

    protected void face(Vec3 pos) {
        faceYaw((float) (Mth.atan2(pos.z - getZ(), pos.x - getX()) * Mth.RAD_TO_DEG) - 90.0f);
    }

    protected void faceYaw(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** Stands still, but keeps falling. */
    protected void stand() {
        setDeltaMovement(0.0, Math.min(getDeltaMovement().y, 0.0), 0.0);
    }

    /** Whoever the special attack can hit: no tainted mobs, no creative players. */
    protected boolean canHit(LivingEntity other) {
        return other != this && other.isAlive() && !(other instanceof ITaintedMob) && canAttack(other)
                && other.canBeSeenAsEnemy();
    }

    /** The living things standing in a circle, up to two blocks above it. */
    protected List<LivingEntity> victimsInCircle(Vec3 center, double radius) {
        return level().getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(center.x - radius, center.y - 1.0, center.z - radius, center.x + radius, center.y + 2.0, center.z + radius),
                e -> canHit(e) && e.position().subtract(center).horizontalDistanceSqr() <= Mth.square(radius + e.getBbWidth() / 2.0));
    }

    /** The point where the way from one place to another ends: the second one, or the first block in between. */
    protected Vec3 reach(Vec3 from, Vec3 to) {
        return level().clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getLocation();
    }

    /** The living things in a cone like the one the mark draws, widened by half the body of each, that no block covers. */
    protected List<LivingEntity> victimsInCone(Vec3 dir, float length, float farWidth) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(length, 1.0, length), e -> {
            if (!canHit(e)) {
                return false;
            }
            Vec3 to = e.position().subtract(position());
            double body = e.getBbWidth() / 2.0;
            double along = to.x * dir.x + to.z * dir.z;
            double across = Math.abs(to.x * dir.z - to.z * dir.x);
            return along > 0.0 && to.horizontalDistance() <= length + body
                    && across <= PacketFXTelegraph.coneHalfWidth((float) along, length, farWidth) + body && hasLineOfSight(e);
        });
    }

    /** A steady push along a direction, instead of the usual jolt of a blow. */
    protected void shove(LivingEntity victim, Vec3 dir, double speed) {
        double push = speed * (1.0 - victim.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
        victim.setDeltaMovement(dir.x * push, 0.08, dir.z * push);
        victim.hurtMarked = true;
    }

    /** A part of this mob's attack damage. Successive blows of one attack all count, past the vanilla half second. */
    protected boolean strike(LivingEntity victim, float part) {
        victim.invulnerableTime = 0;
        float damage = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * part;
        return victim.hurt(damageSources().mobAttack(this), damage);
    }

    /** A strike from something clinging to the victim: it does not push. */
    protected boolean strikeClinging(LivingEntity victim, float part) {
        Vec3 motion = victim.getDeltaMovement();
        boolean marked = victim.hurtMarked;
        boolean hit = strike(victim, part);
        victim.setDeltaMovement(motion);
        victim.hurtMarked = marked;
        return hit;
    }

    /** Holds the victim on its feet, or on the floor. It is renewed while the hold lasts and runs out by itself. */
    protected void hold(LivingEntity victim, boolean down) {
        victim.addEffect(new MobEffectInstance(TCMobEffects.TAINT_HOLD, 6, down ? 1 : 0, false, false, true), this);
    }

    protected void release(LivingEntity victim) {
        victim.removeEffect(TCMobEffects.TAINT_HOLD);
    }

    /** Bits of the ground under the mob. */
    protected void groundParticles(Vec3 pos, int count, double spread, double speed) {
        BlockState state = level().getBlockState(net.minecraft.core.BlockPos.containing(pos.x, pos.y - 0.2, pos.z));
        if (!state.isAir() && level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.x, pos.y + 0.1, pos.z, count, spread, 0.1, spread, speed);
        }
    }

    // ---- Tainted mob ----

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof ITaintedMob) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof ITaintedMob || super.isAlliedTo(other);
    }

    /** The bite poisons like that of the other tainted mobs. */
    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) {
            return false;
        }
        if (victim instanceof LivingEntity living) {
            int b0 = level().getDifficulty() == Difficulty.HARD ? 6 : level().getDifficulty() == Difficulty.NORMAL ? 3 : 0;
            if (b0 > 0 && random.nextInt(b0 + 1) > 2) {
                living.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, b0 * 20, 0), this);
            }
        }
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel world, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(world, source, recentlyHit);
        if (random.nextInt(4) == 0) {
            spawnAtLocation(ConfigItems.crystalEssence.get().makeCrystal(Aspect.FLUX, 1), getBbHeight() / 2.0f);
        }
    }

    /** No idle voice over an attack: it would cover the warning. */
    @Override
    public void playAmbientSound() {
        if (getPhase() == IDLE) {
            super.playAmbientSound();
        }
    }

    /** The wet crack of the body opening, when the taint takes it over. */
    protected void playGore(float pitch) {
        playSound(thaumcraft.common.lib.SoundsTC.GORE.get(), 1.0f, pitch);
    }
}
