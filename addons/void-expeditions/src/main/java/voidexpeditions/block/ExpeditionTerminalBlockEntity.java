package voidexpeditions.block;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import voidexpeditions.registry.VEBlockEntities;
import voidexpeditions.run.Difficulty;
import voidexpeditions.run.RunLength;

/**
 * The dialing device of a void gate: the settings of the next expedition through it, and the middle of the gate it is
 * linked to once formed (see {@link GateStructure}).
 */
public class ExpeditionTerminalBlockEntity extends BlockEntity {
    /** The gate's dust: grey with a touch of violet, as its energy. */
    public static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.63f, 0.58f, 0.72f), 1.0f);
    /** For gates from before their forming was timed: long over. */
    private static final long LONG_AGO = -100000;

    private Difficulty difficulty = Difficulty.RESTLESS;
    private int length = RunLength.OPTIONS[0];
    @Nullable
    private BlockPos gateCenter;
    /** The game time at which the gate began to form. */
    private long formedAt = LONG_AGO;

    public ExpeditionTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(VEBlockEntities.TERMINAL.get(), pos, state);
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getLength() {
        return length;
    }

    public boolean isLinked() {
        return gateCenter != null;
    }

    @Nullable
    public BlockPos getGateCenter() {
        return gateCenter;
    }

    public void link(BlockPos center) {
        gateCenter = center.immutable();
        formedAt = level == null ? LONG_AGO : level.getGameTime();
        changed();
    }

    public void unlink() {
        gateCenter = null;
        changed();
    }

    /** Seconds since the gate began to form, see {@link GateTimeline}. */
    public float getSecondsFormed(float partialTick) {
        long age = level == null ? -LONG_AGO : Math.min(level.getGameTime() - formedAt, -LONG_AGO);
        return Math.max(0, age + partialTick) / 20.0f;
    }

    /** The sounds and dust of the forming. */
    static void clientTick(Level level, BlockPos pos, BlockState state, ExpeditionTerminalBlockEntity terminal) {
        BlockPos center = terminal.gateCenter;
        if (center == null) return;
        float t = terminal.getSecondsFormed(0);
        if (t > GateTimeline.END) return;
        float last = t - 0.05f;
        double x = center.getX() + 0.5, y = center.getY() + 0.5, z = center.getZ() + 0.5;
        for (int i = 0; i < GateTimeline.LOCKS; i++) {
            float lock = GateTimeline.lock(i);
            if (last < lock && t >= lock) {
                level.playLocalSound(x, y, z, SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 1.6f, 0.5f + i * 0.04f, false);
                level.playLocalSound(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4f, 0.5f + i * 0.08f, false);
            }
        }
        // Dust drawn into the ring while the blocks change.
        if (t > GateTimeline.FORM - 0.2f && t < GateTimeline.FORM + 1) {
            RandomSource random = level.random;
            boolean alongX = pos.getX() == center.getX();
            for (int i = 0; i < 8; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 1.5;
                double u = Math.cos(a) * r, out = (random.nextDouble() - 0.5) * 1.5;
                level.addParticle(DUST, x + (alongX ? u : out), y + Math.sin(a) * r, z + (alongX ? out : u), 0, 0, 0);
            }
        }
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public void configure(Difficulty difficulty, int length) {
        this.difficulty = difficulty;
        this.length = RunLength.clamp(length);
        changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Difficulty", difficulty.ordinal());
        tag.putInt("Length", length);
        if (gateCenter != null) {
            tag.putLong("Gate", gateCenter.asLong());
            tag.putLong("FormedAt", formedAt);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        difficulty = Difficulty.byIndex(tag.getInt("Difficulty"));
        length = RunLength.clamp(tag.getInt("Length"));
        gateCenter = tag.contains("Gate") ? BlockPos.of(tag.getLong("Gate")) : null;
        formedAt = tag.contains("FormedAt") ? tag.getLong("FormedAt") : LONG_AGO;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
