package thaumcraft.common.entities;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How a tear looks right now, kept on the client: the size it shows goes after the real one, so it opens, grows and
 * shrinks smoothly, and it holds the pull of the claws, the flash of the salis mundus, the eye and the blocks that
 * are flying into it.
 */
public final class RiftTearState {
    /** Ticks a block takes to be swallowed. */
    public static final int SWALLOW = 45;
    private static final int MAX_BLOCKS = 40;

    /** A block on its way into the tear, from the place where it was. */
    public static final class Swallowed {
        public final BlockPos from;
        public final BlockState state;
        public final float seed;
        public int age;

        Swallowed(BlockPos from, BlockState state, float seed) {
            this.from = from;
            this.state = state;
            this.seed = seed;
        }
    }

    private float size, sizeO;
    private float tug, tugO;
    private float flash, flashO;
    private float eye, eyeO;
    private int blink;
    public final List<Swallowed> blocks = new ArrayList<>();

    void sizeChanged(int before, int now) {
        if (now > before) {
            tug = 1.0f;
        } else if (now <= before - 10) {
            flash();
        }
    }

    void flash() {
        flash = 1.0f;
    }

    void tick(EntityFluxRift rift) {
        sizeO = size;
        tugO = tug;
        flashO = flash;
        eyeO = eye;
        size += (rift.getRiftSize() - size) * 0.18f;
        tug *= 0.82f;
        flash *= 0.80f;
        RandomSource random = rift.level().random;
        if (blink > 0) {
            --blink;
        } else if (random.nextInt(110) == 0) {
            blink = 4;
        }
        boolean open = rift.isGiant() && !rift.getCollapse() && size > 90.0f && blink == 0 && flash < 0.3f;
        eye = Mth.approach(eye, open ? 1.0f : 0.0f, open ? 0.12f : 0.3f);
        blocks.removeIf(b -> ++b.age >= SWALLOW);
    }

    public void swallow(BlockPos pos, BlockState state, RandomSource random) {
        if (blocks.size() < MAX_BLOCKS) blocks.add(new Swallowed(pos, state, random.nextFloat()));
    }

    public float size(float pt) {
        return Mth.lerp(pt, sizeO, size);
    }

    /** 1 when the claws have just pulled, down to 0. */
    public float tug(float pt) {
        return Mth.lerp(pt, tugO, tug);
    }

    /** 1 when it has just been hurt, down to 0. */
    public float flash(float pt) {
        return Mth.lerp(pt, flashO, flash);
    }

    /** 0 closed to 1 open. */
    public float eye(float pt) {
        return Mth.lerp(pt, eyeO, eye);
    }
}
