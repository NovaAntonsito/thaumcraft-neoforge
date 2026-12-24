package thaumcraft.common.tiles.taint;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import thaumcraft.Config;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.lib.DamageSourceThaumcraft;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.blocks.world.taint.BlockTaintStructure;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.entities.monster.boss.EntityTaintHeart;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.projectile.EntityTaintSpore;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraft.common.registry.TCMobEffects;
import thaumcraft.common.taint.TaintBrood;
import thaumcraft.common.taint.TaintColony;
import thaumcraft.common.taint.TaintStructure;
import thaumcraft.common.taint.TaintTerrain;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.common.world.aura.AuraHandler;

/**
 * What a taint structure does. Not in Thaumcraft. Actions (a shot, a birth, an attack, the cage closing) are an
 * {@link #getActionTicks() clock} started here and followed by the renderer; the tick each thing happens on is a
 * constant below, so that both sides agree.
 */
public class TileTaintStructure extends TileThaumcraft {
    /** Mortar: swells, fires at this tick, and closes. */
    public static final int MORTAR_FIRE = 32;
    public static final int MORTAR_END = 94;
    /** Womb: the mob kicks, the doors open at this tick, and it comes out. */
    public static final int WOMB_OPEN = 34;
    public static final int WOMB_END = 102;
    /** Watcher: the ground is marked first; the tentacles strike at this tick (1.4 s to get out). */
    public static final int WATCHER_STRIKE = 28;
    public static final int WATCHER_END = 86;
    /** Rib cage: closed for this long, then open for at least as much. */
    public static final int CAGE_CLOSED = 100;
    /** The tick the ribs start to open again. */
    private static final int CAGE_OPENS = 84;
    /** Bellows: one breath, and the tick it blows out on. */
    public static final int BREATH = 60;
    public static final int BREATH_OUT = 35;
    /** Above this flux saturation the siphon and the bellows stop, short of what opens flux rifts. */
    private static final float ENOUGH_FLUX = 0.7f;
    /** Checks, one per 5 seconds, without a seed before a structure dies. */
    private static final int ORPHAN_LIMIT = 24;
    private static final int RESEED_TICKS = 600;

    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.54f, 0.2f, 0.69f), 3.0f);
    private static final DustParticleOptions DARK_PURPLE = new DustParticleOptions(new Vector3f(0.41f, 0.16f, 0.56f), 4.0f);
    private static final DustParticleOptions VIS = new DustParticleOptions(new Vector3f(0.62f, 0.91f, 1.0f), 1.0f);

    private Rotation rotation = Rotation.NONE;
    /** Where its seed stands. Null for structures placed by hand, which need none. */
    @Nullable
    private BlockPos seedPos;
    private int cooldown = 100;
    private boolean acting;
    private long actionStart;
    @Nullable
    private Vec3 target;

    private int ticks;
    private int orphan;
    private boolean ready;
    @Nullable
    private TaintColony colony;
    // The heart: its entity, a copy of the colony to regrow, and how long the seed has been dead.
    @Nullable
    private UUID heart;
    @Nullable
    private CompoundTag colonyCopy;
    private int seedless;

    // Client: where the eye looks, how alert it is, and how grown the moving parts are.
    public float lookYaw, lookYawO, lookPitch, lookPitchO, alert, alertO;
    public int age;

    public TileTaintStructure(BlockPos pos, BlockState state) {
        super(TCBlockEntities.TAINT_STRUCTURE.get(), pos, state);
    }

    public TaintStructure getKind() {
        return ((BlockTaintStructure) getBlockState().getBlock()).kind;
    }

    public Rotation getRotation() {
        return rotation;
    }

    public BlockPos getOrigin() {
        return getKind().originOf(worldPosition, rotation);
    }

    @Nullable
    public Vec3 getTarget() {
        return target;
    }

    /** Ticks since the current action started, or -1. */
    public float getActionTicks(float partialTicks) {
        return acting && level != null ? Math.max(0, level.getGameTime() - actionStart) + partialTicks : -1.0f;
    }

    private int actionTicks() {
        return acting ? (int) Math.max(0, level.getGameTime() - actionStart) : -1;
    }

    /** After the core is placed: which way it faces and the seed it serves (null if a player placed it). */
    public void setUp(Rotation rotation, @Nullable BlockPos seedPos) {
        this.rotation = rotation;
        this.seedPos = seedPos;
        syncTile(false);
        setChanged();
    }

    /** From blocks along the blueprint (origin at the corner of the origin block) to the world. */
    public Vec3 toWorld(double x, double y, double z) {
        BlockPos o = getOrigin();
        double dx = x - 0.5;
        double dz = z - 0.5;
        double rx = dx;
        double rz = dz;
        switch (rotation) {
            case CLOCKWISE_90 -> {
                rx = -dz;
                rz = dx;
            }
            case CLOCKWISE_180 -> {
                rx = -dx;
                rz = -dz;
            }
            case COUNTERCLOCKWISE_90 -> {
                rx = dz;
                rz = -dx;
            }
            default -> {
            }
        }
        return new Vec3(o.getX() + 0.5 + rx, o.getY() + y, o.getZ() + 0.5 + rz);
    }

    private void start(@Nullable Vec3 target) {
        acting = true;
        actionStart = level.getGameTime();
        this.target = target;
        syncTile(false);
        setChanged();
    }

    private void stop(int cooldown) {
        acting = false;
        this.cooldown = cooldown;
        syncTile(false);
        setChanged();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.HOSTILE, volume, pitch);
    }

    // ---- server

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileTaintStructure tile) {
        tile.tickServer((ServerLevel) level);
    }

    private void tickServer(ServerLevel world) {
        TaintStructure kind = getKind();
        if (!ready) {
            ready = true;
            TaintTerrain.holdAll(world, kind, getOrigin(), rotation);
        }
        ++ticks;
        if (colony != null && !colony.getSeed().isAlive()) colony = null;
        if (colony == null && seedPos != null && ticks % 20 == 1) colony = TaintColony.at(world, seedPos);
        if (kind == TaintStructure.HEART) tickHeart(world);
        if (ticks % 100 == 0 && checkOrphan(world)) return;
        if (ticks % 200 == 0) repair(world);
        if (Config.WUSS_MODE.get()) return;
        int tier = colony != null ? colony.getTier() : kind.tier;
        float speed = TaintColony.speed(tier);
        if (cooldown > 0) --cooldown;
        switch (kind) {
            case MORTAR -> tickMortar(world, speed);
            case SIPHON -> tickSiphon(world, speed);
            case WOMB -> tickWomb(world, speed);
            case WATCHER -> tickWatcher(world, tier, speed);
            case BELLOWS -> tickBellows(world);
            case RIBCAGE -> {
                if (actionTicks() == CAGE_OPENS) sound(SoundsTC.TAINT_RIBCAGE_OPEN.get(), 1.0f, 1.0f);
                if (acting && actionTicks() >= CAGE_CLOSED) stop(CAGE_CLOSED);
            }
            default -> {
            }
        }
    }

    /** Without its seed it lasts two minutes, or as long as the heart is there to regrow it. */
    private boolean checkOrphan(ServerLevel world) {
        if (seedPos == null || !world.isLoaded(seedPos)) return false;
        orphan = colony != null ? 0 : orphan + 1;
        if (orphan < ORPHAN_LIMIT || getKind() == TaintStructure.HEART) return false;
        world.destroyBlock(worldPosition, false);
        return true;
    }

    /** Regrows one missing block of the structure. */
    private void repair(ServerLevel world) {
        if (seedPos != null && colony == null) return;
        BlockPos origin = getOrigin();
        for (TaintStructure.Piece piece : getKind().pieces) {
            if (TaintTerrain.placePiece(world, origin, rotation, piece, false)) return;
        }
    }

    private void tickMortar(ServerLevel world, float speed) {
        int t = actionTicks();
        if (t < 0) {
            if (cooldown <= 0) {
                if (AuraHelper.getFlux(world, worldPosition) < 1.0f || colony == null && seedPos != null) {
                    cooldown = 100;
                    return;
                }
                start(null);
                sound(SoundsTC.TAINT_MORTAR_SWELL.get(), 1.5f, 1.0f);
            }
            return;
        }
        if (t == MORTAR_FIRE) {
            AuraHelper.drainFlux(world, worldPosition, 1.0f, false);
            Vec3 from = toWorld(0.5, 3.6, 0.5);
            sound(SoundsTC.TAINT_MORTAR_FIRE.get(), 3.0f, 1.0f);
            world.sendParticles(PURPLE, from.x, from.y, from.z, 24, 0.6, 0.2, 0.6, 0.0);
            for (int i = 0; i < 5; ++i) {
                BlockPos to = pickSporeTarget(world);
                if (to != null) world.addFreshEntity(EntityTaintSpore.lob(world, from, Vec3.atBottomCenterOf(to.above()), seedPos));
            }
        }
        if (t >= MORTAR_END) stop(Math.round(600 / speed));
    }

    /** Healthy ground 8 to 24 blocks away, still within reach of a seed. */
    @Nullable
    private BlockPos pickSporeTarget(ServerLevel world) {
        RandomSource random = world.random;
        for (int i = 0; i < 12; ++i) {
            double a = random.nextDouble() * Math.PI * 2.0;
            double d = 8.0 + random.nextDouble() * 16.0;
            BlockPos g = TaintTerrain.surface(world, getOrigin().offset(Mth.floor(Math.cos(a) * d), 0, Mth.floor(Math.sin(a) * d)), 12);
            if (g != null && !TaintHelper.isTaint(world.getBlockState(g)) && TaintHelper.isNearTaintSeed(world, g)) return g;
        }
        return null;
    }

    private void tickSiphon(ServerLevel world, float speed) {
        int every = Math.max(1, Math.round(40 / speed));
        if (ticks % every != 0) return;
        BlockPos mouth = BlockPos.containing(toWorld(4.5, 0.5, 0.5));
        if (AuraHandler.getFluxSaturation(world, worldPosition) < ENOUGH_FLUX) {
            // From the chunk with the most vis around it.
            BlockPos best = mouth;
            for (int x = -1; x <= 1; ++x) {
                for (int z = -1; z <= 1; ++z) {
                    BlockPos p = mouth.offset(x * 16, 0, z * 16);
                    if (AuraHelper.getVis(world, p) > AuraHelper.getVis(world, best)) best = p;
                }
            }
            float vis = AuraHelper.drainVis(world, best, 1.0f, false);
            if (vis > 0.0f) AuraHelper.polluteAura(world, worldPosition, vis, false);
        }
        if (ticks % (every * 30) == 0) bite(world, mouth);
        if (world.random.nextInt(4) == 0) sound(SoundsTC.TAINT_SIPHON_DRINK.get(), 0.8f, 0.9f + world.random.nextFloat() * 0.2f);
    }

    /** Shrinks the vis crystal under the mouth, down to nothing, for flux. */
    private void bite(ServerLevel world, BlockPos mouth) {
        for (BlockPos p : BlockPos.withinManhattan(mouth, 2, 1, 2)) {
            BlockState state = world.getBlockState(p);
            if (!TaintTerrain.isVisCrystal(state)) continue;
            int size = state.getValue(BlockCrystal.SIZE);
            if (size > 0) world.setBlockAndUpdate(p, state.setValue(BlockCrystal.SIZE, size - 1));
            else world.removeBlock(p, false);
            AuraHelper.polluteAura(world, worldPosition, 3.0f, true);
            world.playSound(null, p, SoundsTC.TAINT_SIPHON_BITE.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
            return;
        }
    }

    private void tickWomb(ServerLevel world, float speed) {
        int t = actionTicks();
        if (t < 0) {
            if (cooldown > 0) return;
            Vec3 door = toWorld(0.0, 1.0, 1.0);
            if (colony == null || world.getDifficulty() == Difficulty.PEACEFUL || !colony.hasRoomForMobs(world)
                    || !world.hasNearbyAlivePlayer(door.x, door.y, door.z, 48.0)) {
                cooldown = 100;
                return;
            }
            start(null);
            return;
        }
        if (t < WOMB_OPEN && t % 12 == 4) sound(SoundsTC.TAINT_WOMB_KICK.get(), 1.5f, 0.9f + t * 0.01f);
        if (t == WOMB_OPEN) {
            sound(SoundsTC.TAINT_WOMB_OPEN.get(), 2.0f, 1.0f);
            Vec3 p = toWorld(0.0, 1.0, 1.0);
            world.sendParticles(PURPLE, p.x, p.y, p.z, 20, 0.7, 0.8, 0.7, 0.0);
        }
        if (t == WOMB_OPEN + 4 && colony != null) {
            Vec3 in = toWorld(0.0, 0.0, 0.5);
            Vec3 out = toWorld(0.0, 0.0, 3.0);
            float yaw = (float) (Mth.atan2(out.z - in.z, out.x - in.x) * Mth.RAD_TO_DEG) - 90.0f;
            Mob mob = TaintBrood.birth(world, colony, in, yaw);
            if (mob != null) {
                mob.getNavigation().moveTo(out.x, out.y, out.z, 1.0);
                AuraHelper.drainFlux(world, worldPosition, 2.0f, false);
            }
        }
        if (t >= WOMB_END) stop(Math.round(900 / speed));
    }

    private Vec3 eye() {
        return toWorld(0.5, 5.1, 0.5);
    }

    private static boolean isPrey(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private boolean sees(Vec3 eye, Player p) {
        return level.clip(new ClipContext(eye, p.getEyePosition(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    @Nullable
    private Player findPrey(double range) {
        Vec3 eye = eye();
        Player best = null;
        for (Player p : level.players()) {
            double d = p.distanceToSqr(eye);
            if (!isPrey(p) || d > range * range || (best != null && d > best.distanceToSqr(eye)) || !sees(eye, p)) continue;
            best = p;
        }
        return best;
    }

    private void tickWatcher(ServerLevel world, int tier, float speed) {
        int t = actionTicks();
        if (t < 0) {
            if (cooldown > 0 || ticks % 10 != 0 || world.getDifficulty() == Difficulty.PEACEFUL) return;
            Player prey = findPrey(8 + tier * 8);
            if (prey == null) return;
            alarm(world, prey);
            // The tentacles need ground under the player.
            BlockPos ground = prey.blockPosition();
            for (int i = 0; i < 4 && !TaintTerrain.isSolid(world, ground.below()); ++i) ground = ground.below();
            if (!TaintTerrain.isSolid(world, ground.below())) {
                cooldown = 20;
                return;
            }
            double y = world.getBlockState(ground).getCollisionShape(world, ground).isEmpty() ? ground.getY()
                    : ground.getY() + world.getBlockState(ground).getCollisionShape(world, ground).max(net.minecraft.core.Direction.Axis.Y);
            start(new Vec3(prey.getX(), y, prey.getZ()));
            // Both last until the strike: the shriek at the eye, and the ground under whoever it saw.
            sound(SoundsTC.TAINT_WATCHER_SPOT.get(), 2.0f, 1.0f);
            world.playSound(null, target.x, target.y, target.z, SoundsTC.TAINT_WATCHER_MARK.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
            return;
        }
        if (target == null) {
            stop(100);
            return;
        }
        if (t == WATCHER_STRIKE) {
            world.playSound(null, target.x, target.y, target.z, SoundsTC.TAINT_WATCHER_STRIKE.get(), SoundSource.HOSTILE, 1.5f, 1.0f);
        }
        if (t == WATCHER_STRIKE || t == WATCHER_STRIKE + 20 || t == WATCHER_STRIKE + 40) {
            for (LivingEntity e : world.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(1.75, 2.0, 1.75))) {
                if (TaintColony.isTainted(e) || e.distanceToSqr(target.x, e.getY(), target.z) > 3.4) continue;
                if (e.hurt(DamageSourceThaumcraft.taint(world), t == WATCHER_STRIKE ? 4.0f : 2.0f)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 5, false, true));
                    e.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 60, 0, false, true));
                }
            }
        }
        if (t >= WATCHER_END) stop(Math.round(140 / speed));
    }

    /** Sends the tainted mobs around after the player. */
    private void alarm(ServerLevel world, Player prey) {
        for (Mob mob : world.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(32.0), TaintColony::isRoaming)) {
            if (mob.getTarget() == null) mob.setTarget(prey);
        }
    }

    private void tickBellows(ServerLevel world) {
        long time = world.getGameTime();
        if (time % BREATH == 0) sound(SoundsTC.TAINT_BELLOWS_IN.get(), 1.0f, 1.0f);
        if (time % BREATH != BREATH_OUT) return;
        Vec3 top = toWorld(0.5, 5.8, 0.5);
        sound(SoundsTC.TAINT_BELLOWS_OUT.get(), 1.5f, 1.0f);
        world.sendParticles(DARK_PURPLE, top.x, top.y, top.z, 30, 1.2, 0.4, 1.2, 0.0);
        // Clean air in, flux out, into the chunk with the least of it.
        RandomSource random = world.random;
        BlockPos to = worldPosition;
        for (int i = 0; i < 4; ++i) {
            BlockPos p = worldPosition.offset((random.nextInt(5) - 2) * 16, 0, (random.nextInt(5) - 2) * 16);
            if (world.isLoaded(p) && AuraHandler.getFluxSaturation(world, p) < AuraHandler.getFluxSaturation(world, to)) to = p;
        }
        if (AuraHandler.getFluxSaturation(world, to) < ENOUGH_FLUX) {
            AuraHelper.polluteAura(world, to, 0.5f + AuraHelper.drainVis(world, to, 1.0f, false) * 0.5f, false);
        }
        for (LivingEntity e : world.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(10.0, 6.0, 10.0))) {
            if (TaintColony.isTainted(e) || e.distanceToSqr(top) > 121.0 || (e instanceof Player p && !isPrey(p))) continue;
            e.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 70, 0, false, true));
        }
    }

    // ---- rib cage

    /** The seed was attacked. True while the cage is closed; the hit that closes it still lands. */
    public boolean guardSeed(ServerLevel world) {
        int t = actionTicks();
        if (t >= 0) return t < CAGE_CLOSED - 10;
        if (cooldown <= 0) {
            start(null);
            sound(SoundsTC.TAINT_RIBCAGE_CLOSE.get(), 2.0f, 1.0f);
        }
        return false;
    }

    // ---- heart

    private void tickHeart(ServerLevel world) {
        if (seedPos != null) {
            if (colony != null) {
                seedless = 0;
                if (ticks % 100 == 0) {
                    colonyCopy = colony.save();
                    setChanged();
                }
                if (ticks % 20 == 0) colony.getSeed().heal(1.0f);
                if (ticks % 30 == 0) growVein(world);
            } else if (world.isLoaded(seedPos) && ++seedless >= RESEED_TICKS && world.getDifficulty() != Difficulty.PEACEFUL) {
                seedless = 0;
                reseed(world);
            }
        }
        if (ticks % 20 != 0 || world.getDifficulty() == Difficulty.PEACEFUL) return;
        if (heart == null || (world.getEntity(heart) == null && world.isPositionEntityTicking(worldPosition) && ticks > 100)) {
            Vec3 p = toWorld(0.5, 1.75, 0.5);
            EntityTaintHeart e = new EntityTaintHeart(world);
            e.moveTo(p.x, p.y, p.z, 0.0f, 0.0f);
            e.setUp(worldPosition, rotation);
            if (world.addFreshEntity(e)) {
                heart = e.getUUID();
                syncTile(false);
                setChanged();
            }
        }
    }

    /** The heart is alive: its core cannot be broken. */
    public boolean isProtected() {
        return getKind() == TaintStructure.HEART && heart != null;
    }

    public void heartKilled(ServerLevel world) {
        heart = null;
        if (colony == null && seedPos != null) colony = TaintColony.at(world, seedPos);
        if (colony != null) colony.heartKilled(world);
        world.destroyBlock(worldPosition, true);
    }

    /** Regrows a dead seed in its place, with the colony it had. */
    private void reseed(ServerLevel world) {
        EntityTaintSeed seed = new EntityTaintSeed(world);
        seed.moveTo(seedPos.getX() + 0.5, seedPos.getY(), seedPos.getZ() + 0.5, world.random.nextInt(360), 0.0f);
        if (colonyCopy != null) seed.getColony().load(colonyCopy);
        if (world.addFreshEntity(seed)) {
            world.playSound(null, seedPos, SoundsTC.TAINT_GROW.get(), SoundSource.HOSTILE, 2.0f, 0.9f);
            world.sendParticles(PURPLE, seed.getX(), seed.getY() + 0.7, seed.getZ(), 30, 0.6, 0.6, 0.6, 0.0);
        }
    }

    /** Turns one more block of ground into vein, on the way to one of the structures or the seed. */
    private void growVein(ServerLevel world) {
        BlockPos origin = getOrigin();
        List<BlockPos> ends = new java.util.ArrayList<>();
        ends.add(seedPos);
        for (Map.Entry<BlockPos, TaintStructure> e : colony.getStructures().entrySet()) {
            if (e.getValue() != TaintStructure.HEART && e.getValue() != TaintStructure.RIBCAGE) ends.add(e.getKey());
        }
        BlockPos at = origin;
        for (BlockPos p : TaintTerrain.path(origin, ends.get(world.random.nextInt(ends.size())))) {
            BlockPos ground = TaintTerrain.surface(world, new BlockPos(p.getX(), at.getY(), p.getZ()), 4);
            if (ground == null) continue;
            at = ground;
            BlockState state = world.getBlockState(ground);
            if (state.is(ConfigBlocks.taintVein.get()) || state.is(ConfigBlocks.taintCrust.get())) continue;
            world.setBlockAndUpdate(ground, ConfigBlocks.taintVein.get().defaultBlockState());
            world.blockEvent(ground, ConfigBlocks.taintVein.get(), 1, 0);
            return;
        }
    }

    // ---- the end

    /** The core is gone: the rest falls apart and lets out some flux. */
    public void collapse(ServerLevel world) {
        TaintStructure kind = ((BlockTaintStructure) getBlockState().getBlock()).kind;
        BlockPos origin = kind.originOf(worldPosition, rotation);
        TaintTerrain.letGo(world, kind, origin, rotation);
        for (int i = kind.pieces.size() - 1; i >= 0; --i) {
            TaintStructure.Piece piece = kind.pieces.get(i);
            BlockPos p = origin.offset(piece.pos().rotate(rotation));
            if (world.getBlockState(p).is(piece.part().state(rotation).getBlock())) world.destroyBlock(p, false);
        }
        AuraHelper.polluteAura(world, worldPosition, 2.0f * kind.tier, true);
        world.sendParticles(DARK_PURPLE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 30, 1.0, 1.0, 1.0, 0.0);
        world.playSound(null, worldPosition, SoundsTC.TAINT_COLLAPSE.get(), SoundSource.HOSTILE, 2.0f, 1.0f);
        if (heart != null && world.getEntity(heart) instanceof EntityTaintHeart e) e.discard();
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide && ready) TaintTerrain.letGo(level, getKind(), getOrigin(), rotation);
        super.setRemoved();
    }

    // ---- client

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileTaintStructure tile) {
        ++tile.age;
        tile.tickClient(level);
    }

    private void puff(Level level, Vec3 p, double spread, double up) {
        RandomSource r = level.random;
        level.addParticle(r.nextBoolean() ? PURPLE : DARK_PURPLE, p.x + (r.nextDouble() - 0.5) * spread, p.y, p.z + (r.nextDouble() - 0.5) * spread, 0.0, up, 0.0);
    }

    private void tickClient(Level level) {
        RandomSource random = level.random;
        int t = actionTicks();
        switch (getKind()) {
            case SIPHON -> {
                // Flux out of the two vents, vis out of the ground into the mouth.
                if (random.nextInt(3) == 0) puff(level, toWorld(-0.5, 3.1, -0.5), 0.4, 0.08);
                if (random.nextInt(3) == 0) puff(level, toWorld(-1.5, 3.1, 0.5), 0.4, 0.08);
                double a = random.nextDouble() * Math.PI * 2.0;
                Vec3 p = toWorld(4.5 + Math.cos(a) * 0.8, 0.2 + random.nextDouble(), 0.5 + Math.sin(a) * 0.8);
                Vec3 m = toWorld(4.4, 1.6, 0.5).subtract(p).scale(0.08);
                level.addParticle(VIS, p.x, p.y, p.z, m.x, m.y, m.z);
            }
            case BELLOWS -> {
                long b = level.getGameTime() % BREATH;
                if (b >= BREATH_OUT && b < BREATH_OUT + 20) {
                    for (int i = 0; i < 3; ++i) {
                        double a = random.nextDouble() * Math.PI * 2.0;
                        double d = 1.0 + (b - BREATH_OUT) * 0.35 * random.nextDouble();
                        Vec3 c = toWorld(0.5, 5.6 - (b - BREATH_OUT) * 0.25, 0.5);
                        level.addParticle(random.nextBoolean() ? PURPLE : DARK_PURPLE, c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d,
                                Math.cos(a) * 0.08, -0.03, Math.sin(a) * 0.08);
                    }
                }
            }
            case WATCHER -> {
                lookYawO = lookYaw;
                lookPitchO = lookPitch;
                alertO = alert;
                Player prey = findPrey(32.0);
                float yaw = 0.7f * Mth.sin(age * 0.05f);
                float pitch = 0.1f;
                if (prey != null) {
                    Vec3 d = prey.getEyePosition().subtract(eye());
                    // The angle around +y from the front of the blueprint (+z), whatever way it is turned.
                    yaw = Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(d.x, d.z)) + rotation.ordinal() * 90.0f) * Mth.DEG_TO_RAD;
                    pitch = (float) -Mth.atan2(d.y, d.horizontalDistance());
                }
                float turn = Mth.wrapDegrees((yaw - lookYaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                lookYaw += turn * 0.2f;
                lookPitch += (pitch - lookPitch) * 0.2f;
                alert += ((prey != null ? 1.0f : 0.0f) - alert) * 0.15f;
                if (t >= 0 && t < WATCHER_STRIKE && target != null && random.nextBoolean()) puff(level, target.add(0, 0.1, 0), 3.0, 0.02);
                if (t == WATCHER_STRIKE && target != null) {
                    for (int i = 0; i < 20; ++i) puff(level, target.add(0, 0.2, 0), 3.0, 0.1);
                }
            }
            case WOMB -> {
                if (random.nextInt(8) == 0) puff(level, toWorld(0.0, 0.2, 1.2), 1.6, 0.03);
            }
            default -> {
            }
        }
    }

    // ---- data

    @Override
    protected void writeSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Rotation", rotation.ordinal());
        tag.putBoolean("Acting", acting);
        tag.putLong("Start", actionStart);
        if (target != null) {
            tag.putDouble("TX", target.x);
            tag.putDouble("TY", target.y);
            tag.putDouble("TZ", target.z);
        }
        if (heart != null) tag.putUUID("Heart", heart);
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        rotation = Rotation.values()[tag.getInt("Rotation") & 3];
        acting = tag.getBoolean("Acting");
        actionStart = tag.getLong("Start");
        target = tag.contains("TX") ? new Vec3(tag.getDouble("TX"), tag.getDouble("TY"), tag.getDouble("TZ")) : null;
        heart = tag.hasUUID("Heart") ? tag.getUUID("Heart") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (seedPos != null) tag.putLong("Seed", seedPos.asLong());
        tag.putInt("Cooldown", cooldown);
        tag.putInt("Orphan", orphan);
        tag.putInt("Seedless", seedless);
        if (colonyCopy != null) tag.put("Colony", colonyCopy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seedPos = tag.contains("Seed") ? BlockPos.of(tag.getLong("Seed")) : null;
        cooldown = tag.getInt("Cooldown");
        orphan = tag.getInt("Orphan");
        seedless = tag.getInt("Seedless");
        colonyCopy = tag.contains("Colony") ? tag.getCompound("Colony") : null;
    }
}
