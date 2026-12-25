package thaumcraft.common.entities.projectile;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import thaumcraft.Config;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.registry.TCEntities;
import thaumcraft.common.registry.TCMobEffects;
import thaumcraft.common.taint.TaintBrood;
import thaumcraft.common.taint.TaintColony;
import thaumcraft.common.taint.TaintTerrain;

/**
 * A spore thrown by a spore mortar. Where it lands the natural ground turns into taint, and sometimes a tainted
 * silverfish or endermite crawls out. Not in Thaumcraft.
 */
public class EntityTaintSpore extends Projectile {
    private static final double GRAVITY = 0.05;
    private static final int FLIGHT = 40;
    protected static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.7f, 0.35f, 0.85f), 2.0f);

    @Nullable
    private BlockPos seedPos;

    public EntityTaintSpore(EntityType<? extends EntityTaintSpore> type, Level world) {
        super(type, world);
    }

    /** A spore on a high arc that comes down on to after 2 seconds. */
    public static EntityTaintSpore lob(Level world, Vec3 from, Vec3 to, @Nullable BlockPos seedPos) {
        EntityTaintSpore e = new EntityTaintSpore(TCEntities.TAINT_SPORE.get(), world);
        e.launch(from, to, FLIGHT);
        e.seedPos = seedPos;
        return e;
    }

    /** Sends it on the arc that comes down on to after the given ticks. */
    protected void launch(Vec3 from, Vec3 to, int flight) {
        moveTo(from.x, from.y, from.z);
        // Each tick it moves and then gravity pulls, so it falls g * n * (n - 1) / 2 in n ticks.
        setDeltaMovement((to.x - from.x) / flight, (to.y - from.y) / flight + GRAVITY * (flight - 1) / 2.0, (to.z - from.z) / flight);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(TRAIL, getX(), getY() + 0.2, getZ(), 0.0, 0.0, 0.0);
        } else {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                burst((ServerLevel) level(), hit.getLocation());
                return;
            }
            if (tickCount > 400) {
                discard();
                return;
            }
        }
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        applyGravity();
    }

    protected void burst(ServerLevel world, Vec3 at) {
        discard();
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.1, at.z);
        world.playSound(null, pos, SoundsTC.TAINT_SPORE_BURST.get(), SoundSource.HOSTILE, 1.5f, 0.85f + random.nextFloat() * 0.3f);
        world.sendParticles(TRAIL, at.x, at.y + 0.3, at.z, 25, 0.9, 0.3, 0.9, 0.0);
        for (LivingEntity e : world.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5))) {
            if (!TaintColony.isTainted(e)) e.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 100, 0, false, true));
        }
        if (Config.WUSS_MODE.get()) return;
        int n = TaintTerrain.infect(world, pos, 2, true);
        if (n > 0 && seedPos != null && random.nextInt(5) == 0 && world.getDifficulty() != Difficulty.PEACEFUL) {
            TaintColony colony = TaintColony.at(world, seedPos);
            if (colony != null && colony.hasRoomForMobs(world)) TaintBrood.crawlOut(world, pos);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (seedPos != null) tag.putLong("Seed", seedPos.asLong());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Seed")) seedPos = BlockPos.of(tag.getLong("Seed"));
    }
}
