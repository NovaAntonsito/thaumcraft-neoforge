package thaumcraft.common.taint;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.config.ConfigBlocks;

/**
 * The structures a taint seed grows, each with a job for the infestation. Not in Thaumcraft.
 * <p>
 * A structure is a blueprint of taint blocks around an origin on the ground, plus one core block
 * ({@link thaumcraft.common.blocks.world.taint.BlockTaintStructure}) that does the work, draws the moving parts and
 * is the weak spot: without it the rest falls apart. Blueprints face south (+z) and can be turned.
 */
public enum TaintStructure {
    /** Throws spores that infect healthy ground far away. */
    MORTAR(1, 3, new BlockPos(0, 2, 0)),
    /** Drinks vis, and vis crystals, and gives flux back. */
    SIPHON(1, 4, new BlockPos(0, 1, 0)),
    /** Gives birth to tainted mobs. */
    WOMB(2, 5, new BlockPos(0, 1, -2)),
    /** Spots players, warns the mobs and raises tentacles under them. */
    WATCHER(2, 2, new BlockPos(0, 3, 0)),
    /** Breathes flux into the chunks around it, and taint poison on whoever is close. */
    BELLOWS(3, 4, new BlockPos(0, 4, 0)),
    /** Grows around the seed and closes when it is attacked. */
    RIBCAGE(3, 3, new BlockPos(2, 0, 0)),
    /** The boss: links the structures and regrows a dead seed. */
    HEART(3, 8, new BlockPos(0, 8, 0));

    /** What a blueprint is made of. */
    public enum Part {
        LOG, LOG_X, LOG_Z, CRUST, FLESH, ORB, GEYSER;

        public BlockState state(Rotation rotation) {
            return switch (this) {
                case LOG -> log(Direction.Axis.Y);
                case LOG_X -> log(turned(rotation) ? Direction.Axis.Z : Direction.Axis.X);
                case LOG_Z -> log(turned(rotation) ? Direction.Axis.X : Direction.Axis.Z);
                case CRUST -> ConfigBlocks.taintCrust.get().defaultBlockState();
                case FLESH -> ConfigBlocks.taintFlesh.get().defaultBlockState();
                case ORB -> ConfigBlocks.taintFeature.get().defaultBlockState();
                case GEYSER -> ConfigBlocks.taintGeyser.get().defaultBlockState();
            };
        }

        private static boolean turned(Rotation r) {
            return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90;
        }

        private static BlockState log(Direction.Axis axis) {
            return ConfigBlocks.taintLog.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        }
    }

    public record Piece(BlockPos pos, Part part) {
    }

    /** The tier of infestation that starts growing it. */
    public final int tier;
    /** How far it reaches from its origin, to keep structures apart. */
    public final int radius;
    /** Where the core goes, from the origin. */
    public final BlockPos core;
    /** Bottom to top, without the core. */
    public final List<Piece> pieces;
    /** Places that have to be free besides those of the pieces: the way out of the womb, the room of the heart. */
    public final List<BlockPos> free;

    TaintStructure(int tier, int radius, BlockPos core) {
        this.tier = tier;
        this.radius = radius;
        this.core = core;
        Plan plan = new Plan();
        switch (name()) {
            case "MORTAR" -> mortar(plan);
            case "SIPHON" -> siphon(plan);
            case "WOMB" -> womb(plan);
            case "WATCHER" -> watcher(plan);
            case "BELLOWS" -> bellows(plan);
            case "RIBCAGE" -> ribcage(plan);
            default -> heart(plan);
        }
        pieces = plan.done(core);
        free = List.copyOf(plan.free);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Block block() {
        return ConfigBlocks.taintStructures.get(this).get();
    }

    public BlockPos coreAt(BlockPos origin, Rotation rotation) {
        return origin.offset(core.rotate(rotation));
    }

    public BlockPos originOf(BlockPos corePos, Rotation rotation) {
        return corePos.subtract(core.rotate(rotation));
    }

    // ---- blueprints

    private static final class Plan {
        private final java.util.Map<BlockPos, Part> parts = new java.util.LinkedHashMap<>();
        private final List<BlockPos> free = new ArrayList<>();

        Plan set(int x, int y, int z, Part part) {
            parts.put(new BlockPos(x, y, z), part);
            return this;
        }

        void free(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
                free.add(p.immutable());
            }
        }

        List<Piece> done(BlockPos core) {
            List<Piece> out = new ArrayList<>();
            parts.forEach((p, part) -> {
                if (!p.equals(core)) out.add(new Piece(p, part));
            });
            // Orbs last: they break off without a block under them.
            out.sort(java.util.Comparator.<Piece>comparingInt(p -> p.part == Part.ORB ? 1 : 0).thenComparingInt(p -> p.pos.getY()));
            return List.copyOf(out);
        }
    }

    /** A number from 0 to 1 out of a position, always the same. */
    private static double hash(int x, int y, int z) {
        return Mth.frac(Math.sin(x * 127.1 + y * 311.7 + z * 74.7 + 3.3) * 43758.5453);
    }

    private static void mortar(Plan p) {
        p.set(0, 0, 0, Part.LOG).set(0, 1, 0, Part.LOG).set(1, 0, 0, Part.LOG_X).set(-1, 0, 0, Part.LOG_X).set(0, 0, 1, Part.LOG_Z)
                .set(0, 0, -1, Part.LOG_Z).set(2, 0, 0, Part.ORB).set(-1, 0, 1, Part.CRUST).set(1, 0, -1, Part.CRUST).set(-1, 1, 0, Part.ORB);
        p.free(0, 3, 0, 0, 5, 0);
    }

    private static void siphon(Plan p) {
        for (int[] c : new int[][] {{-1, 0}, {0, -1}, {0, 1}, {1, 0}, {-1, 1}, {-2, 0}}) {
            p.set(c[0], 0, c[1], Part.CRUST);
        }
        p.set(0, 0, 0, Part.FLESH).set(-1, 1, 0, Part.CRUST).set(-1, 1, -1, Part.LOG).set(-1, 0, -1, Part.LOG).set(-1, 2, -1, Part.GEYSER)
                .set(-2, 1, 0, Part.LOG).set(-2, 2, 0, Part.GEYSER);
        p.free(0, 2, 0, 3, 5, 0);
    }

    private static void womb(Plan p) {
        for (int x : new int[] {-2, 1}) {
            for (int z : new int[] {0, -1}) {
                for (int y = 0; y < 3; ++y) {
                    p.set(x, y, z, z == 0 && y == 0 ? Part.LOG : hash(x, y, z) < 0.7 ? Part.FLESH : Part.CRUST);
                }
            }
        }
        for (int x : new int[] {-3, 2}) {
            for (int y = 1; y <= 2; ++y) {
                wall(p, x, y, -1);
                if (y == 1) wall(p, x, y, -2);
            }
        }
        for (int x = -2; x <= 1; ++x) {
            for (int y = 0; y < 4; ++y) {
                if (y < 3 || (x > -2 && x < 1)) wall(p, x, y, -2);
            }
            wall(p, x, 3, -1);
            wall(p, x, 3, 0);
        }
        for (int x = -1; x <= 0; ++x) {
            wall(p, x, 1, -3);
            wall(p, x, 2, -3);
        }
        p.set(-1, 4, -1, Part.FLESH).set(0, 4, -1, Part.CRUST).set(-1, 5, -1, Part.ORB).set(0, 4, 0, Part.ORB).set(-3, 0, 0, Part.LOG_X)
                .set(2, 0, 0, Part.LOG_X).set(-3, 0, -1, Part.CRUST).set(2, 0, -1, Part.CRUST).set(-4, 0, 0, Part.ORB).set(-3, 3, -1, Part.ORB)
                .set(-3, 1, 0, Part.ORB);
        p.free(-1, 0, -1, 0, 2, 1);
    }

    private static void wall(Plan p, int x, int y, int z) {
        p.set(x, y, z, hash(x * 2 + 1, y, z + 7) < 0.62 ? Part.FLESH : Part.CRUST);
    }

    private static void watcher(Plan p) {
        p.set(0, 0, 0, Part.LOG).set(0, 1, 0, Part.LOG).set(0, 2, 0, Part.LOG).set(1, 0, 0, Part.CRUST).set(-1, 0, 0, Part.CRUST)
                .set(0, 0, 1, Part.CRUST).set(0, 0, -1, Part.CRUST).set(-1, 1, 0, Part.ORB).set(0, 1, -1, Part.CRUST);
        p.free(0, 4, 0, 0, 7, 0);
    }

    private static void bellows(Plan p) {
        for (int y = 0; y < 4; ++y) {
            p.set(0, y, 0, Part.LOG);
        }
        for (int[] c : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, -1}, {-1, -1}}) {
            p.set(c[0], 0, c[1], Part.CRUST);
        }
        p.set(-2, 0, 0, Part.LOG_X).set(2, 0, 0, Part.LOG_X).set(-2, 0, -1, Part.ORB).set(3, 0, 0, Part.ORB);
        p.free(-2, 1, 0, 2, 4, 0);
        p.free(0, 5, 0, 0, 6, 0);
    }

    private static void ribcage(Plan p) {
        for (int[] c : new int[][] {{-2, 0}, {0, 2}, {0, -2}, {2, 1}, {-2, -1}, {1, -2}, {-1, 2}}) {
            p.set(c[0], 0, c[1], (c[0] + c[1]) % 2 != 0 ? Part.FLESH : Part.CRUST);
        }
        p.set(-1, 0, -2, Part.ORB);
    }

    private static void heart(Plan p) {
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -1; z <= 1; ++z) {
                boolean m = z == 0;
                for (int y = 0; y < 4; ++y) {
                    p.set(s * 5, y, z, m ? Part.LOG : y % 2 != 0 ? Part.CRUST : Part.FLESH);
                }
                p.set(s * 5, 4, z, Part.CRUST);
                p.set(s * 4, 4, z, m ? Part.LOG : Part.CRUST).set(s * 4, 5, z, m ? Part.LOG : Part.CRUST);
                p.set(s * 3, 6, z, m ? Part.LOG : Part.CRUST).set(s * 3, 7, z, m ? Part.LOG : Part.FLESH);
                p.set(s * 4, 6, z, m ? Part.FLESH : Part.ORB);
                p.set(s * 2, 7, z, Part.CRUST);
                for (int x = 0; x < 3; ++x) {
                    p.set(s * x, 8, z, m ? Part.FLESH : Part.CRUST);
                }
                if (m) {
                    p.set(s * 6, 0, z, Part.LOG_X).set(s * 6, 1, z, Part.CRUST).set(s * 6, 2, z, Part.ORB).set(s * 7, 0, z, Part.ORB)
                            .set(s * 5, 5, z, Part.ORB);
                } else {
                    p.set(s * 6, 0, z, Part.CRUST);
                }
            }
            p.set(s * 5, 0, 2, Part.LOG_Z).set(s * 5, 0, -2, Part.LOG_Z).set(s * 5, 1, 2, Part.ORB);
        }
        p.set(0, 9, 0, Part.FLESH).set(1, 9, 0, Part.ORB).set(-1, 9, 0, Part.CRUST);
        p.free(-3, 1, -1, 3, 6, 1);
    }
}
