package voidexpeditions.maze;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import thaumcraft.common.world.dim.Cell;
import thaumcraft.common.world.dim.CellLoc;
import thaumcraft.common.world.dim.MazeHandler;
import thaumcraft.common.world.dim.MazeThread;
import voidexpeditions.run.Difficulty;
import voidexpeditions.run.ExpeditionDim;

/**
 * The layout of the expeditions' labyrinths. They are drawn by Thaumcraft's maze generator, but each of their cells is
 * {@link #CELL} blocks wide, two chunks, to leave room for wide passages and rooms.
 * <p>
 * Thaumcraft's shared maze map has one cell per chunk, so the cells drawn are kept in it {@link #PLAN} chunks away from
 * where they are built, with how broken the labyrinth is beside them. In place the map only gets the boss arena, which
 * the ancient lock and the no-building rule around bosses look up by chunk. A labyrinth with no plan was made before
 * this and is left to Thaumcraft's generator.
 */
public final class VoidMazes {
    /** The width of a cell, in blocks. */
    public static final int CELL = 32;
    /** Where the drawn cells are kept in the maze map, in chunks past where they are built. */
    private static final int PLAN = 500000;
    /** Where a plan keeps how broken its labyrinth is: this far from its middle, past any cell. */
    private static final int RUIN_OFFSET = 18;
    /** Beside it, its style: the ordinal plus one, or nothing for the labyrinths made when all were {@link VoidStyle#CRACKS}. */
    private static final int STYLE_OFFSET = 19;

    static final int PORTAL = 1;
    static final int BOSS = 2;
    static final int KEY = 6;
    static final int NEST = 7;
    static final int LIBRARY = 8;
    static final int TRAPS = 11;
    static final int CRUST = 12;
    static final int TAINT = 13;
    static final int WEBS = 14;

    private VoidMazes() {
    }

    /** Draws a labyrinth of size by size cells around these chunk coordinates. */
    public static void layOut(int cx, int cz, int size, Difficulty difficulty, int encounter, int length, long seed) {
        new MazeThread(cx + PLAN, cz, size, size, seed).run();
        // From 1 (barely cracked) to 100: with how far the run is, and a little with its difficulty.
        float progress = VoidStyle.progress(encounter, length);
        int ruin = Math.min(100, 25 + Math.round(55 * progress) + 10 * difficulty.ordinal());
        MazeHandler.putToHashMapRaw(new CellLoc(cx + PLAN, cz + RUIN_OFFSET), (short) ruin);
        MazeHandler.putToHashMapRaw(new CellLoc(cx + PLAN, cz + STYLE_OFFSET), (short) (VoidStyle.at(encounter, length).ordinal() + 1));
        for (int a = -size; a <= size; a++) {
            for (int b = -size; b <= size; b++) {
                Cell c = cell(cx + a, cz + b);
                if (c != null && isBoss(c)) markArena(cx, cz, cx + a, cz + b, c);
            }
        }
    }

    /**
     * One of the four cells of the boss arena. The lock looks for the four chunks around the arena's middle as if they
     * were the whole room (features 2 to 5), and for the exit on one of them; the chunks around them only count as
     * part of a boss room.
     */
    private static void markArena(int cx, int cz, int cellX, int cellZ, Cell c) {
        int chunkX = cx + (cellX - cx) * 2;
        int chunkZ = cz + (cellZ - cz) * 2;
        int east = (c.feature - BOSS) & 1;
        int south = (c.feature - BOSS) >> 1;
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                Cell mark = new Cell();
                mark.feature = (byte) (BOSS + 3);
                if (i != east && j != south) {
                    mark.feature = c.feature;
                    mark.north = c.north;
                    mark.south = c.south;
                    mark.east = c.east;
                    mark.west = c.west;
                }
                MazeHandler.putToHashMap(new CellLoc(chunkX + i, chunkZ + j), mark);
            }
        }
    }

    static boolean isBoss(Cell c) {
        return c.feature >= BOSS && c.feature < BOSS + 4;
    }

    @Nullable
    static Cell cell(int cellX, int cellZ) {
        Cell c = MazeHandler.getFromHashMap(new CellLoc(cellX + PLAN, cellZ));
        return c == null || c.pack() == 0 ? null : c;
    }

    /** The portal of the labyrinth laid out around these chunk coordinates: the middle of its middle cell. */
    public static BlockPos portal(int cx, int cz) {
        return new BlockPos(cx * 16 + CELL / 2, VoidMazeBuilder.FLOOR + 1, cz * 16 + CELL / 2);
    }

    /** The middle chunk of the labyrinth a chunk is part of. */
    private static int middleX(int chunkX) {
        return ExpeditionDim.START + Math.round((chunkX - ExpeditionDim.START) / (float) ExpeditionDim.SPACING) * ExpeditionDim.SPACING;
    }

    private static int middleZ(int chunkZ) {
        return Math.round(chunkZ / (float) ExpeditionDim.SPACING) * ExpeditionDim.SPACING;
    }

    /** The middle of the boss arena of the labyrinth this block is part of, on its floor; null if it has none. */
    @Nullable
    public static BlockPos arena(BlockPos pos) {
        int cx = middleX(pos.getX() >> 4);
        int cz = middleZ(pos.getZ() >> 4);
        for (int a = -RUIN_OFFSET + 1; a < RUIN_OFFSET; a++) {
            for (int b = -RUIN_OFFSET + 1; b < RUIN_OFFSET; b++) {
                Cell c = cell(cx + a, cz + b);
                // The first of its four cells is the north-western one.
                if (c != null && c.feature == BOSS) {
                    return new BlockPos(cx * 16 + (a + 1) * CELL, VoidMazeBuilder.FLOOR + 1, cz * 16 + (b + 1) * CELL);
                }
            }
        }
        return null;
    }

    /** The portal of the labyrinth this block is part of. */
    public static BlockPos portalNear(BlockPos pos) {
        return portal(middleX(pos.getX() >> 4), middleZ(pos.getZ() >> 4));
    }

    /** Builds a chunk of an expedition labyrinth; false if its labyrinth is one of the old, small ones. */
    public static boolean generate(WorldGenLevel level, RandomSource random, int chunkX, int chunkZ) {
        // The plans' own place in the map is not built.
        if (chunkX >= ExpeditionDim.START + PLAN / 2) return true;
        int cx = middleX(chunkX);
        int cz = middleZ(chunkZ);
        short ruin = MazeHandler.getFromHashMapRaw(new CellLoc(cx + PLAN, cz + RUIN_OFFSET));
        if (ruin <= 0) return false;
        int style = MazeHandler.getFromHashMapRaw(new CellLoc(cx + PLAN, cz + STYLE_OFFSET));
        new VoidMazeBuilder(level, random, cx, cz, ruin / 100.0f, VoidStyle.values()[Math.max(0, style - 1)]).build(chunkX, chunkZ);
        return true;
    }
}
