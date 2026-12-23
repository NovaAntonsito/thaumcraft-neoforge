package thaumcraft.common.entities;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.network.fx.PacketFXRiftDevour;
import thaumcraft.common.network.TCNetwork;

/**
 * The shape of the rifts that are tears: a slit standing on the ground, wide in the middle and leaning to one side.
 * Two rifts use it: the giant one of the anomaly, which devours the land around its foot, and the void rifts of the
 * encounters, the size of a door. The entity hangs above the ground (as it always did), so the foot is below it.
 */
public final class RiftTear {
    /** Points up the middle of the tear, for what it touches. */
    private static final int POINTS = 13;
    /** How thick a tear is, next to its width. */
    public static final double DEPTH = 0.35;
    /** Height of the giant rift's entity over the ground, see AnomalyGiantRift. */
    private static final double GIANT_FOOT = 4.5;
    /** Height of a void rift's entity over the ground, see VoidEncounters.openRift. */
    private static final double DOOR_FOOT = 2.5;
    /** Size of a fully open void rift. */
    private static final float DOOR_SIZE = 30.0f;
    /** How far over the ground the giant rift reaches for blocks, so that it takes trees too. */
    private static final int REACH_UP = 9;

    /** Columns it looks at for each block it eats. */
    private static final int TRIES = 10;

    private RiftTear() {
    }

    /** Blocks from the foot to the tip of a tear of that size. */
    public static double height(boolean giant, float size) {
        return giant ? (2.0 + size * 0.06) * Math.min(1.0, size / 15.0) : 3.4 * Math.min(1.0, size / DOOR_SIZE);
    }

    /** Blocks from the middle to the edge at the widest place. A giant tear gets wider for its height as it grows. */
    public static double halfWidth(boolean giant, float size) {
        double h = height(giant, size);
        if (giant) return h * 0.2 * Math.pow(Math.min(1.0, size / 100.0), 0.6) * (0.75 + 0.25 * Math.min(1.0, size / 300.0));
        return h * 0.22 * Math.min(1.0, size / DOOR_SIZE);
    }

    static double halfWidth(EntityFluxRift rift) {
        return halfWidth(rift.isGiant(), rift.getRiftSize());
    }

    /** How far the tip leans to a side, next to the height. */
    public static double lean(boolean giant) {
        return giant ? 0.28 : 0.10;
    }

    /** The foot of the tear, next to the entity: a bit into the ground. */
    public static double foot(boolean giant) {
        return giant ? -GIANT_FOOT - 0.3 : -DOOR_FOOT - 0.05;
    }

    static void fillPoints(EntityFluxRift rift, List<Vec3> points, List<Float> widths) {
        points.clear();
        widths.clear();
        boolean giant = rift.isGiant();
        double h = height(giant, rift.getRiftSize()), w = halfWidth(rift), foot = foot(giant), yaw = Math.toRadians(rift.getYRot());
        for (int i = 0; i < POINTS; ++i) {
            double s = i / (POINTS - 1.0) * 2.0 - 1.0;
            double side = s * h * 0.5 * lean(giant);
            points.add(new Vec3(side * Math.cos(yaw), foot + h * (s + 1.0) * 0.5, side * Math.sin(yaw)));
            widths.add((float) (w * Math.pow(Math.max(0.0, 1.0 - s * s), 0.85)));
        }
    }

    /**
     * The giant rift eats one block near its foot: the highest one of a column, trees included. Out of a few random
     * columns it takes the closest that still has something, so the hole is a bowl up to three blocks deep that opens
     * from the middle and widens with the rift. Blocks with an inventory, liquids and blocks that cannot be broken
     * stay, and the mobGriefing rule turns it off.
     */
    static void devour(EntityFluxRift rift) {
        Level level = rift.level();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        RandomSource random = level.random;
        double radius = 2.5 + rift.getRiftSize() * 0.02, closest = 2.0;
        BlockPos food = null;
        for (int i = 0; i < TRIES; ++i) {
            double r = Math.sqrt(random.nextDouble()), angle = random.nextDouble() * Math.PI * 2.0;
            // A bit of noise, so that the edge of the bowl is ragged.
            double order = r + random.nextDouble() * 0.25;
            if (order >= closest) continue;
            BlockPos pos = highest(level, Mth.floor(rift.getX() + Math.cos(angle) * r * radius), Mth.floor(rift.getY() - GIANT_FOOT) - 1,
                    Mth.floor(rift.getZ() + Math.sin(angle) * r * radius), (int) ((1.0 - r) * 3.0));
            if (pos != null) {
                food = pos;
                closest = order;
            }
        }
        if (food == null) return;
        BlockState state = level.getBlockState(food);
        level.removeBlock(food, false);
        TCNetwork.sendToAllAround(level, rift.getX(), rift.getY(), rift.getZ(), 96.0, new PacketFXRiftDevour(rift.getId(), food, state));
    }

    /** The highest block the rift can eat in that column, down to {@code depth} under the ground; null if there is none. */
    @Nullable
    private static BlockPos highest(Level level, int x, int ground, int z, int depth) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, ground + REACH_UP, z);
        if (!level.isLoaded(pos)) return null;
        while (pos.getY() >= ground - depth && level.isEmptyBlock(pos)) pos.move(0, -1, 0);
        if (pos.getY() < ground - depth) return null;
        BlockState state = level.getBlockState(pos);
        if (state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0f) return null;
        return pos.immutable();
    }
}
