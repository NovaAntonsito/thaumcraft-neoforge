package thaumcraft.common.entities.monster.boss;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Config;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.registry.TCEntities;
import thaumcraft.common.taint.TaintColony;
import thaumcraft.common.tiles.taint.TileTaintStructure;

/**
 * The mother heart, the boss of a tier 3 infestation, hanging in its arch of taint. Every 12 seconds it opens for 4;
 * closed, it takes a fifth of the damage. It raises tentacles under players on infected ground. When it dies its
 * arch comes down and the infestation drops to tier 2. Not in Thaumcraft.
 */
public class EntityTaintHeart extends Monster implements ITaintedMob {
    /** The cycle, on the game time so that the client follows it. */
    public static final int CYCLE = 240;
    public static final int OPENS = 160;
    /** One heartbeat, the same as the animation of the veins. */
    public static final int BEAT = 30;

    private static final EntityDataAccessor<Byte> ROTATION = SynchedEntityData.defineId(EntityTaintHeart.class, EntityDataSerializers.BYTE);
    private final ServerBossEvent bossInfo;
    @Nullable
    private BlockPos core;

    public EntityTaintHeart(EntityType<? extends EntityTaintHeart> type, Level world) {
        super(type, world);
        bossInfo = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward = 50;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public EntityTaintHeart(Level world) {
        this(TCEntities.TAINT_HEART.get(), world);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Config.TAINT_HEART_HEALTH.get());
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ARMOR, 4.0);
    }

    /** The core block it belongs to, and which way it faces. */
    public void setUp(BlockPos core, Rotation rotation) {
        this.core = core;
        entityData.set(ROTATION, (byte) rotation.ordinal());
    }

    public Rotation getStructureRotation() {
        return Rotation.values()[entityData.get(ROTATION) & 3];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROTATION, (byte) 0);
    }

    /** Ticks since it opened, or -1 while closed. */
    public static float openTicks(long time, float partialTicks) {
        long t = Math.floorMod(time, (long) CYCLE);
        return t >= OPENS ? t - OPENS + partialTicks : -1.0f;
    }

    public boolean isOpen() {
        return openTicks(level().getGameTime(), 0.0f) >= 0.0f;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world) || !isAlive()) return;
        long time = world.getGameTime();
        if (time % BEAT == 0) playSound(SoundsTC.TAINT_HEART_BEAT.get(), TaintColony.zoneVolume(3), 1.0f);
        if (time % CYCLE == OPENS) playSound(SoundsTC.TAINT_HEART_OPEN.get(), 3.0f, 1.0f);
        if (time % CYCLE == 0) playSound(SoundsTC.TAINT_HEART_CLOSE.get(), 3.0f, 1.0f);
        bossInfo.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 60 == 0) {
            int raised = 0;
            for (Player p : world.players()) {
                if (raised < 3 && !p.isCreative() && !p.isSpectator() && p.isAlive() && distanceToSqr(p) < 24 * 24) {
                    EntityTaintacle.spawnTentacles(this, p, 1.0f, 0.7f);
                    ++raised;
                }
            }
        }
        if (tickCount % 100 == 0 && core != null && world.isLoaded(core) && !(world.getBlockEntity(core) instanceof TileTaintStructure)) discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() instanceof ITaintedMob || source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false;
        if (!isOpen()) {
            amount *= 0.2f;
            if (!level().isClientSide) playSound(SoundsTC.TAINT_SHELL.get(), 1.0f, 0.8f);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (level() instanceof ServerLevel world && core != null && world.getBlockEntity(core) instanceof TileTaintStructure tile) {
            world.playSound(null, core, SoundsTC.TAINT_HEART_DEATH.get(), SoundSource.HOSTILE, TaintColony.zoneVolume(3), 1.0f);
            tile.heartKilled(world);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel world, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(world, source, recentlyHit);
        spawnAtLocation(ConfigItems.crystalEssence.get().makeCrystal(Aspect.FLUX, 6 + random.nextInt(5)));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof ITaintedMob) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof ITaintedMob || super.isAlliedTo(other);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossInfo.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossInfo.removePlayer(player);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        core = nbt.contains("Core") ? BlockPos.of(nbt.getLong("Core")) : null;
        entityData.set(ROTATION, nbt.getByte("Facing"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        if (core != null) nbt.putLong("Core", core.asLong());
        nbt.putByte("Facing", entityData.get(ROTATION));
    }

    /** The arteries reach the pillars of the arch, well out of its hit box. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.0);
    }

    // It hangs from its arch: nothing moves it.

    @Override
    public void move(MoverType type, Vec3 motion) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINT_HEART_HURT.get();
    }

    /** None of its own: {@link #die} plays one that reaches the whole land. */
    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }
}
