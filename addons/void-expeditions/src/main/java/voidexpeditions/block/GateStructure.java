package voidexpeditions.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.lib.SoundsTC;
import voidexpeditions.registry.VEBlocks;

/**
 * The void gate: a ring of 16 segments standing upright, seven blocks across like a stargate, around 21 empty
 * blocks, and its expedition terminal standing on the ground two blocks in front of or behind the lowest segment,
 * like a dialing device. A caster on a segment or on the terminal forms the whole: the terminal is linked to the ring,
 * the blocks become the round gate, and when the dialling is over the void horizon fills it (see
 * {@link GateTimeline}). Taking any part away collapses the horizon.
 * <p>
 * Offsets are (u, v): u along the ring's horizontal axis, v up, from the middle of the ring.
 */
public final class GateStructure {
    public static final int RADIUS = 3;
    public static final List<int[]> FRAME = List.of(
            new int[]{-1, 3}, new int[]{0, 3}, new int[]{1, 3},
            new int[]{-2, 2}, new int[]{2, 2},
            new int[]{-3, 1}, new int[]{3, 1},
            new int[]{-3, 0}, new int[]{3, 0},
            new int[]{-3, -1}, new int[]{3, -1},
            new int[]{-2, -2}, new int[]{2, -2},
            new int[]{-1, -3}, new int[]{0, -3}, new int[]{1, -3});
    /** The segments in order around the circle, from the lowest one, as a stargate is dialed. */
    public static final int[][] AROUND = {{0, -3}, {1, -3}, {2, -2}, {3, -1}, {3, 0}, {3, 1}, {2, 2}, {1, 3}, {0, 3}, {-1, 3},
            {-2, 2}, {-3, 1}, {-3, 0}, {-3, -1}, {-2, -2}, {-1, -3}};
    public static final List<int[]> INTERIOR;

    static {
        ArrayList<int[]> in = new ArrayList<>();
        for (int v = -2; v <= 2; v++) {
            int half = Math.abs(v) == 2 ? 1 : 2;
            for (int u = -half; u <= half; u++) in.add(new int[]{u, v});
        }
        INTERIOR = List.copyOf(in);
    }

    /** Set while a gate is being taken apart, so its own block changes do not start another collapse. */
    private static boolean collapsing;

    private GateStructure() {
    }

    /** How far in front of or behind the lowest segment the terminal stands. */
    public static final int TERMINAL_DISTANCE = 2;

    private static BlockPos at(BlockPos center, Direction.Axis axis, int u, int v) {
        return axis == Direction.Axis.X ? center.offset(u, v, 0) : center.offset(0, v, u);
    }

    /** The horizontal direction the ring faces: across its plane. */
    private static Direction facing(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
    }

    /** An unlinked terminal in either place of this ring, or null. */
    @Nullable
    private static ExpeditionTerminalBlockEntity findTerminal(Level level, BlockPos center, Direction.Axis axis) {
        BlockPos foot = center.below(RADIUS);
        for (int d : new int[]{TERMINAL_DISTANCE, -TERMINAL_DISTANCE}) {
            if (level.getBlockEntity(foot.relative(facing(axis), d)) instanceof ExpeditionTerminalBlockEntity t && !t.isLinked()) {
                return t;
            }
        }
        return null;
    }

    /** The middle of a whole, unformed ring through this segment, along the given axis; null if there is none. */
    @Nullable
    private static BlockPos findCenter(Level level, BlockPos segment, Direction.Axis axis) {
        for (int[] f : FRAME) {
            BlockPos center = at(segment, axis, -f[0], -f[1]);
            if (isWholeRing(level, center, axis)) return center;
        }
        return null;
    }

    private static boolean isWholeRing(Level level, BlockPos center, Direction.Axis axis) {
        for (int[] f : FRAME) {
            BlockState s = level.getBlockState(at(center, axis, f[0], f[1]));
            if (!s.is(VEBlocks.VOID_GATE_RING.get()) || s.getValue(VoidGateRingBlock.FORMED)) return false;
        }
        for (int[] i : INTERIOR) {
            if (!level.getBlockState(at(center, axis, i[0], i[1])).canBeReplaced()) return false;
        }
        return true;
    }

    private static final Direction.Axis[] AXES = {Direction.Axis.X, Direction.Axis.Z};

    /** A caster on a segment: forms the gate it belongs to, if the ring is whole and its terminal in place. */
    public static boolean tryFormFromSegment(Level level, BlockPos segment, Player player) {
        for (Direction.Axis axis : AXES) {
            BlockPos center = findCenter(level, segment, axis);
            if (center != null) return tryForm(level, center, axis, player);
        }
        say(level, player, "voidexpeditions.gate.incomplete");
        return false;
    }

    /** A caster on a terminal: forms the gate it stands before, if there is a whole ring there. */
    public static boolean tryFormFromTerminal(Level level, BlockPos terminal, Player player) {
        for (Direction.Axis axis : AXES) {
            for (int d : new int[]{TERMINAL_DISTANCE, -TERMINAL_DISTANCE}) {
                BlockPos center = terminal.relative(facing(axis), -d).above(RADIUS);
                if (isWholeRing(level, center, axis)) return tryForm(level, center, axis, player);
            }
        }
        say(level, player, "voidexpeditions.gate.no_ring");
        return false;
    }

    private static boolean tryForm(Level level, BlockPos center, Direction.Axis axis, Player player) {
        ExpeditionTerminalBlockEntity terminal = findTerminal(level, center, axis);
        if (terminal == null) {
            say(level, player, "voidexpeditions.gate.no_terminal_slot");
            return false;
        }
        if (level instanceof ServerLevel sl) form(sl, center, axis, terminal);
        return true;
    }

    private static void say(Level level, Player player, String key) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
        }
    }

    private static void form(ServerLevel level, BlockPos center, Direction.Axis axis, ExpeditionTerminalBlockEntity terminal) {
        terminal.link(center);
        for (int[] f : FRAME) {
            BlockPos p = at(center, axis, f[0], f[1]);
            level.setBlock(p, level.getBlockState(p).setValue(VoidGateRingBlock.FORMED, true), Block.UPDATE_ALL);
        }
        level.scheduleTick(terminal.getBlockPos(), terminal.getBlockState().getBlock(), GateTimeline.OPEN_TICKS);
        level.playSound(null, center, SoundsTC.CRAFTSTART.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
    }

    /** The dialling is over: the horizon fills the ring, or the gate collapses if something was put in its way. */
    static void open(ServerLevel level, ExpeditionTerminalBlockEntity terminal) {
        BlockPos center = terminal.getGateCenter();
        if (center == null) return;
        Direction.Axis axis = axisOf(center, terminal.getBlockPos());
        for (int[] i : INTERIOR) {
            BlockState s = level.getBlockState(at(center, axis, i[0], i[1]));
            if (!s.canBeReplaced() && !s.is(VEBlocks.VOID_HORIZON.get())) {
                collapseFromTerminal(level, center, terminal.getBlockPos());
                return;
            }
        }
        BlockState horizon = VEBlocks.VOID_HORIZON.get().defaultBlockState().setValue(VoidHorizonBlock.AXIS, axis);
        for (int[] i : INTERIOR) {
            level.setBlock(at(center, axis, i[0], i[1]), horizon, Block.UPDATE_ALL);
        }
        level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.7f, 1.4f);
    }

    /** The axis along which the ring stands, from where its terminal is. */
    private static Direction.Axis axisOf(BlockPos center, BlockPos terminal) {
        return terminal.getX() == center.getX() ? Direction.Axis.X : Direction.Axis.Z;
    }

    /** The terminal was taken away: its whole ring goes out, open or still dialling. */
    static void collapseFromTerminal(Level level, BlockPos center, BlockPos terminal) {
        collapse(level, at(center, axisOf(center, terminal), 0, -RADIUS));
    }

    /**
     * A segment, the horizon or the terminal was taken away (for the terminal, {@code from} is the lowest segment):
     * every horizon block and lit segment joined to it goes out, and the terminals linked to it are freed. Lit
     * segments touch each other only at corners, so the search goes through all 26 neighbours.
     */
    public static void collapse(Level level, BlockPos from) {
        if (collapsing || level.isClientSide) return;
        collapsing = true;
        try {
            Set<BlockPos> seen = new HashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>();
            queue.add(from);
            seen.add(from);
            Set<BlockPos> out = new HashSet<>(seen);
            BlockState first = level.getBlockState(from);
            if (first.is(VEBlocks.VOID_GATE_RING.get()) && first.getValue(VoidGateRingBlock.FORMED)) {
                level.setBlock(from, first.setValue(VoidGateRingBlock.FORMED, false), Block.UPDATE_ALL);
            }
            while (!queue.isEmpty()) {
                BlockPos p = queue.poll();
                for (BlockPos n : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                    if (n.distManhattan(from) > 4 * RADIUS || !seen.add(n.immutable())) continue;
                    BlockState s = level.getBlockState(n);
                    if (s.is(VEBlocks.VOID_HORIZON.get())) {
                        level.setBlock(n, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        queue.add(n.immutable());
                        out.add(n.immutable());
                    } else if (s.is(VEBlocks.VOID_GATE_RING.get()) && s.getValue(VoidGateRingBlock.FORMED)) {
                        level.setBlock(n, s.setValue(VoidGateRingBlock.FORMED, false), Block.UPDATE_ALL);
                        queue.add(n.immutable());
                        out.add(n.immutable());
                    }
                }
            }
            int reach = 2 * RADIUS + TERMINAL_DISTANCE;
            for (BlockPos p : BlockPos.betweenClosed(from.offset(-reach, -reach, -reach), from.offset(reach, reach, reach))) {
                if (level.getBlockEntity(p) instanceof ExpeditionTerminalBlockEntity t && t.isLinked() && isPartOf(out, t)) {
                    t.unlink();
                }
            }
            level.playSound(null, from, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0f, 0.6f);
        } finally {
            collapsing = false;
        }
    }

    /** Whether any of these places is a segment of the terminal's gate. */
    private static boolean isPartOf(Set<BlockPos> places, ExpeditionTerminalBlockEntity terminal) {
        BlockPos center = terminal.getGateCenter();
        Direction.Axis axis = axisOf(center, terminal.getBlockPos());
        for (int[] f : FRAME) {
            if (places.contains(at(center, axis, f[0], f[1]))) return true;
        }
        return false;
    }
}
