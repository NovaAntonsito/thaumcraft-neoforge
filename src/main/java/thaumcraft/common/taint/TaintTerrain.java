package thaumcraft.common.taint;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.blocks.world.taint.BlockTaintFibre;
import thaumcraft.common.blocks.world.taint.BlockTaintStructure;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.config.ConfigBlocks;

/** What the taint structures do to the ground: where they fit, which blocks they hold up and what the spores infect. */
public final class TaintTerrain {
    /** Blocks that belong to a living structure, so that crusted taint in arches and roofs does not fall. */
    private static final Map<ResourceKey<Level>, Set<Long>> HELD = new ConcurrentHashMap<>();

    private TaintTerrain() {
    }

    public static boolean isHeld(Level world, BlockPos pos) {
        Set<Long> held = HELD.get(world.dimension());
        return held != null && held.contains(pos.asLong());
    }

    private static void hold(Level world, BlockPos pos) {
        HELD.computeIfAbsent(world.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.asLong());
    }

    public static void holdAll(Level world, TaintStructure kind, BlockPos origin, Rotation rotation) {
        for (TaintStructure.Piece p : kind.pieces) {
            hold(world, origin.offset(p.pos().rotate(rotation)));
        }
    }

    public static void letGo(Level world, TaintStructure kind, BlockPos origin, Rotation rotation) {
        Set<Long> held = HELD.get(world.dimension());
        if (held == null) return;
        for (TaintStructure.Piece p : kind.pieces) {
            held.remove(origin.offset(p.pos().rotate(rotation)).asLong());
        }
    }

    public static void clear(Level world) {
        HELD.remove(world.dimension());
    }

    /** Air, plants, leaves and taint that is not part of a core or of a tree-sized lump of flesh. Never something built. */
    public static boolean canGrowInto(BlockState state) {
        if (state.isAir()) return true;
        if (state.getBlock() instanceof BlockTaintStructure || state.is(ConfigBlocks.taintFlesh.get())) return false;
        return TaintHelper.isTaint(state) || (state.getFluidState().isEmpty() && TaintHelper.isReplaceable(state)) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.FLOWERS) || state.getBlock() instanceof BushBlock;
    }

    /** Natural ground: a structure on a slope leaves it where it is. */
    public static boolean isGround(BlockState state) {
        return isSoil(state) || isRock(state) || state.is(ConfigBlocks.taintSoil.get()) || state.is(ConfigBlocks.taintRock.get());
    }

    private static boolean isSoil(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Blocks.SNOW_BLOCK);
    }

    private static boolean isRock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.SANDSTONE) || state.is(ConfigBlocks.stonePorous.get());
    }

    public static boolean isSolid(Level world, BlockPos pos) {
        return world.getBlockState(pos).isFaceSturdy(world, pos, Direction.UP);
    }

    /** A crystal of vis: any crystal but the flux one. */
    public static boolean isVisCrystal(BlockState state) {
        return state.getBlock() instanceof BlockCrystal c && c.aspect != Aspect.FLUX;
    }

    /** The highest ground block of the column within dy of pos, under air, plants or taint fibre. */
    @Nullable
    public static BlockPos surface(Level world, BlockPos pos, int dy) {
        if (!world.isLoaded(pos)) return null;
        BlockPos.MutableBlockPos p = pos.above(dy).mutable();
        boolean open = false;
        for (int i = 0; i <= dy * 2; ++i, p.move(Direction.DOWN)) {
            BlockState state = world.getBlockState(p);
            boolean ground = isGround(state) || state.is(ConfigBlocks.taintVein.get()) || state.is(ConfigBlocks.taintCrust.get());
            if (ground && open) return p.immutable();
            open = !ground && canGrowInto(state) || (state.getCollisionShape(world, p).isEmpty() && state.getFluidState().isEmpty());
        }
        return null;
    }

    /**
     * Puts one block of a structure in place, on top of crust if it would hang. False if nothing changed. Quiet is for
     * whoever places many at once: hundreds of sounds in one tick leave no room for any other.
     */
    public static boolean placePiece(Level world, BlockPos origin, Rotation rotation, TaintStructure.Piece piece, boolean quiet) {
        BlockPos p = origin.offset(piece.pos().rotate(rotation));
        hold(world, p);
        BlockState want = piece.part().state(rotation);
        BlockState old = world.getBlockState(p);
        if (old.is(want.getBlock()) || !canGrowInto(old)) return false;
        if (piece.pos().getY() == 0 && piece.part() != TaintStructure.Part.ORB) {
            for (int i = 3; i > 0; --i) {
                BlockPos q = p.below(i);
                if (!isSolid(world, q) && canGrowInto(world.getBlockState(q))) {
                    world.setBlockAndUpdate(q, ConfigBlocks.taintCrust.get().defaultBlockState());
                }
            }
        }
        if (piece.part() == TaintStructure.Part.ORB && !isSolid(world, p.below())) return false;
        world.setBlockAndUpdate(p, want);
        if (!quiet && want.getBlock() != ConfigBlocks.taintFeature.get()) world.blockEvent(p, want.getBlock(), 1, 0);
        return true;
    }

    /**
     * Infects the natural ground in a disc: soil and rock turn into taint, plants into taint fibre. Wood and anything
     * built stay, unlike with the slow spread of the fibres. Returns how many blocks changed.
     */
    public static int infect(Level world, BlockPos center, int radius, boolean ragged) {
        int n = 0;
        for (int x = -radius; x <= radius; ++x) {
            for (int z = -radius; z <= radius; ++z) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius || (ragged && d > radius * 0.7 && world.random.nextInt(3) == 0)) continue;
                BlockPos g = surface(world, center.offset(x, 0, z), Math.max(6, radius / 2));
                if (g == null || !TaintHelper.isNearTaintSeed(world, g)) continue;
                BlockState state = world.getBlockState(g);
                if (!TaintHelper.isTaint(state)) {
                    Block to = isRock(state) ? ConfigBlocks.taintRock.get() : ConfigBlocks.taintSoil.get();
                    world.setBlockAndUpdate(g, to.defaultBlockState());
                    // Only the small patches of the spores: the sound of a whole colony at once would drown every other.
                    if (radius < 4) world.blockEvent(g, to, 1, 0);
                    ++n;
                }
                BlockPos up = g.above();
                BlockState above = world.getBlockState(up);
                boolean plant = !above.isAir() && !TaintHelper.isTaint(above) && canGrowInto(above) && !above.is(BlockTags.LEAVES);
                if (plant || (above.isAir() && world.random.nextInt(3) == 0)) {
                    if (plant) world.removeBlock(up, false);
                    BlockState fibre = BlockTaintFibre.getActualState(ConfigBlocks.taintFibre.get().defaultBlockState(), world, up);
                    world.setBlockAndUpdate(up, fibre);
                }
            }
        }
        return n;
    }

    /** The cells from one column to another, one step at a time, for the veins of the heart. */
    public static java.util.List<BlockPos> path(BlockPos from, BlockPos to) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        int x = from.getX();
        int z = from.getZ();
        while (x != to.getX() || z != to.getZ()) {
            int dx = to.getX() - x;
            int dz = to.getZ() - z;
            boolean alongX = Math.abs(dx) > Math.abs(dz) || (Math.abs(dx) == Math.abs(dz) && ((x * 31 + z) & 1) == 0);
            if (alongX) x += Mth.sign(dx);
            else z += Mth.sign(dz);
            out.add(new BlockPos(x, from.getY(), z));
        }
        return out;
    }
}
