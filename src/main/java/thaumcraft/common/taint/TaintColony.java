package thaumcraft.common.taint;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import thaumcraft.Config;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.entities.monster.boss.EntityTaintHeart;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.tiles.taint.TileTaintStructure;
import thaumcraft.common.world.aura.AuraHandler;

/**
 * The infestation around one taint seed: its tier, the structures it has grown and the one it is growing. Not in
 * Thaumcraft. It lives in the seed ({@link EntityTaintSeed}), which ticks and saves it.
 * <ul>
 * <li>Tier 1, outbreak: a new seed. Siphon and mortar.</li>
 * <li>Tier 2, colony: enough infected blocks and flux. Womb and watchers.</li>
 * <li>Tier 3, heart: more of both, with a living womb and watcher. Heart, rib cage and bellows.</li>
 * </ul>
 * Each tier reaches further and works faster. It drops back to 1 without wombs and with little flux, and from 3 to 2
 * when the heart dies.
 */
public class TaintColony {
    public static final int MAX_TIER = 3;
    /** The structures each tier wants, in the order they grow. */
    private static final List<List<TaintStructure>> WANTED = List.of(
            List.of(TaintStructure.SIPHON, TaintStructure.MORTAR),
            List.of(TaintStructure.SIPHON, TaintStructure.MORTAR, TaintStructure.WOMB, TaintStructure.WATCHER, TaintStructure.WATCHER),
            List.of(TaintStructure.HEART, TaintStructure.SIPHON, TaintStructure.MORTAR, TaintStructure.WOMB, TaintStructure.WATCHER,
                    TaintStructure.RIBCAGE, TaintStructure.BELLOWS, TaintStructure.WATCHER, TaintStructure.BELLOWS));
    private static final int[] MOB_CAP = {4, 7, 10};
    /** Blocks above and below the seed where structures grow and infected blocks are counted. */
    private static final int HEIGHT = 32;

    private final EntityTaintSeed seed;
    private int tier = 1;
    private int infected;
    private float flux;
    private int planTimer = 200;
    /** Ticks in this tier. */
    private int tierAge;
    private int heartCooldown;
    private final Map<BlockPos, TaintStructure> structures = new java.util.LinkedHashMap<>();
    @Nullable
    private Site site;
    // The count of infected blocks goes one chunk per tick.
    private int scanIndex;
    private int scanCount;

    /** A structure that is still growing, block by block; the core comes last. */
    private static final class Site {
        final TaintStructure kind;
        final BlockPos origin;
        final Rotation rotation;
        int index;

        Site(TaintStructure kind, BlockPos origin, Rotation rotation) {
            this.kind = kind;
            this.origin = origin;
            this.rotation = rotation;
        }
    }

    public TaintColony(EntityTaintSeed seed) {
        this.seed = seed;
    }

    // ---- numbers

    public int getTier() {
        return tier;
    }

    /** Infected blocks around the seed, as of the last full count. */
    public int getInfected() {
        return infected;
    }

    /** Flux over base aura, averaged over the chunks around the seed. */
    public float getFlux() {
        return flux;
    }

    public Map<BlockPos, TaintStructure> getStructures() {
        return structures;
    }

    @Nullable
    public TaintStructure getGrowing() {
        return site == null ? null : site.kind;
    }

    /** The volume of a sound that is heard all over the land of a seed of this tier, still a third of it at the edge. */
    public static float zoneVolume(int tier) {
        return range(tier) * 1.5f / 16.0f;
    }

    /** How far the taint of a seed of this tier lives and spreads. */
    public static int range(int tier) {
        return Config.TAINT_SPREAD_AREA.get() * (tier + 1) / 2;
    }

    /** How much faster than tier 1 the taint spreads and the structures work. */
    public static float speed(int tier) {
        return 0.5f + tier * 0.5f;
    }

    public boolean has(TaintStructure kind) {
        return structures.containsValue(kind);
    }

    private int count(TaintStructure kind) {
        int n = site != null && site.kind == kind ? 1 : 0;
        for (TaintStructure s : structures.values()) {
            if (s == kind) ++n;
        }
        return n;
    }

    public boolean isActive() {
        return Config.TAINT_TIERS.get() && !Config.WUSS_MODE.get();
    }

    /** Whether there is room for another tainted mob. */
    public boolean hasRoomForMobs(ServerLevel world) {
        return countMobs(world) < MOB_CAP[tier - 1];
    }

    public int countMobs(ServerLevel world) {
        return world.getEntitiesOfClass(Mob.class, new AABB(seed.blockPosition()).inflate(range(tier)), TaintColony::isRoaming).size();
    }

    /** Tainted mobs that walk around: not the seed, the heart or tentacles. */
    public static boolean isRoaming(Mob mob) {
        return mob.isAlive() && isTainted(mob) && !(mob instanceof EntityTaintSeed) && !(mob instanceof EntityTaintHeart)
                && !(mob instanceof EntityTaintacle);
    }

    public static boolean isTainted(net.minecraft.world.entity.Entity e) {
        return e instanceof ITaintedMob || (e instanceof net.minecraft.world.entity.LivingEntity le && EntityUtils.getChampionMod(le) == 13);
    }

    /** The colony whose seed stands at pos. */
    @Nullable
    public static TaintColony at(ServerLevel world, BlockPos pos) {
        List<EntityTaintSeed> list = world.getEntitiesOfClass(EntityTaintSeed.class, new AABB(pos).inflate(1.5), EntityTaintSeed::isAlive);
        return list.isEmpty() ? null : list.get(0).getColony();
    }

    /** The closest colony with its seed within range. */
    @Nullable
    public static TaintColony nearest(ServerLevel world, BlockPos pos, double range) {
        EntityTaintSeed best = null;
        for (EntityTaintSeed s : world.getEntitiesOfClass(EntityTaintSeed.class, new AABB(pos).inflate(range), EntityTaintSeed::isAlive)) {
            if (best == null || s.blockPosition().distSqr(pos) < best.blockPosition().distSqr(pos)) best = s;
        }
        return best == null ? null : best.getColony();
    }

    public EntityTaintSeed getSeed() {
        return seed;
    }

    // ---- life

    public void tick(ServerLevel world) {
        if (!isActive()) {
            return;
        }
        scan(world);
        ++tierAge;
        if (heartCooldown > 0) --heartCooldown;
        if (seed.tickCount % 100 == 0) {
            structures.entrySet().removeIf(e -> world.isLoaded(e.getKey()) && !world.getBlockState(e.getKey()).is(e.getValue().block()));
            updateTier(world);
        }
        if (site != null) {
            if (seed.tickCount % Math.max(1, Math.round(6 / speed(tier))) == 0) grow(world, false);
        } else if (--planTimer <= 0) {
            boolean planted = plan(world);
            float wait = planted ? Config.TAINT_STRUCTURE_INTERVAL.get() * 20 : 200;
            planTimer = Math.max(1, Math.round(wait / speed(tier)));
        }
    }

    private void updateTier(ServerLevel world) {
        float sum = 0.0f;
        for (int x = -1; x <= 1; ++x) {
            for (int z = -1; z <= 1; ++z) {
                sum += AuraHandler.getFluxSaturation(world, seed.blockPosition().offset(x * 16, 0, z * 16));
            }
        }
        flux = sum / 9.0f;
        float flux2 = Config.TAINT_TIER2_FLUX.get() / 100.0f;
        float flux3 = Config.TAINT_TIER3_FLUX.get() / 100.0f;
        boolean settled = tierAge >= Config.TAINT_TIER_MINUTES.get() * 1200;
        if (tier == 1 && settled && infected >= Config.TAINT_TIER2_BLOCKS.get() && flux >= flux2) {
            setTier(world, 2);
        } else if (tier == 2 && settled && infected >= Config.TAINT_TIER3_BLOCKS.get() && flux >= flux3 && has(TaintStructure.WOMB)
                && has(TaintStructure.WATCHER) && heartCooldown <= 0) {
            setTier(world, 3);
        } else if (tier == 2 && !has(TaintStructure.WOMB) && flux < flux2 / 2.0f) {
            setTier(world, 1);
        } else if (tier == 3 && count(TaintStructure.HEART) == 0 && flux < flux2) {
            setTier(world, 2);
        }
    }

    public void setTier(ServerLevel world, int t) {
        t = Mth.clamp(t, 1, MAX_TIER);
        if (t > tier) {
            world.playSound(null, seed.blockPosition(), SoundsTC.TAINT_TIER_UP.get(), SoundSource.HOSTILE, zoneVolume(t), 1.0f);
            planTimer = Math.min(planTimer, 100);
        }
        if (t != tier) tierAge = 0;
        tier = t;
        TaintHelper.addTaintSeed(world, seed.blockPosition(), tier);
    }

    /** The heart died: back to a colony, and no new heart for a while. */
    public void heartKilled(ServerLevel world) {
        heartCooldown = Config.TAINT_HEART_COOLDOWN.get() * 1200;
        if (tier == MAX_TIER) setTier(world, 2);
    }

    private void scan(ServerLevel world) {
        BlockPos c = seed.blockPosition();
        int r = range(tier);
        int x0 = SectionPos.blockToSectionCoord(c.getX() - r);
        int z0 = SectionPos.blockToSectionCoord(c.getZ() - r);
        int w = SectionPos.blockToSectionCoord(c.getX() + r) - x0 + 1;
        int d = SectionPos.blockToSectionCoord(c.getZ() + r) - z0 + 1;
        if (scanIndex >= w * d) {
            infected = scanCount;
            scanCount = 0;
            scanIndex = 0;
        }
        LevelChunk chunk = world.getChunkSource().getChunkNow(x0 + scanIndex % w, z0 + scanIndex / w);
        ++scanIndex;
        if (chunk == null) return;
        int bottom = chunk.getSectionIndex(Math.max(world.getMinBuildHeight(), c.getY() - HEIGHT));
        int top = chunk.getSectionIndex(Math.min(world.getMaxBuildHeight() - 1, c.getY() + HEIGHT));
        for (int i = bottom; i <= top; ++i) {
            LevelChunkSection section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(TaintHelper::isTaint)) continue;
            section.getStates().count((state, n) -> {
                if (TaintHelper.isTaint(state)) scanCount += n;
            });
        }
    }

    // ---- growing structures

    /** Picks what is missing and starts growing it. False if nothing is missing or there is no place for it. */
    private boolean plan(ServerLevel world) {
        Map<TaintStructure, Integer> seen = new EnumMap<>(TaintStructure.class);
        List<TaintStructure> tried = new ArrayList<>();
        for (TaintStructure kind : WANTED.get(tier - 1)) {
            int nth = seen.merge(kind, 1, Integer::sum);
            if (tried.contains(kind) || count(kind) >= nth || (kind == TaintStructure.HEART && heartCooldown > 0)) continue;
            tried.add(kind);
            if (startGrowing(world, kind)) return true;
        }
        return false;
    }

    /** Looks for a place on infected ground for the structure and starts growing it there. */
    public boolean startGrowing(ServerLevel world, TaintStructure kind) {
        if (site != null) return false;
        Site s = findSite(world, kind);
        if (s == null) return false;
        site = s;
        AuraHelper.drainFlux(world, s.origin, 2.0f, false);
        return true;
    }

    @Nullable
    private Site findSite(ServerLevel world, TaintStructure kind) {
        BlockPos c = seed.blockPosition();
        if (kind == TaintStructure.RIBCAGE) {
            Rotation r = Rotation.getRandom(world.random);
            return fits(world, kind, c, r) ? new Site(kind, c, r) : null;
        }
        if (kind == TaintStructure.SIPHON) {
            Site s = siteAtCrystal(world);
            if (s != null) return s;
        }
        int near = kind.radius + 2;
        int far = Math.min(range(tier) / 2, near + 4 + tier * 4);
        for (int i = 0; i < 48; ++i) {
            double a = world.random.nextDouble() * Math.PI * 2.0;
            double d = Mth.lerp(world.random.nextDouble(), near, far);
            BlockPos g = TaintTerrain.surface(world, c.offset(Mth.floor(Math.cos(a) * d), 0, Mth.floor(Math.sin(a) * d)), 10);
            if (g == null) continue;
            Rotation r = Rotation.getRandom(world.random);
            if (fits(world, kind, g.above(), r)) return new Site(kind, g.above(), r);
        }
        return null;
    }

    /** A place for the siphon with its mouth, 4 blocks from its origin, on a vis crystal. */
    @Nullable
    private Site siteAtCrystal(ServerLevel world) {
        BlockPos c = seed.blockPosition();
        for (BlockPos p : BlockPos.withinManhattan(c, 14, 6, 14)) {
            if (!TaintTerrain.isVisCrystal(world.getBlockState(p))) continue;
            for (Rotation r : Rotation.getShuffled(world.random)) {
                BlockPos o = p.immutable().subtract(new BlockPos(4, 0, 0).rotate(r));
                if (fits(world, TaintStructure.SIPHON, o, r)) return new Site(TaintStructure.SIPHON, o, r);
            }
        }
        return null;
    }

    /** Infected ground, far enough from the seed and the other structures, with room and something to stand on. */
    private boolean fits(ServerLevel world, TaintStructure kind, BlockPos origin, Rotation rotation) {
        if (kind != TaintStructure.RIBCAGE) {
            if (!TaintHelper.isTaint(world.getBlockState(origin.below()))) return false;
            if (origin.distSqr(seed.blockPosition()) < Mth.square(kind.radius + 2)) return false;
            for (Map.Entry<BlockPos, TaintStructure> e : structures.entrySet()) {
                if (e.getValue() == TaintStructure.RIBCAGE) continue;
                BlockPos p = e.getKey();
                double dx = p.getX() - origin.getX();
                double dz = p.getZ() - origin.getZ();
                if (dx * dx + dz * dz < Mth.square(kind.radius + e.getValue().radius)) return false;
            }
        }
        for (BlockPos p : kind.free) {
            if (!TaintTerrain.canGrowInto(world.getBlockState(origin.offset(p.rotate(rotation))))) return false;
        }
        if (!TaintTerrain.canGrowInto(world.getBlockState(kind.coreAt(origin, rotation)))) return false;
        int hanging = 0;
        int base = 0;
        for (TaintStructure.Piece piece : kind.pieces) {
            BlockPos p = origin.offset(piece.pos().rotate(rotation));
            boolean room = TaintTerrain.canGrowInto(world.getBlockState(p));
            if (piece.pos().getY() == 0) {
                ++base;
                if (!room && !TaintTerrain.isGround(world.getBlockState(p))) return false;
                if (!TaintTerrain.isSolid(world, p.below()) && !TaintTerrain.isSolid(world, p.below(2))) ++hanging;
            } else if (!room && !(piece.pos().getY() == 1 && TaintTerrain.isGround(world.getBlockState(p)))) {
                return false;
            }
        }
        return hanging * 4 <= base;
    }

    private void grow(ServerLevel world, boolean quiet) {
        Site s = site;
        if (!world.isLoaded(s.origin)) return;
        while (s.index < s.kind.pieces.size()) {
            TaintStructure.Piece piece = s.kind.pieces.get(s.index++);
            if (TaintTerrain.placePiece(world, s.origin, s.rotation, piece, quiet)) return;
        }
        site = null;
        placeCore(world, s.kind, s.origin, s.rotation);
    }

    private void placeCore(ServerLevel world, TaintStructure kind, BlockPos origin, Rotation rotation) {
        BlockPos core = kind.coreAt(origin, rotation);
        if (!TaintTerrain.canGrowInto(world.getBlockState(core)) && !TaintTerrain.isGround(world.getBlockState(core))) return;
        world.setBlockAndUpdate(core, kind.block().defaultBlockState());
        if (world.getBlockEntity(core) instanceof TileTaintStructure tile) {
            tile.setUp(rotation, seed.blockPosition());
            structures.put(core, kind);
            world.playSound(null, core, SoundsTC.TAINT_GROW.get(), SoundSource.HOSTILE, 2.0f, 1.0f);
        }
    }

    // ---- shortcuts for the commands

    /** Grows the structure at once. */
    public boolean growNow(ServerLevel world, TaintStructure kind) {
        site = null;
        if (!startGrowing(world, kind)) return false;
        while (site != null) grow(world, true);
        return true;
    }

    /** Brings the infestation to the tier at once: ground, flux and structures. Returns how many structures grew. */
    public int growTo(ServerLevel world, int t) {
        setTier(world, t);
        heartCooldown = 0;
        BlockPos c = seed.blockPosition();
        TaintTerrain.infect(world, c, new int[] {9, 16, 24}[tier - 1], true);
        float want = tier == 1 ? 0.15f : tier == 2 ? 0.35f : 0.6f;
        for (int x = -2; x <= 2; ++x) {
            for (int z = -2; z <= 2; ++z) {
                BlockPos p = c.offset(x * 16, 0, z * 16);
                float missing = want * AuraHandler.getAuraBase(world, p) - AuraHandler.getFlux(world, p);
                if (missing > 0.0f) AuraHandler.addFlux(world, p, missing);
            }
        }
        int grown = 0;
        for (int i = 0; i < 60 && structures.size() < WANTED.get(tier - 1).size(); ++i) {
            site = null;
            if (plan(world)) {
                while (site != null) grow(world, true);
                ++grown;
            }
        }
        return grown;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Tier", tier);
        tag.putInt("Infected", infected);
        tag.putInt("Age", tierAge);
        tag.putInt("Plan", planTimer);
        tag.putInt("HeartCooldown", heartCooldown);
        long[] pos = new long[structures.size()];
        int[] kinds = new int[structures.size()];
        int i = 0;
        for (Map.Entry<BlockPos, TaintStructure> e : structures.entrySet()) {
            pos[i] = e.getKey().asLong();
            kinds[i++] = e.getValue().ordinal();
        }
        tag.putLongArray("Structures", pos);
        tag.putIntArray("Kinds", kinds);
        if (site != null) {
            CompoundTag s = new CompoundTag();
            s.putInt("Kind", site.kind.ordinal());
            s.putLong("Origin", site.origin.asLong());
            s.putInt("Rotation", site.rotation.ordinal());
            s.putInt("Index", site.index);
            tag.put("Site", s);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        tier = Mth.clamp(tag.getInt("Tier"), 1, MAX_TIER);
        infected = tag.getInt("Infected");
        tierAge = tag.getInt("Age");
        planTimer = tag.getInt("Plan");
        heartCooldown = tag.getInt("HeartCooldown");
        structures.clear();
        long[] pos = tag.getLongArray("Structures");
        int[] kinds = tag.getIntArray("Kinds");
        TaintStructure[] all = TaintStructure.values();
        for (int i = 0; i < pos.length && i < kinds.length; ++i) {
            if (kinds[i] >= 0 && kinds[i] < all.length) structures.put(BlockPos.of(pos[i]), all[kinds[i]]);
        }
        site = null;
        if (tag.contains("Site")) {
            CompoundTag s = tag.getCompound("Site");
            int kind = s.getInt("Kind");
            if (kind >= 0 && kind < all.length) {
                site = new Site(all[kind], BlockPos.of(s.getLong("Origin")), Rotation.values()[s.getInt("Rotation") & 3]);
                site.index = s.getInt("Index");
            }
        }
    }
}
