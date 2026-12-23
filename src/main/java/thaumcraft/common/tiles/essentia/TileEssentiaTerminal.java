package thaumcraft.common.tiles.essentia;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraft.common.tiles.TileThaumcraft;

/**
 * The essentia terminal: sees every jar reached through the tubes connected to it, whatever way they point, and
 * fills or empties phials from them. Tubes connect to any side; it never pulls or pushes essentia by itself. A
 * closed valve cuts the network. The three jars on the block show the aspects the network holds most of. Not in Thaumcraft (what Thaumic Energistics gave, without AE2).
 */
public class TileEssentiaTerminal extends TileThaumcraft implements IEssentiaTransport {
    /** How many tubes and jars one search looks at, at most. */
    public static final int MAX_NODES = 1024;
    /** The little jars on the block. */
    public static final int DISPLAY_JARS = 3;
    /** Ticks between looks at the network for the little jars. */
    private static final int DISPLAY_INTERVAL = 40;

    /** What a little jar shows: an aspect, and how full the jars holding it are, from 1 to 16. */
    public record Shown(Aspect aspect, int fill) {
    }

    /** The most plentiful aspects on the network, most first; at most {@link #DISPLAY_JARS}. Synced to clients. */
    public List<Shown> shown = List.of();

    public TileEssentiaTerminal(BlockPos pos, BlockState state) {
        super(TCBlockEntities.ESSENTIA_TERMINAL.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TileEssentiaTerminal te) {
        if ((level.getGameTime() + pos.asLong()) % DISPLAY_INTERVAL != 0) return;
        List<Shown> now = te.lookAtNetwork();
        if (!now.equals(te.shown)) {
            te.shown = now;
            te.setChanged();
            te.syncTile(false);
        }
    }

    private List<Shown> lookAtNetwork() {
        // Per aspect: the essentia held and the room of the jars holding it.
        Map<Aspect, int[]> totals = new LinkedHashMap<>();
        for (TileJarFillable jar : findJars(level, worldPosition)) {
            if (jar.aspect == null || jar.amount <= 0) continue;
            int[] t = totals.computeIfAbsent(jar.aspect, a -> new int[2]);
            t[0] += jar.amount;
            t[1] += TileJarFillable.CAPACITY;
        }
        return totals.entrySet().stream()
                .sorted(Comparator.<Map.Entry<Aspect, int[]>>comparingInt(e -> -e.getValue()[0]).thenComparing(e -> e.getKey().getTag()))
                .limit(DISPLAY_JARS)
                .map(e -> new Shown(e.getKey(), Math.clamp(Math.round(16.0f * e.getValue()[0] / e.getValue()[1]), 1, 16)))
                .toList();
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        List<Shown> read = new ArrayList<>();
        ListTag list = tag.getList("Shown", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), DISPLAY_JARS); i++) {
            Aspect aspect = Aspect.getAspect(list.getCompound(i).getString("Aspect"));
            if (aspect != null) read.add(new Shown(aspect, Math.clamp(list.getCompound(i).getByte("Fill"), 1, 16)));
        }
        shown = List.copyOf(read);
    }

    @Override
    protected void writeSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Shown s : shown) {
            CompoundTag t = new CompoundTag();
            t.putString("Aspect", s.aspect().getTag());
            t.putByte("Fill", (byte) s.fill());
            list.add(t);
        }
        tag.put("Shown", list);
    }

    /** Every jar on the network: a walk through the tubes, stopping at jars and closed valves. */
    public static List<TileJarFillable> findJars(Level level, BlockPos start) {
        List<TileJarFillable> jars = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() < MAX_NODES) {
            BlockPos pos = queue.poll();
            if (!(level.getBlockEntity(pos) instanceof IEssentiaTransport node)) continue;
            if (node instanceof TileTubeValve valve && !valve.allowFlow) continue;
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (!node.isConnectable(d) || seen.contains(next) || !level.isLoaded(next)) continue;
                BlockEntity te = ThaumcraftApiHelper.getConnectableTile(level, pos, d);
                if (te == null) continue;
                seen.add(next);
                if (te instanceof TileJarFillable jar) {
                    jars.add(jar);
                } else if (te instanceof TileTube) {
                    queue.add(next);
                }
            }
        }
        return jars;
    }

    // ---- IEssentiaTransport: connects on every side, moves nothing ----

    @Override
    public boolean isConnectable(Direction face) {
        return true;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return false;
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
    }

    @Nullable
    @Override
    public Aspect getSuctionType(Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(Direction face) {
        return 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Nullable
    @Override
    public Aspect getEssentiaType(Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }
}
