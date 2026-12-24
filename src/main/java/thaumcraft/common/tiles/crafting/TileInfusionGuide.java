package thaumcraft.common.tiles.crafting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.crafting.InfusionPlan;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraft.common.tiles.TileThaumcraft;

/**
 * The infusion guide. On confirm it takes the ingredients of a recipe from the player and sends each one flying to a
 * pedestal of the matrix nearby; it owns them until they land. Then it keeps marks on the altar until the infusion
 * starts: the missing ingredients over their pedestals, and what the recipe needs of each aspect over the jars.
 * Not in Thaumcraft.
 */
public class TileInfusionGuide extends TileThaumcraft {
    /** How far a matrix can be: the matrix itself looks for pedestals up to 8 blocks away. */
    private static final int RANGE_XZ = 10;
    private static final int RANGE_Y = 8;
    /** The range the matrix drains essentia from. */
    private static final int ESSENTIA_RANGE = 12;
    private static final int LAUNCH_DELAY = 8;
    private static final int LAUNCH_GAP = 6;
    public static final int FLIGHT = 34;

    /** An item in the air. Start is the game time it leaves "from", a point in the world; it lands on "to" FLIGHT ticks later. */
    public record Flying(ItemStack stack, Vec3 from, BlockPos to, long start) {
        public long end() {
            return start + FLIGHT;
        }
    }

    /** An ingredient the player did not have, shown over the pedestal it goes on. */
    public record Missing(ItemStack stack, BlockPos pos) {
    }

    /** What the recipe needs of an aspect and what there is, shown over the nearest source of it (null: there is none). */
    public record Essentia(Aspect aspect, int need, int have, @Nullable BlockPos source) {
    }

    public final List<Flying> flying = new ArrayList<>();
    public final List<Missing> missing = new ArrayList<>();
    public final List<Essentia> essentia = new ArrayList<>();
    /** The last recipe placed; the screen opens on it. */
    @Nullable
    public ResourceLocation lastRecipe;
    @Nullable
    private BlockPos matrixPos;
    private int ticks;

    public TileInfusionGuide(BlockPos pos, BlockState state) {
        super(TCBlockEntities.INFUSION_GUIDE.get(), pos, state);
    }

    // ---- the altar ----

    /** The nearest matrix to a guide, on either side. */
    @Nullable
    public static TileInfusionMatrix findMatrix(Level level, BlockPos pos) {
        TileInfusionMatrix best = null;
        for (int cx = (pos.getX() - RANGE_XZ) >> 4; cx <= (pos.getX() + RANGE_XZ) >> 4; ++cx) {
            for (int cz = (pos.getZ() - RANGE_XZ) >> 4; cz <= (pos.getZ() + RANGE_XZ) >> 4; ++cz) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity te : chunk.getBlockEntities().values()) {
                    BlockPos p = te.getBlockPos();
                    if (te instanceof TileInfusionMatrix m && Math.abs(p.getX() - pos.getX()) <= RANGE_XZ && Math.abs(p.getZ() - pos.getZ()) <= RANGE_XZ
                            && Math.abs(p.getY() - pos.getY()) <= RANGE_Y && (best == null || p.distSqr(pos) < best.getBlockPos().distSqr(pos))) {
                        best = m;
                    }
                }
            }
        }
        return best;
    }

    public static AspectList essentiaFor(TileInfusionMatrix matrix, @Nullable Map<Aspect, BlockPos> nearest) {
        return EssentiaHandler.countEssentia(matrix, null, ESSENTIA_RANGE, false, nearest);
    }

    /** What a pedestal holds, or an empty stack. */
    public static ItemStack onPedestal(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TilePedestal ped ? ped.getItem(0) : ItemStack.EMPTY;
    }

    /** The outer pedestals of a matrix that can hold an item. */
    public static List<BlockPos> outerPedestals(TileInfusionMatrix matrix) {
        Level level = matrix.getLevel();
        return matrix.findPedestals().stream().filter(p -> level.getBlockEntity(p) instanceof TilePedestal).toList();
    }

    // ---- placing a recipe ----

    /**
     * Puts what the player has of a recipe on the pedestals. Items already in place stay; anything else on the pedestals
     * goes back to the player, because the matrix counts every item around it as an ingredient.
     */
    public boolean place(ServerPlayer player, ResourceLocation id) {
        if (!flying.isEmpty()) return false;
        if (!(level.getRecipeManager().byKey(id).map(h -> h.value()).orElse(null) instanceof InfusionRecipe recipe) || !recipe.isKnownBy(player)) return false;
        TileInfusionMatrix matrix = findMatrix(level, worldPosition);
        if (matrix == null || matrix.crafting) return false;
        BlockPos center = matrix.getBlockPos().below(2);
        if (!(level.getBlockEntity(center) instanceof TilePedestal)) return false;
        List<BlockPos> outer = outerPedestals(matrix);
        List<ItemStack> inventory = player.getInventory().items;
        InfusionPlan plan = InfusionPlan.of(recipe, onPedestal(level, center), outer.stream().map(p -> onPedestal(level, p)).toList(), inventory);
        if (plan.have() == 0) return false;

        // The recipe's cost, before anything moves: it can depend on the central item.
        AspectList cost = recipe.getAspects(player, plan.central(), List.of());

        // Where each need goes. What lies on a pedestal it can be used from stays there.
        BlockPos[] target = new BlockPos[plan.needed()];
        target[0] = center;
        Set<BlockPos> used = new HashSet<>();
        List<Integer> open = new ArrayList<>();
        for (int need = 1; need < target.length; need++) {
            InfusionPlan.Unit unit = plan.found[need];
            if (unit != null && unit.pedestal() > 0) {
                target[need] = outer.get(unit.pedestal() - 1);
                used.add(target[need]);
            } else {
                open.add(need);
            }
        }
        // With too few pedestals, the ingredients the player has go first.
        open.sort(Comparator.comparing(need -> !plan.has(need)));
        List<BlockPos> spots = balanced(matrix.getBlockPos(), outer, used, open.size());
        for (int i = 0; i < spots.size(); i++) {
            target[open.get(i)] = spots.get(i);
        }

        // Take everything first, then clear the pedestals, so that nothing lands on an item about to move.
        flying.clear();
        missing.clear();
        long start = level.getGameTime() + LAUNCH_DELAY;
        Vec3 hand = player.position().add(0, player.getBbHeight() * 0.6, 0);
        Set<Integer> moved = new HashSet<>();
        for (int need = 0; need < target.length; need++) {
            if (target[need] == null) continue;
            InfusionPlan.Unit unit = plan.found[need];
            if (unit == null) {
                ItemStack shown = display(recipe, need);
                if (!shown.isEmpty()) missing.add(new Missing(shown, target[need]));
                continue;
            }
            if (unit.pedestal() >= 0) {
                BlockPos from = unit.pedestal() == 0 ? center : outer.get(unit.pedestal() - 1);
                moved.add(unit.pedestal());
                if (from.equals(target[need])) continue;
                flying.add(new Flying(unit.stack().copy(), Vec3.atLowerCornerWithOffset(from, 0.5, 1.0, 0.5), target[need], start));
                setPedestal(from, ItemStack.EMPTY);
            } else {
                flying.add(new Flying(inventory.get(unit.slot()).split(1), hand, target[need], start));
            }
            start += LAUNCH_GAP;
        }
        for (int i = 0; i <= outer.size(); i++) {
            BlockPos p = i == 0 ? center : outer.get(i - 1);
            ItemStack rest = onPedestal(level, p);
            if (rest.isEmpty() || moved.contains(i)) continue;
            setPedestal(p, ItemStack.EMPTY);
            if (!player.getInventory().add(rest)) player.drop(rest, false);
        }
        player.getInventory().setChanged();

        lastRecipe = id;
        matrixPos = matrix.getBlockPos();
        essentia.clear();
        for (Aspect a : cost.getAspects()) {
            int need = (int) (cost.getAmount(a) * Math.max(0.5f, matrix.costMult));
            if (need > 0) essentia.add(new Essentia(a, need, 0, null));
        }
        refreshEssentia(matrix);
        level.playSound(null, worldPosition, SoundsTC.PAGE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        changed();
        return true;
    }

    /** The first item that fits a need, to show the player. */
    public static ItemStack display(InfusionRecipe recipe, int need) {
        ItemStack[] options = (need == 0 ? recipe.getRecipeInput() : recipe.getComponents().get(need - 1)).getItems();
        return options.length == 0 ? ItemStack.EMPTY : options[0].copyWithCount(1);
    }

    /**
     * Free pedestals for the next items, nearest first and in opposite pairs: the altar loses stability when only one
     * of two opposite pedestals holds an item. An odd one goes on a pedestal with none opposite, if there is one.
     */
    private static List<BlockPos> balanced(BlockPos matrix, List<BlockPos> outer, Set<BlockPos> used, int count) {
        List<BlockPos> free = new ArrayList<>(outer);
        free.removeAll(used);
        free.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(matrix)).thenComparingDouble(p -> Math.atan2(p.getZ() - matrix.getZ(), p.getX() - matrix.getX())));
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : used) {
            BlockPos opposite = opposite(matrix, p);
            if (out.size() < count && free.remove(opposite)) out.add(opposite);
        }
        while (out.size() + 1 < count) {
            BlockPos first = free.stream().filter(p -> free.contains(opposite(matrix, p))).findFirst().orElse(null);
            if (first == null) break;
            BlockPos second = opposite(matrix, first);
            free.remove(first);
            free.remove(second);
            out.add(first);
            out.add(second);
        }
        free.sort(Comparator.comparing(p -> outer.contains(opposite(matrix, p))));
        while (out.size() < count && !free.isEmpty()) {
            out.add(free.removeFirst());
        }
        return out;
    }

    private static BlockPos opposite(BlockPos matrix, BlockPos p) {
        return new BlockPos(2 * matrix.getX() - p.getX(), p.getY(), 2 * matrix.getZ() - p.getZ());
    }

    private void setPedestal(BlockPos pos, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof TilePedestal ped) ped.setItem(0, stack);
    }

    // ---- ticking ----

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileInfusionGuide tile) {
        tile.ticks++;
        tile.land();
        if (tile.flying.isEmpty() && tile.ticks % 10 == 0 && (!tile.missing.isEmpty() || !tile.essentia.isEmpty())) {
            if (tile.matrixPos == null || !level.isLoaded(tile.matrixPos)) return;
            if (!(level.getBlockEntity(tile.matrixPos) instanceof TileInfusionMatrix matrix) || matrix.crafting) {
                tile.clearMarks();
            } else if (tile.ticks % 20 == 0 && tile.refreshEssentia(matrix)) {
                tile.changed();
            }
        }
    }

    private void land() {
        boolean landed = false;
        for (Flying f : List.copyOf(flying)) {
            if (level.getGameTime() < f.end() || !level.isLoaded(f.to)) continue;
            flying.remove(f);
            landed = true;
            if (level.getBlockEntity(f.to) instanceof TilePedestal ped && ped.getItem(0).isEmpty()) {
                ped.setItem(0, f.stack);
            } else {
                Containers.dropItemStack(level, f.to.getX() + 0.5, f.to.getY() + 1.0, f.to.getZ() + 0.5, f.stack);
            }
            level.playSound(null, f.to, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2f, 1.6f + level.random.nextFloat() * 0.4f);
        }
        // The client stops drawing an item when it lands, so it only has to hear about the last one.
        if (landed) {
            if (flying.isEmpty()) changed();
            else setChanged();
        }
    }

    /** Counts the essentia again. Returns whether something changed. */
    private boolean refreshEssentia(TileInfusionMatrix matrix) {
        Map<Aspect, BlockPos> nearest = new HashMap<>();
        AspectList found = essentiaFor(matrix, nearest);
        List<Essentia> now = essentia.stream().map(e -> new Essentia(e.aspect, e.need, found.getAmount(e.aspect), nearest.get(e.aspect))).toList();
        if (now.equals(essentia)) return false;
        essentia.clear();
        essentia.addAll(now);
        return true;
    }

    public void clearMarks() {
        if (missing.isEmpty() && essentia.isEmpty()) return;
        missing.clear();
        essentia.clear();
        changed();
    }

    public void dropFlying() {
        for (Flying f : flying) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, f.stack);
        }
        flying.clear();
    }

    private void changed() {
        setChanged();
        syncTile(false);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileInfusionGuide tile) {
        // The nitor between the two halves of the matrix.
        FXDispatcher.drawNitorFlames(pos.getX() + 0.5 + level.random.nextGaussian() * 0.02, pos.getY() + 0.8, pos.getZ() + 0.5 + level.random.nextGaussian() * 0.02,
                0.0, 0.003, 0.0, 0xFFB83A, 0);
        for (Flying f : tile.flying) {
            float k = (level.getGameTime() - f.start) / (float) FLIGHT;
            if (k >= 0.0f && k < 1.0f) {
                Vec3 p = tile.flightPoint(f, k);
                boolean gold = level.random.nextInt(3) == 0;
                FXDispatcher.sparkle((float) p.x, (float) p.y + 0.2f, (float) p.z, gold ? 1.0f : 0.7f, gold ? 0.85f : 0.4f, gold ? 0.5f : 1.0f);
            } else if (level.getGameTime() == f.end()) {
                FXDispatcher.blockSparkle(f.to.getX(), f.to.getY() + 1, f.to.getZ(), 0xC07BFF, 4);
            }
        }
    }

    /** Where a flying item is: from the player around the book once and a bit, then in an arc to its pedestal. */
    public Vec3 flightPoint(Flying f, float k) {
        final float orbit = 0.6f;
        Vec3 book = Vec3.atLowerCornerWithOffset(worldPosition, 0.5, 0.9, 0.5);
        double offset = f.to.getX() * 0.7 + f.to.getZ() * 1.3;
        if (k < orbit) {
            float q = k / orbit;
            double angle = offset + q * Math.PI * 2.6;
            Vec3 ring = book.add(0.9 * Math.cos(angle), 0.75 * q, 0.9 * Math.sin(angle));
            return f.from.lerp(ring, smooth(q / 0.3f));
        }
        float q = smooth((k - orbit) / (1.0f - orbit));
        double angle = offset + Math.PI * 2.6;
        Vec3 leave = book.add(0.9 * Math.cos(angle), 0.75, 0.9 * Math.sin(angle));
        return leave.lerp(Vec3.atLowerCornerWithOffset(f.to, 0.5, 0.75, 0.5), q).add(0, 1.1 * Math.sin(Math.PI * q), 0);
    }

    private static float smooth(float x) {
        x = Math.max(0.0f, Math.min(1.0f, x));
        return x * x * (3.0f - 2.0f * x);
    }

    // ---- saving and syncing ----

    @Override
    protected void writeSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Flying f : flying) {
            CompoundTag t = new CompoundTag();
            t.put("item", f.stack.save(registries));
            t.putDouble("x", f.from.x);
            t.putDouble("y", f.from.y);
            t.putDouble("z", f.from.z);
            t.putLong("to", f.to.asLong());
            t.putLong("start", f.start);
            list.add(t);
        }
        tag.put("flying", list);
        list = new ListTag();
        for (Missing m : missing) {
            CompoundTag t = new CompoundTag();
            t.put("item", m.stack.save(registries));
            t.putLong("pos", m.pos.asLong());
            list.add(t);
        }
        tag.put("missing", list);
        list = new ListTag();
        for (Essentia e : essentia) {
            CompoundTag t = new CompoundTag();
            t.putString("aspect", e.aspect.getTag());
            t.putInt("need", e.need);
            t.putInt("have", e.have);
            if (e.source != null) t.putLong("source", e.source.asLong());
            list.add(t);
        }
        tag.put("essentia", list);
        if (lastRecipe != null) tag.putString("recipe", lastRecipe.toString());
        if (matrixPos != null) tag.putLong("matrix", matrixPos.asLong());
    }

    @Override
    protected void readSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
        flying.clear();
        for (Tag e : tag.getList("flying", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            ItemStack stack = ItemStack.parseOptional(registries, t.getCompound("item"));
            if (!stack.isEmpty()) {
                flying.add(new Flying(stack, new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), BlockPos.of(t.getLong("to")), t.getLong("start")));
            }
        }
        missing.clear();
        for (Tag e : tag.getList("missing", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            ItemStack stack = ItemStack.parseOptional(registries, t.getCompound("item"));
            if (!stack.isEmpty()) missing.add(new Missing(stack, BlockPos.of(t.getLong("pos"))));
        }
        essentia.clear();
        for (Tag e : tag.getList("essentia", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            Aspect aspect = Aspect.getAspect(t.getString("aspect"));
            if (aspect != null) {
                essentia.add(new Essentia(aspect, t.getInt("need"), t.getInt("have"), t.contains("source") ? BlockPos.of(t.getLong("source")) : null));
            }
        }
        lastRecipe = tag.contains("recipe") ? ResourceLocation.tryParse(tag.getString("recipe")) : null;
        matrixPos = tag.contains("matrix") ? BlockPos.of(tag.getLong("matrix")) : null;
    }
}
