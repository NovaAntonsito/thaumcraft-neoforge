package voidexpeditions.maze;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.registry.TCEntities;
import thaumcraft.common.world.dim.Cell;
import thaumcraft.common.world.dim.GenCommon;
import thaumcraft.common.world.dim.GenKeyRoom;
import thaumcraft.common.world.dim.GenWorld;
import thaumcraft.common.world.dim.OldBlocks;
import voidexpeditions.registry.VEBlocks;

/**
 * Builds the labyrinths of the expeditions, a chunk at a time: vaulted passages nine blocks wide, eight-sided rooms and
 * a domed arena, all torn open by breaches where the void shows. The more ruined the labyrinth, the more breaches and
 * the larger. In the {@link VoidStyle#LIVING living} ones the walls swell, most of the stone is flesh held up by ribs,
 * and an eye watches the arena. The {@link VoidStyle#DRIFTING drifting} ones have lost their walls: the same way through,
 * on islands and bridges in the open void, with a black hole over the arena.
 * <p>
 * Every block is worked out from its position alone: {@link #inside} says how far it is from the space inside the
 * labyrinth and {@link #breach} from the nearest breach, so chunks fit together whatever order they are made in.
 */
final class VoidMazeBuilder {
    /** The top layer of the floor, as in Thaumcraft's boss rooms, whose bosses are placed by it. */
    static final int FLOOR = 51;
    private static final int MAX_Y = 88;
    /** How thick the walls are. */
    private static final float WALL = 1.9f;
    private static final float PASSAGE = 4.6f;
    private static final float ROOM = 11.0f;
    private static final float ARENA = 22.0f;
    /** The arena's door, across the passage of its cell at this distance from the cell's middle. */
    private static final int DOOR = 8;
    /** The middle of the black hole over a drifting arena. */
    private static final double HOLE_Y = FLOOR + 27.0;
    private static final int SIDE = 20;
    private static final int HALF = VoidMazes.CELL / 2;

    private static final byte AIR = 0;
    private static final byte STONE = 1;
    private static final byte CRACKED = 2;
    private static final byte ROCK = 3;
    private static final byte CRUST = 4;
    private static final byte NO_SPAWN = 5;
    private static final byte NOTHING = 6;
    private static final byte DOORWAY = 7;
    private static final byte VEIL = 8;
    private static final byte LOCK = 9;
    private static final byte RUBBLE = 10;
    /** Empty space beyond the labyrinth, which is not to be decorated. */
    private static final byte OUTSIDE = 11;
    private static final byte FLESH = 12;
    private static final byte BONE = 13;
    private static final byte NODULE = 14;
    private static final byte HOLE = 15;

    /** The eye in the arena's vault: how high its middle is over the floor, and its size. */
    private static final double EYE_HEIGHT = 17.0;
    private static final double EYE = 4.7;

    /** A hole torn by the void: a rough ball that eats walls, vault and the edges of the floor. */
    private record Breach(double x, double y, double z, float radius, long seed) {
    }

    private final WorldGenLevel level;
    private final RandomSource random;
    private final int cx;
    private final int cz;
    private final float ruin;
    private final boolean living;
    private final boolean drifting;
    /** The lowest layer built and how many there are: the islands hang well below the floor. */
    private final int minY;
    private final int height;
    private final long seed;
    private final BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

    VoidMazeBuilder(WorldGenLevel level, RandomSource random, int cx, int cz, float ruin, VoidStyle style) {
        this.level = level;
        this.random = random;
        this.cx = cx;
        this.cz = cz;
        this.ruin = ruin;
        this.living = style == VoidStyle.LIVING;
        this.drifting = style == VoidStyle.DRIFTING;
        this.minY = drifting ? 32 : 46;
        this.height = MAX_Y - minY + 1;
        this.seed = level.getSeed() ^ (cx * 341873128712L + cz * 132897987541L);
    }

    /** A cell, and where its middle block is. */
    private record Place(int cellX, int cellZ, Cell cell, int midX, int midZ) {
        boolean open(Direction d) {
            return switch (d) {
                case NORTH -> cell.north;
                case SOUTH -> cell.south;
                case EAST -> cell.east;
                case WEST -> cell.west;
                default -> false;
            };
        }

        boolean boss() {
            return VoidMazes.isBoss(cell);
        }

        boolean room() {
            return cell.feature == VoidMazes.PORTAL || cell.feature >= VoidMazes.KEY && cell.feature <= VoidMazes.LIBRARY;
        }

        /** The middle of the arena this boss cell is a quarter of. */
        double arenaX() {
            return midX + 0.5 + ((cell.feature - VoidMazes.BOSS & 1) == 0 ? HALF : -HALF);
        }

        double arenaZ() {
            return midZ + 0.5 + (cell.feature - VoidMazes.BOSS >> 1 == 0 ? HALF : -HALF);
        }
    }

    private Place place(int cellX, int cellZ) {
        Cell c = VoidMazes.cell(cellX, cellZ);
        return c == null ? null : new Place(cellX, cellZ, c, cx * 16 + (cellX - cx) * VoidMazes.CELL + HALF,
                cz * 16 + (cellZ - cz) * VoidMazes.CELL + HALF);
    }

    void build(int chunkX, int chunkZ) {
        int cellX = cx + Math.floorDiv(chunkX - cx, 2);
        int cellZ = cz + Math.floorDiv(chunkZ - cz, 2);
        int x0 = chunkX * 16;
        int z0 = chunkZ * 16;
        List<Breach> breaches = new ArrayList<>();
        Place[][] near = new Place[3][3];
        for (int a = 0; a < 3; a++) {
            for (int b = 0; b < 3; b++) {
                near[a][b] = place(cellX + a - 1, cellZ + b - 1);
                if (drifting) addIslets(cellX + a - 1, cellZ + b - 1, near[a][b], breaches);
                else if (near[a][b] != null) addBreaches(near[a][b], breaches);
            }
        }
        // Flesh closes over half of them.
        if (living) breaches.removeIf(b -> (b.seed & 1) == 0);
        breaches.removeIf(b -> b.x < x0 - 14 || b.x > x0 + 30 || b.z < z0 - 14 || b.z > z0 + 30);

        // The chunk and two blocks around it: one for the void behind the walls, and one for that void's neighbours.
        byte[] blocks = new byte[SIDE * SIDE * height];
        for (int x = -2; x < 18; x++) {
            for (int z = -2; z < 18; z++) {
                int wx = x0 + x;
                int wz = z0 + z;
                Place p = near[1 + Math.floorDiv(wx - cx * 16, VoidMazes.CELL) - (cellX - cx)]
                        [1 + Math.floorDiv(wz - cz * 16, VoidMazes.CELL) - (cellZ - cz)];
                for (int y = 0; y < height; y++) {
                    blocks[index(x, y, z)] = drifting ? adrift(p, breaches, wx, y + minY, wz)
                            : blockAt(p, breaches, wx, y + minY, wz);
                }
            }
        }
        for (int y = 1; y < height - 1 && !drifting; y++) {
            for (int x = -1; x < 17; x++) {
                for (int z = -1; z < 17; z++) {
                    if (blocks[index(x, y, z)] == OUTSIDE && besideLabyrinth(blocks, x, y, z)) blocks[index(x, y, z)] = NOTHING;
                }
            }
        }

        Place here = near[1][1];
        for (int y = 1; y < height - 1; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    byte b = blocks[index(x, y, z)];
                    if (b != AIR && b != OUTSIDE) place(here, blocks, b, x, y, z, x0, z0);
                }
            }
        }
        if (here != null) furnish(here, blocks, chunkX, chunkZ);
        for (Breach b : breaches) {
            if (Mth.floor(b.x) >> 4 == chunkX && Mth.floor(b.z) >> 4 == chunkZ && (!drifting || b.seed % 3 == 0)) scatter(b);
        }
    }

    private static int index(int x, int y, int z) {
        return (y * SIDE + z + 2) * SIDE + x + 2;
    }

    /**
     * Whether a block outside touches the labyrinth, corners included. All of those are void, so whatever the shape of
     * the walls and breaches there is never a way out.
     */
    private static boolean besideLabyrinth(byte[] blocks, int x, int y, int z) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                for (int c = -1; c <= 1; c++) {
                    byte n = blocks[index(x + a, y + b, z + c)];
                    if (n != OUTSIDE && n != NOTHING) return true;
                }
            }
        }
        return false;
    }

    // ---- The shape

    /**
     * How far a point is from the space inside the labyrinth: below 0 inside, above 0 in the walls and beyond.
     * The floor counts as wall.
     */
    private float inside(Place p, double x, double y, double z) {
        return Math.max(walls(p, x, y, z), (float) (FLOOR + 1 - y));
    }

    /** The same without the floor: how far a point is from the walls and vault alone. */
    private float walls(Place p, double x, double y, double z) {
        if (p == null) return 99.0f;
        double u = x - p.midX - 0.5;
        double w = z - p.midZ - 0.5;
        double h = y - FLOOR - 1;
        double best;
        if (p.boss()) {
            double au = Math.abs(x - p.arenaX());
            double aw = Math.abs(z - p.arenaZ());
            double q = Math.sqrt(Math.sqrt(au * au * au * au + aw * aw * aw * aw));
            best = Math.hypot(q, Math.max(0.0, h - 5.0) * 1.5) - ARENA;
        } else if (p.room()) {
            double au = Math.abs(u);
            double aw = Math.abs(w);
            double q = Math.max(Math.max(au, aw), (au + aw) * 0.74);
            best = Math.hypot(q, Math.max(0.0, h - 4.0) * 1.2) - ROOM;
        } else {
            // Where passages meet or end, a round chamber of its own size.
            float r = 5.0f + 2.5f * VoidNoise.hash(p.cellX, 1, p.cellZ, seed);
            best = Math.hypot(Math.hypot(u, w), Math.max(0.0, h - 3.5)) - r;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!p.open(d)) continue;
            double along = u * d.getStepX() + w * d.getStepZ();
            if (along < 0.0) continue;
            double side = across(p, d, u, w, along);
            best = Math.min(best, Math.hypot(side, Math.max(0.0, h - 3.5)) - PASSAGE);
        }
        if (living) best += swell(p, x, y, z);
        return (float) best;
    }

    /** How much the walls of a living labyrinth bulge in or out. They are still around the arena's door. */
    private double swell(Place p, double x, double y, double z) {
        double still = 1.0;
        if (p.boss()) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!p.open(d)) continue;
                double away = Math.hypot(x - p.midX - 0.5 - d.getStepX() * DOOR, z - p.midZ - 0.5 - d.getStepZ() * DOOR);
                still = Mth.clamp((away - 6.0) / 6.0, 0.0, 1.0);
            }
        }
        return still * (1.15 * VoidNoise.smooth(x * 0.17, y * 0.17, z * 0.17, seed + 20)
                + 0.5 * VoidNoise.smooth(x * 0.5, y * 0.5, z * 0.5, seed + 21));
    }

    /** How far to the side of a passage's middle line a point is. Passages sway, but meet straight at each end. */
    private double across(Place p, Direction d, double u, double w, double along) {
        double side = u * d.getClockWise().getStepX() + w * d.getClockWise().getStepZ();
        if (p.boss()) return side;
        float sway = (VoidNoise.hash(p.cellX, 2 + d.ordinal(), p.cellZ, seed) - 0.5f) * 5.0f;
        double t = Mth.clamp(along / HALF, 0.0, 1.0);
        double s = Math.sin(t * Math.PI);
        return side - sway * s * s;
    }

    /** The breaches of a cell, along its passages and in its rooms. */
    private void addBreaches(Place p, List<Breach> out) {
        RandomSource r = RandomSource.create(seed ^ (p.cellX * 0x9E3779B97F4A7C15L + p.cellZ * 0xC2B2AE3D27D4EB4FL));
        float size = 0.8f + 0.45f * ruin;
        double x = p.midX + 0.5;
        double z = p.midZ + 0.5;
        if (p.boss()) {
            // Its four cells see the same arena, but each tears its own side of it.
            double ax = p.arenaX();
            double az = p.arenaZ();
            int n = 2 + Math.round(2 * ruin);
            for (int i = 0; i < n; i++) {
                double a = (i + r.nextDouble()) / n * Math.PI / 2.0;
                double dx = Math.cos(a) * Math.signum(x - ax);
                double dz = Math.sin(a) * Math.signum(z - az);
                double reach = ARENA / Math.sqrt(Math.sqrt(dx * dx * dx * dx + dz * dz * dz * dz));
                out.add(new Breach(ax + dx * reach, FLOOR + 1 + r.nextInt(9), az + dz * reach,
                        (3.4f + 1.8f * r.nextFloat()) * size, r.nextLong()));
            }
            double a = r.nextDouble() * Math.PI / 2.0;
            double reach = 5.0 + 9.0 * r.nextDouble();
            out.add(new Breach(ax + Math.cos(a) * reach * Math.signum(x - ax), FLOOR + 19 - reach * 0.25,
                    az + Math.sin(a) * reach * Math.signum(z - az), (4.0f + 2.0f * r.nextFloat()) * size, r.nextLong()));
            // Nothing opens a way around the door.
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!p.open(d)) continue;
                double doorX = x + d.getStepX() * DOOR;
                double doorZ = z + d.getStepZ() * DOOR;
                out.removeIf(b -> Math.hypot(b.x - doorX, b.z - doorZ) < 16.0);
            }
            return;
        }
        if (p.room()) {
            int n = 2 + Math.round(3 * ruin);
            double turn = r.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < n; i++) {
                double a = turn + (i + 0.6 * r.nextDouble()) / n * Math.PI * 2.0;
                out.add(new Breach(x + Math.cos(a) * (ROOM - 0.5), FLOOR + 1 + r.nextInt(8), z + Math.sin(a) * (ROOM - 0.5),
                        (2.4f + 1.3f * r.nextFloat()) * size, r.nextLong()));
            }
            out.add(new Breach(x + r.nextInt(9) - 4, FLOOR + 13.5, z + r.nextInt(9) - 4, (2.6f + 1.4f * r.nextFloat()) * size,
                    r.nextLong()));
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!p.open(d) || r.nextFloat() > 0.45f + 0.75f * ruin) continue;
            Cell next = VoidMazes.cell(p.cellX + d.getStepX(), p.cellZ + d.getStepZ());
            if (next != null && VoidMazes.isBoss(next)) continue;
            double along = (p.room() ? 13.0 : 5.0) + r.nextDouble() * (p.room() ? 1.0 : 8.0);
            // From one side of the floor over the vault to the other.
            double a = Mth.lerp(r.nextDouble(), -0.15, Math.PI + 0.15);
            double side = Math.cos(a) * (PASSAGE + 0.4);
            Direction right = d.getClockWise();
            out.add(new Breach(x + d.getStepX() * along + right.getStepX() * side,
                    FLOOR + 1 + Math.max(0.5, Math.sin(a) * 8.0),
                    z + d.getStepZ() * along + right.getStepZ() * side,
                    (2.2f + 1.5f * r.nextFloat()) * size, r.nextLong()));
        }
    }

    /** How far a point is from the nearest breach: below 0 in one. */
    private static float breach(List<Breach> breaches, double x, double y, double z) {
        float best = 99.0f;
        for (Breach b : breaches) {
            double dx = x - b.x;
            double dy = y - b.y;
            double dz = z - b.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > 200.0) continue;
            float rough = 1.0f + 0.36f * VoidNoise.smooth(x * 0.45, y * 0.45, z * 0.45, b.seed)
                    + 0.14f * VoidNoise.smooth(x * 1.1, y * 1.1, z * 1.1, b.seed + 1);
            best = Math.min(best, (float) Math.sqrt(d2) / rough - b.radius);
        }
        return best;
    }

    /** The floor people need: down the middle of passages, around the middle of rooms and where bosses appear. */
    private boolean walked(Place p, double x, double z) {
        double u = x - p.midX - 0.5;
        double w = z - p.midZ - 0.5;
        if (p.boss()) {
            if (Math.max(Math.abs(x - p.arenaX()), Math.abs(z - p.arenaZ())) < 14.0) return true;
        } else if (Math.hypot(u, w) < (p.room() ? 7.0 : 3.0)) {
            return true;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!p.open(d)) continue;
            double along = u * d.getStepX() + w * d.getStepZ();
            if (along >= 0.0 && Math.abs(across(p, d, u, w, along)) < 2.6) return true;
        }
        return false;
    }

    private byte blockAt(Place p, List<Breach> breaches, int bx, int by, int bz) {
        double x = bx + 0.5;
        double y = by + 0.5;
        double z = bz + 0.5;
        float in = inside(p, x, y, z);
        float torn = breach(breaches, x, y, z);
        if (in < 0.0f) {
            byte door = doorAt(p, bx, by, bz);
            if (door != AIR) return door;
            if (living) return growth(p, x, y, z, walls(p, x, y, z));
            // Pieces of the ribs that hold up the vault, where the void has not reached them.
            if (in > -1.0f && by > FLOOR + 1 && torn > 0.7f && rib(p, x, z)) return ROCK;
            return AIR;
        }
        if (torn < 0.0f && in < WALL + 6.0f) {
            if (by > FLOOR) return torn < -0.8f && VoidNoise.hash(bx, by, bz, seed + 5) < 0.045f ? RUBBLE : AIR;
            // Only the floor's top layer falls in, over the void: a fall hurts, but can be climbed out of.
            if (by == FLOOR && p != null && !walked(p, x, z)) return AIR;
            if (by < FLOOR && in >= WALL) return OUTSIDE;
            if (by == FLOOR - 1 && p != null && !walked(p, x, z)) return NOTHING;
            return CRACKED;
        }
        if (in >= WALL) return OUTSIDE;
        if (living) {
            byte grown = digested(p, x, y, z, in, torn);
            if (grown != AIR) return grown;
        }
        // Cracks spread around the breaches, and further the more ruined the labyrinth.
        float veins = Math.abs(VoidNoise.smooth(x * 0.13, y * 0.13, z * 0.13, seed + 7));
        if (torn < 0.9f + 0.8f * ruin && VoidNoise.hash(bx, by, bz, seed + 6) < 0.75f || veins < 0.035f * ruin) return CRACKED;
        if (p == null) return STONE;
        if (p.cell.feature == VoidMazes.NEST || p.cell.feature == VoidMazes.CRUST
                && VoidNoise.smooth(x * 0.3, y * 0.3, z * 0.3, seed + 8) > -0.2f) {
            return CRUST;
        }
        if (p.boss()) return by > FLOOR && by < FLOOR + 9 ? ROCK : NO_SPAWN;
        if (p.cell.feature == VoidMazes.PORTAL) return NO_SPAWN;
        return p.cell.feature == VoidMazes.KEY && by > FLOOR && by < FLOOR + 9 ? ROCK : STONE;
    }

    /** What a living labyrinth grows in its open space: ribs along the walls, mounds, tendrils and the arena's eye. */
    private byte growth(Place p, double x, double y, double z, float wall) {
        double h = y - FLOOR - 1;
        if (p.boss()) {
            double dx = x - p.arenaX();
            double dy = h - EYE_HEIGHT;
            double dz = z - p.arenaZ();
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < EYE) {
                // It looks down: the pupil, the iris and its rim.
                double down = -dy / d;
                return down > 0.95 ? NOTHING : down > 0.76 ? NODULE : down > 0.6 ? BONE : FLESH;
            }
            if (tendril(dx, dz, h, 17.0, 0.0, 2.3)) return FLESH;
        } else if (p.room() && p.cell.feature != VoidMazes.LIBRARY && tendril(x - p.midX - 0.5, z - p.midZ - 0.5, h, 9.0, Math.PI / 4.0, 1.5)) {
            return FLESH;
        }
        if (wall > -1.1f && bone(p, x, z)) return BONE;
        if (h < 1.0 && wall > -1.8f && !walked(p, x, z) && VoidNoise.smooth(x * 0.3, 0.0, z * 0.3, seed + 22) > 0.0f) return FLESH;
        return AIR;
    }

    /** Whether a point is in one of the four tendrils that rise around the middle of a room and lean over it. */
    private static boolean tendril(double dx, double dz, double h, double reach, double turn, double width) {
        double thick = width - 0.09 * h;
        if (thick < 0.5) return false;
        double r = reach - 0.025 * h * h;
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2.0 + 0.25 * Math.sin(h * 0.35 + i * 2.0);
            if (Math.hypot(dx - Math.cos(a) * r, dz - Math.sin(a) * r) < thick) return true;
        }
        return false;
    }

    /** Where the ribs of a living labyrinth are: every five blocks along its passages, and out from the middle of its rooms. */
    private boolean bone(Place p, double x, double z) {
        double u = x - p.midX - 0.5;
        double w = z - p.midZ - 0.5;
        if (p.boss()) return ray(x - p.arenaX(), z - p.arenaZ(), 12);
        if (p.room() && Math.hypot(u, w) < 13.0) return ray(u, w, 8);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!p.open(d)) continue;
            double along = u * d.getStepX() + w * d.getStepZ();
            if (along > 5.0 && Math.floorMod(Mth.floor(along), 5) == 3 && Math.abs(across(p, d, u, w, along)) < 7.0) return true;
        }
        return false;
    }

    /** Whether a point is on one of n lines out from the origin, with none along the axes. */
    private static boolean ray(double dx, double dz, int n) {
        double step = Math.PI * 2.0 / n;
        double off = Math.atan2(dz, dx) / step;
        off = (off - Math.floor(off) - 0.5) * step;
        return Math.abs(Math.sin(off)) * Math.hypot(dx, dz) < 0.7;
    }

    /** What the walls of a living labyrinth have turned into, or AIR where the stone is still itself. */
    private byte digested(Place p, double x, double y, double z, float in, float torn) {
        if (p == null || p.cell.feature == VoidMazes.NEST || torn < 0.6f) return AIR;
        boolean floor = y < FLOOR + 1;
        // Nothing grows where the boss and the portal stand, so that nothing spawns there.
        if (floor && (p.boss() || p.cell.feature == VoidMazes.PORTAL)) return AIR;
        if (!floor && in < 1.0f && bone(p, x, z)) return BONE;
        float whole = VoidNoise.smooth(x * 0.11, y * 0.11, z * 0.11, seed + 23) + 0.35f * VoidNoise.smooth(x * 0.45, y * 0.45, z * 0.45, seed + 24);
        return whole < 0.2f ? FLESH : whole < 0.3f ? CRACKED : AIR;
    }

    /** Arches across the passages, one in each half between two cells. */
    private boolean rib(Place p, double x, double z) {
        if (p.boss()) return false;
        double u = x - p.midX - 0.5;
        double w = z - p.midZ - 0.5;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double along = u * d.getStepX() + w * d.getStepZ();
            if (p.open(d) && Math.abs(along - (p.room() ? 14.0 : 11.0)) < 0.6 && Math.abs(across(p, d, u, w, along)) < 6.0) {
                return true;
            }
        }
        return false;
    }

    /** The wall with the lock across the way into the arena: the lock opens the five by five blocks around it. */
    private byte doorAt(Place p, int bx, int by, int bz) {
        if (!p.boss()) return AIR;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!p.open(d)) continue;
            int u = bx - p.midX;
            int w = bz - p.midZ;
            if (u * d.getStepX() + w * d.getStepZ() != DOOR) continue;
            int side = Math.abs(u * d.getClockWise().getStepX() + w * d.getClockWise().getStepZ());
            int up = Math.abs(by - FLOOR - 3);
            if (side == 0 && up == 0) return LOCK;
            return side <= 2 && up <= 2 && side + up < 4 ? VEIL : DOORWAY;
        }
        return AIR;
    }

    // ---- The drifting labyrinths

    /** Pieces of the labyrinth floating around it, by cell; none are needed far from its ways. */
    private void addIslets(int cellX, int cellZ, Place p, List<Breach> out) {
        boolean beside = p != null;
        for (int a = -1; a <= 1 && !beside; a++) {
            for (int b = -1; b <= 1 && !beside; b++) beside = VoidMazes.cell(cellX + a, cellZ + b) != null;
        }
        if (!beside) return;
        RandomSource r = RandomSource.create(seed ^ (cellX * 0x9E3779B97F4A7C15L + cellZ * 0xC2B2AE3D27D4EB4FL));
        double x0 = cx * 16 + (cellX - cx) * (double) VoidMazes.CELL;
        double z0 = cz * 16 + (cellZ - cz) * (double) VoidMazes.CELL;
        for (int i = 0; i < 5; i++) {
            Breach islet = new Breach(x0 + r.nextDouble() * VoidMazes.CELL, FLOOR - 11 + r.nextInt(33), z0 + r.nextDouble() * VoidMazes.CELL,
                    1.6f + 2.6f * r.nextFloat(), r.nextLong());
            if (edge(p, islet.x, islet.z) > islet.radius + 3.0f) out.add(islet);
        }
    }

    /** How far a point is from the edge of the ways through the labyrinth, seen from above: below 0 on them. */
    private float edge(Place p, double x, double z) {
        return walls(p, x, FLOOR + 1.5, z);
    }

    private byte adrift(Place p, List<Breach> islets, int bx, int by, int bz) {
        double x = bx + 0.5;
        double y = by + 0.5;
        double z = bz + 0.5;
        float edge = edge(p, x, z);
        if (edge > 3.5f) {
            if (breach(islets, x, y, z) >= 0.0f) return AIR;
            float kind = VoidNoise.hash(bx, by, bz, seed + 30);
            return kind < 0.55f ? ROCK : kind < 0.8f ? STONE : CRACKED;
        }
        boolean arch = rib(p, x, z);
        boolean ground = edge < -0.7f + 1.2f * VoidNoise.smooth(x * 0.22, 0.0, z * 0.22, seed + 31) || arch && edge < 0.6f || walked(p, x, z);
        if (by <= FLOOR) return ground ? island(p, x, z, edge, bx, by, bz) : AIR;
        if (p.boss()) {
            byte hole = blackHole(x - p.arenaX(), y - HOLE_Y, z - p.arenaZ());
            if (hole != AIR) return hole;
        }
        float wall = walls(p, x, y, z);
        if (wall < 0.0f) {
            byte door = doorAt(p, bx, by, bz);
            if (door != AIR) return door;
        }
        if (!ground) {
            // The top of an arch leans out over nothing.
            if (!arch) return AIR;
        }
        if (arch && Math.abs(wall) < 0.65f && archStands(p, x, y, z)
                || ruin(p, bx, by, bz) || p.boss() && by == FLOOR + 1 && edge > -2.0f && edge < -0.9f
                && VoidNoise.smooth(x * 0.3, 0.0, z * 0.3, seed + 32) > -0.35f) {
            float kind = VoidNoise.hash(bx, by, bz, seed + 30);
            return kind < 0.2f ? CRACKED : p.boss() ? ROCK : STONE;
        }
        return AIR;
    }

    /** The ground of an island: deeper the further from its edge, and rough underneath. */
    private byte island(Place p, double x, double z, float edge, int bx, int by, int bz) {
        int down = FLOOR - by;
        double deep = 1.3 + 2.0 * Math.pow(Math.max(0.0f, -edge), 0.72) * (0.8 + 0.5 * VoidNoise.smooth(x * 0.3, 0.0, z * 0.3, seed + 33));
        if (down > deep) return AIR;
        float kind = VoidNoise.hash(bx, by, bz, seed + 30);
        if (down > 0) return kind < (down > deep - 1.0 ? 0.4f : 0.08f) ? CRACKED : down > 2 ? ROCK : STONE;
        if (kind < (edge > -1.5f ? 0.4f : 0.05f)) return CRACKED;
        return switch (p.cell.feature) {
            case VoidMazes.NEST, VoidMazes.CRUST -> CRUST;
            default -> p.boss() || p.cell.feature == VoidMazes.PORTAL ? NO_SPAWN : STONE;
        };
    }

    /** Whether an arch still stands at a point: a few are whole, and of the others each leg is broken at its own height. */
    private boolean archStands(Place p, double x, double y, double z) {
        double u = x - p.midX - 0.5;
        double w = z - p.midZ - 0.5;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double along = u * d.getStepX() + w * d.getStepZ();
            if (!p.open(d) || along < 8.0) continue;
            if (VoidNoise.hash(p.cellX, 40 + d.ordinal(), p.cellZ, seed) < 0.35f) return true;
            int leg = across(p, d, u, w, along) < 0.0 ? 50 : 60;
            return y - FLOOR - 1 < 1.5 + 6.5 * VoidNoise.hash(p.cellX, leg + d.ordinal(), p.cellZ, seed);
        }
        return false;
    }

    /** The stumps of pillars around rooms and the arena. */
    private boolean ruin(Place p, int bx, int by, int bz) {
        if (!p.boss() && !p.room()) return false;
        int n = p.boss() ? 16 : 8;
        double midX = p.boss() ? p.arenaX() : p.midX + 0.5;
        double midZ = p.boss() ? p.arenaZ() : p.midZ + 0.5;
        double reach = p.boss() ? 19.0 : 8.8;
        double step = Math.PI * 2.0 / n;
        int i = Math.floorMod(Mth.floor(Math.atan2(bz + 0.5 - midZ, bx + 0.5 - midX) / step), n);
        double a = (i + 0.5) * step;
        if (Mth.floor(midX + Math.cos(a) * reach) != bx || Mth.floor(midZ + Math.sin(a) * reach) != bz) return false;
        float tall = VoidNoise.hash(Mth.floor(midX), 70 + i, Mth.floor(midZ), seed);
        return by - FLOOR <= (p.boss() ? 3 + 8 * tall : 1 + 6 * tall);
    }

    /** A black ball with a tilted, broken disc of light turning around it. */
    private byte blackHole(double dx, double dy, double dz) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 5.3) return HOLE;
        if (d < 7.0 || d > 14.5 || Math.abs(dy - 0.3 * dx - 0.2 * dz) > 0.55) return AIR;
        // Two arms that wind outwards, thinner the further out.
        double arm = Math.sin(2.0 * Math.atan2(dz, dx) + d * 0.55) * 0.5 + 0.5;
        return arm > (d - 7.0) / 8.5 ? NODULE : AIR;
    }

    // ---- The blocks

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(mpos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private static BlockState cracked() {
        return VEBlocks.CRACKED_ANCIENT_STONE.get().defaultBlockState();
    }

    private static boolean solid(byte b) {
        return b != AIR && b != OUTSIDE && b != NOTHING && b != VEIL && b != RUBBLE && b != LOCK;
    }

    private void place(Place p, byte[] blocks, byte b, int x, int y, int z, int x0, int z0) {
        int wx = x0 + x;
        int wy = y + minY;
        int wz = z0 + z;
        Direction open = null;
        int openSides = 0;
        boolean exposed = false;
        for (Direction d : Direction.values()) {
            byte n = blocks[index(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ())];
            if (n == AIR) {
                open = d;
                openSides++;
            }
            exposed |= n != OUTSIDE && !solid(n) && n != NOTHING;
        }
        BlockState state = switch (b) {
            case CRACKED -> cracked();
            case ROCK -> ConfigBlocks.ancientRock.get().defaultBlockState();
            case CRUST -> ConfigBlocks.crustedStone.get().defaultBlockState();
            case FLESH -> VEBlocks.VOID_FLESH.get().defaultBlockState();
            case BONE -> VEBlocks.VOID_BONE.get().defaultBlockState();
            case HOLE -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case NODULE -> VEBlocks.VOID_NODULE.get().defaultBlockState();
            case NO_SPAWN -> ConfigBlocks.ancientStoneNospawn.get().defaultBlockState();
            case NOTHING -> (exposed ? ConfigBlocks.eldritchNothingExposed : ConfigBlocks.eldritchNothing).get().defaultBlockState();
            case DOORWAY -> ConfigBlocks.ancientDoorway.get().defaultBlockState();
            case VEIL -> ConfigBlocks.eldritchImpassable.get().defaultBlockState();
            case LOCK -> ConfigBlocks.ancientLock.get().defaultBlockState().setValue(BlockStateProperties.FACING, exit(p));
            case RUBBLE -> rubble(wx, wy, wz);
            default -> ConfigBlocks.ancientStone.get().defaultBlockState();
        };
        if (openSides > 0) {
            float roll = VoidNoise.hash(wx, wy, wz, seed + 11);
            float kind = VoidNoise.hash(wx, wy, wz, seed + 12);
            if (b == STONE || b == NO_SPAWN || b == ROCK) {
                if (p != null && p.cell.feature == VoidMazes.TRAPS && b == STONE && roll < 0.25f) {
                    state = ConfigBlocks.runedStone.get().defaultBlockState();
                } else if (roll < 0.035f) {
                    state = (kind < 0.67f ? ConfigBlocks.eldritchStoneGlowing : kind < 0.96f || b != STONE
                            ? ConfigBlocks.eldritchStoneGlyphed : ConfigBlocks.runedStone).get().defaultBlockState();
                }
            } else if (b == FLESH) {
                float vein = Math.abs(VoidNoise.smooth(wx * 0.12, wy * 0.12, wz * 0.12, seed + 25));
                if (roll < 0.022f) state = VEBlocks.VOID_NODULE.get().defaultBlockState();
                else if (vein < 0.045f) state = VEBlocks.VEINED_VOID_FLESH.get().defaultBlockState();
            } else if (b == CRUST) {
                if (roll < 0.035f) {
                    state = ConfigBlocks.eldritchStoneGlowing.get().defaultBlockState();
                } else if (roll > 0.985f && openSides == 1) {
                    state = ConfigBlocks.crustedOpening.get().defaultBlockState().setValue(BlockStateProperties.FACING, open);
                }
            }
        }
        set(wx, wy, wz, state);
        // Urns here and there on whole floor.
        if (wy == FLOOR && blocks[index(x, y + 1, z)] == AIR && (b == STONE || b == CRUST || b == FLESH)
                && VoidNoise.hash(wx, wy, wz, seed + 13) < (b == CRUST ? 0.03f : 0.004f)) {
            float rare = VoidNoise.hash(wx, wy, wz, seed + 14);
            set(wx, wy + 1, wz, (rare < 0.025f ? ConfigBlocks.lootUrnRare : rare < 0.1f ? ConfigBlocks.lootUrnUncommon
                    : ConfigBlocks.lootUrnCommon).get().defaultBlockState());
        }
    }

    private static Direction exit(Place p) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (p.open(d)) return d;
        }
        return Direction.NORTH;
    }

    /** A loose piece of wall, hanging in a breach. */
    private BlockState rubble(int x, int y, int z) {
        float kind = VoidNoise.hash(x, y, z, seed + 15);
        if (kind < 0.4f) return cracked();
        if (kind < 0.7f) {
            return ConfigBlocks.ancientStairs.get().defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.from2DDataValue((int) (kind * 1000.0f) & 3))
                    .setValue(StairBlock.HALF, kind < 0.55f ? Half.TOP : Half.BOTTOM);
        }
        return kind < 0.9f ? ConfigBlocks.ancientSlab.get().defaultBlockState()
                .setValue(SlabBlock.TYPE, kind < 0.8f ? SlabType.TOP : SlabType.BOTTOM)
                : ConfigBlocks.ancientStone.get().defaultBlockState();
    }

    // ---- What the rooms hold

    private void furnish(Place p, byte[] blocks, int chunkX, int chunkZ) {
        BlockPos mid = new BlockPos(p.midX, FLOOR + 1, p.midZ);
        boolean here = p.midX >> 4 == chunkX && p.midZ >> 4 == chunkZ;
        GenWorld world = new GenWorld(level, random);
        switch (p.cell.feature) {
            case VoidMazes.PORTAL -> {
                if (!here) return;
                world.setBlock(mid.getX(), mid.getY(), mid.getZ(), OldBlocks.blockEldritch, 3, 3);
                world.setBlock(mid.getX(), mid.getY() + 1, mid.getZ(), OldBlocks.blockEldritchPortal);
                GenCommon.genObelisk(world, mid.getX(), mid.getY() + 2, mid.getZ());
            }
            case VoidMazes.KEY -> {
                if (!here) return;
                world.setBlock(mid.getX(), mid.getY(), mid.getZ(), OldBlocks.blockEldritch, 3, 3);
                GenKeyRoom.furnish(world, random, mid, chunkX, chunkZ);
            }
            case VoidMazes.LIBRARY -> {
                for (int a = -6; a <= 6; a += 6) {
                    for (int b = -6; b <= 6; b += 6) {
                        if (Math.abs(a) == Math.abs(b)) pillar(mid.offset(a, 0, b), chunkX, chunkZ);
                    }
                }
            }
            case VoidMazes.TAINT -> {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = 1; y < height - 1; y++) {
                            BlockPos at = new BlockPos(chunkX * 16 + x, y + minY, chunkZ * 16 + z);
                            if (blocks[index(x, y, z)] == AIR && random.nextInt(3) != 0 && level.isEmptyBlock(at)
                                    && world.isAdjacentToSolidBlock(at.getX(), at.getY(), at.getZ())) {
                                level.setBlock(at, BlockTaintFibre.getActualState(ConfigBlocks.taintFibre.get().defaultBlockState(),
                                        level, at), Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                }
            }
            case VoidMazes.WEBS -> {
                if (!here) return;
                for (BlockPos at : BlockPos.betweenClosed(mid.offset(-5, 0, -5), mid.offset(5, 6, 5))) {
                    if (random.nextFloat() < 0.3f && level.isEmptyBlock(at)) {
                        level.setBlock(at, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                level.setBlock(mid.above(), Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(mid.above()) instanceof SpawnerBlockEntity spawner) {
                    spawner.setEntityId(TCEntities.MIND_SPIDER.get(), random);
                }
            }
            default -> {
            }
        }
    }

    /** A library pillar: glyphed stones above and below, with a gap between them. */
    private void pillar(BlockPos at, int chunkX, int chunkZ) {
        if (at.getX() >> 4 != chunkX || at.getZ() >> 4 != chunkZ) return;
        BlockState slab = ConfigBlocks.ancientSlab.get().defaultBlockState();
        int x = at.getX();
        int y = at.getY();
        int z = at.getZ();
        set(x, y, z, ConfigBlocks.ancientPedestal.get().defaultBlockState());
        set(x, y + 1, z, ConfigBlocks.eldritchStoneGlyphed.get().defaultBlockState());
        set(x, y + 2, z, slab.setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        set(x, y + 5, z, slab.setValue(SlabBlock.TYPE, SlabType.TOP));
        set(x, y + 6, z, ConfigBlocks.eldritchStoneGlyphed.get().defaultBlockState());
        for (int up = y + 7; up < (drifting ? y + 9 : MAX_Y) && level.isEmptyBlock(mpos.set(x, up, z)); up++) {
            set(x, up, z, ConfigBlocks.ancientPedestal.get().defaultBlockState());
        }
    }

    /** Tilted pieces of the wall adrift around a breach. Block displays: no collision, nothing to trip on. */
    private void scatter(Breach b) {
        int n = 2 + random.nextInt(3);
        for (int i = 0; i < n; i++) {
            double x = b.x + (random.nextDouble() - 0.5) * b.radius * 2.2;
            double y = b.y + (random.nextDouble() - 0.4) * b.radius * 2.0;
            double z = b.z + (random.nextDouble() - 0.5) * b.radius * 2.2;
            if (!drifting) y = Math.max(FLOOR + 2.5, y);
            if (!level.hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4) || !level.isEmptyBlock(BlockPos.containing(x, y, z))) continue;
            Display.BlockDisplay piece = EntityType.BLOCK_DISPLAY.create(level.getLevel());
            if (piece == null) return;
            float scale = 0.35f + 0.5f * random.nextFloat();
            Quaternionf turn = new Quaternionf().rotateXYZ(random.nextFloat() * 6.28f, random.nextFloat() * 6.28f, random.nextFloat() * 6.28f);
            BlockState state = random.nextInt(3) == 0 ? ConfigBlocks.ancientStone.get().defaultBlockState() : cracked();
            CompoundTag tag = new CompoundTag();
            tag.put("block_state", NbtUtils.writeBlockState(state));
            CompoundTag shape = new CompoundTag();
            Vector3f corner = turn.transform(new Vector3f(-0.5f * scale));
            shape.put("translation", floats(corner.x, corner.y, corner.z));
            shape.put("left_rotation", floats(turn.x, turn.y, turn.z, turn.w));
            shape.put("scale", floats(scale, scale, scale));
            shape.put("right_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
            tag.put("transformation", shape);
            piece.load(tag);
            piece.setPos(x, y, z);
            level.addFreshEntity(piece);
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }
}
