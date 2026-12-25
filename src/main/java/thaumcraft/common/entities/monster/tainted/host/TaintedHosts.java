package thaumcraft.common.entities.monster.tainted.host;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.registry.TCEntities;

/** Which tainted host each mob turns into, and from which infestation tier on. */
public final class TaintedHosts {
    private record Host(Supplier<? extends EntityType<? extends EntityTaintedHost>> type, int tier) {
    }

    private static final Map<EntityType<?>, Host> HOSTS = new LinkedHashMap<>();

    static {
        HOSTS.put(EntityType.ZOMBIE, new Host(TCEntities.TAINTED_ZOMBIE, 1));
        HOSTS.put(EntityType.SILVERFISH, new Host(TCEntities.TAINTED_SILVERFISH, 1));
        HOSTS.put(EntityType.SPIDER, new Host(TCEntities.TAINTED_SPIDER, 1));
        HOSTS.put(EntityType.HUSK, new Host(TCEntities.TAINTED_HUSK, 1));
        HOSTS.put(EntityType.SKELETON, new Host(TCEntities.TAINTED_SKELETON, 1));
        HOSTS.put(EntityType.ENDERMITE, new Host(TCEntities.TAINTED_ENDERMITE, 1));
        HOSTS.put(EntityType.ZOMBIE_VILLAGER, new Host(TCEntities.TAINTED_ZOMBIE_VILLAGER, 2));
        HOSTS.put(EntityType.SLIME, new Host(TCEntities.TAINTED_SLIME, 2));
        HOSTS.put(EntityType.CREEPER, new Host(TCEntities.TAINTED_CREEPER, 2));
        HOSTS.put(EntityType.PHANTOM, new Host(TCEntities.TAINTED_PHANTOM, 2));
        HOSTS.put(EntityType.PILLAGER, new Host(TCEntities.TAINTED_PILLAGER, 2));
        HOSTS.put(TCEntities.BRAINY_ZOMBIE.get(), new Host(TCEntities.TAINTED_BRAINY_ZOMBIE, 2));
        HOSTS.put(TCEntities.INHABITED_ZOMBIE.get(), new Host(TCEntities.TAINTED_INHABITED_ZOMBIE, 2));
        HOSTS.put(EntityType.ENDERMAN, new Host(TCEntities.TAINTED_ENDERMAN, 3));
        HOSTS.put(EntityType.EVOKER, new Host(TCEntities.TAINTED_EVOKER, 3));
        HOSTS.put(EntityType.VEX, new Host(TCEntities.TAINTED_VEX, 3));
        HOSTS.put(EntityType.VINDICATOR, new Host(TCEntities.TAINTED_VINDICATOR, 3));
        HOSTS.put(TCEntities.CULTIST_KNIGHT.get(), new Host(TCEntities.TAINTED_CULTIST, 3));
        HOSTS.put(TCEntities.CULTIST_CLERIC.get(), new Host(TCEntities.TAINTED_CULTIST, 3));
        HOSTS.put(TCEntities.ELDRITCH_CRAB.get(), new Host(TCEntities.TAINTED_ELDRITCH_CRAB, 3));
    }

    /** Vanilla slimes are born with size 1, 2 or 4. */
    private static final int BIG_SLIME = 4;

    private TaintedHosts() {
    }

    /** A new host for a mob of the given type, not in the world yet, or null if there is none at that tier. */
    @Nullable
    public static EntityTaintedHost create(Level world, EntityType<?> original, int tier) {
        Host host = HOSTS.get(original);
        return host == null || tier < host.tier ? null : host.type.get().create(world);
    }

    /** Whether the taint has a form for this mob where it stands. Babies and small slimes are too small for it. */
    public static boolean canConvert(LivingEntity target) {
        Host host = HOSTS.get(target.getType());
        return host != null && !target.isBaby() && !(target instanceof Slime slime && slime.getSize() < BIG_SLIME)
                && tierAt(target.level(), target.blockPosition()) >= host.tier;
    }

    /**
     * Turns a mob into its host, in place and with its name and gear. False, with the mob untouched, if it has no host
     * at the tier of the place.
     */
    public static boolean convert(LivingEntity target) {
        if (!(target instanceof Mob mob) || mob.level().isClientSide || mob.isRemoved() || !canConvert(mob)) {
            return false;
        }
        EntityType<? extends EntityTaintedHost> type = HOSTS.get(mob.getType()).type.get();
        if (!EventHooks.canLivingConvert(mob, type, timer -> { })) {
            return false;
        }
        LivingEntity enemy = mob.getTarget();
        EntityTaintedHost out = mob.convertTo(type, true);
        if (out == null) {
            return false;
        }
        out.setTarget(enemy);
        out.playGore(0.7f);
        EventHooks.onLivingConvert(mob, out);
        return true;
    }

    /** The infestation tier of a place, 0 out of reach of every taint seed. */
    private static int tierAt(Level world, BlockPos pos) {
        return TaintHelper.getTier(world, pos);
    }
}
