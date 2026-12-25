package thaumcraft.common.taint;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.entities.monster.tainted.host.TaintedHosts;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.registry.TCEntities;

/** The tainted mobs the structures bring into the world, by the tier of the infestation. */
public final class TaintBrood {
    /** On the persistent data of a mob: the tier it came with. Marks what a womb or a spore brought. */
    public static final String TIER_TAG = "thaumcraft.taint_tier";
    /** Most mobs of the highest tier alive at once around a seed, from tier 2. */
    private static final int ELITE_CAP = 2;

    private static final List<Supplier<? extends EntityType<? extends Mob>>> TIER1 = List.of(() -> EntityType.ZOMBIE, () -> EntityType.HUSK,
            () -> EntityType.SKELETON, () -> EntityType.SPIDER);
    private static final List<Supplier<? extends EntityType<? extends Mob>>> TIER2 = List.of(() -> EntityType.ZOMBIE_VILLAGER,
            () -> EntityType.SLIME, () -> EntityType.CREEPER, () -> EntityType.PILLAGER, () -> EntityType.PHANTOM,
            TCEntities.BRAINY_ZOMBIE, TCEntities.INHABITED_ZOMBIE);
    private static final List<Supplier<? extends EntityType<? extends Mob>>> TIER3 = List.of(() -> EntityType.ENDERMAN, () -> EntityType.EVOKER,
            () -> EntityType.VINDICATOR, TCEntities.CULTIST_KNIGHT, TCEntities.ELDRITCH_CRAB);
    private static final List<Supplier<? extends EntityType<? extends Mob>>> GROUND = List.of(() -> EntityType.SILVERFISH, () -> EntityType.ENDERMITE);

    private TaintBrood() {
    }

    /** What a womb gives birth to: mostly mobs of the tier of the infestation, and the lesser ones. */
    @Nullable
    public static Mob birth(ServerLevel world, TaintColony colony, Vec3 pos, float yaw) {
        int tier = colony.getTier();
        RandomSource random = world.random;
        List<Supplier<? extends EntityType<? extends Mob>>> pool = new ArrayList<>(TIER1);
        int born = 1;
        if (tier >= 2 && random.nextInt(3) > 0) {
            boolean elite = tier >= 3 && random.nextBoolean();
            int elites = world.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(colony.getSeed().blockPosition())
                    .inflate(TaintColony.range(tier)), m -> m.isAlive() && m.getPersistentData().getInt(TIER_TAG) >= tier).size();
            if (elite && elites < ELITE_CAP) {
                pool = TIER3;
                born = 3;
            } else if (tier >= 3 || elites < ELITE_CAP) {
                pool = TIER2;
                born = 2;
            }
        }
        return spawn(world, pool.get(random.nextInt(pool.size())).get(), born, pos, yaw);
    }

    /** What crawls out of ground infected by a spore: silverfish and endermites. */
    @Nullable
    public static Mob crawlOut(ServerLevel world, BlockPos pos) {
        return spawn(world, GROUND.get(world.random.nextInt(GROUND.size())).get(), 1, Vec3.atBottomCenterOf(pos), world.random.nextInt(360));
    }

    @Nullable
    private static Mob spawn(ServerLevel world, EntityType<? extends Mob> type, int tier, Vec3 pos, float yaw) {
        Mob mob = create(world, type, tier);
        if (mob == null) return null;
        mob.moveTo(pos.x, pos.y, pos.z, yaw, 0.0f);
        mob.setYHeadRot(yaw);
        mob.finalizeSpawn(world, world.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        // After finalizeSpawn, which sets the health and the equipment.
        // A tainted host has its own strength already.
        if (!(mob instanceof ITaintedMob)) {
            EntityUtils.makeTainted(mob);
        }
        if (mob.isRemoved()) return null;
        mob.getPersistentData().putInt(TIER_TAG, tier);
        return world.addFreshEntity(mob) ? mob : null;
    }

    /** The tainted host of a mob, if it has one at that tier; otherwise the mob itself, which makeTainted marks. */
    @Nullable
    public static Mob create(ServerLevel world, EntityType<? extends Mob> type, int tier) {
        Mob host = TaintedHosts.create(world, type, tier);
        return host != null ? host : type.create(world);
    }
}
