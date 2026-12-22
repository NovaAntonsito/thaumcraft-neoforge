package voidexpeditions.maze;

import net.minecraft.util.Mth;

/** Hashes and smooth noise by position, so every chunk of a labyrinth agrees with its neighbours. */
final class VoidNoise {
    private VoidNoise() {
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** 0 to 1, the same for the same position and seed. */
    static float hash(int x, int y, int z, long seed) {
        long h = mix(seed + x * 0x9E3779B97F4A7C15L);
        h = mix(h + y * 0xC2B2AE3D27D4EB4FL);
        h = mix(h + z * 0x165667B19E3779F9L);
        return (h >>> 40) / (float) (1 << 24);
    }

    /** Value noise, -1 to 1. */
    static float smooth(double x, double y, double z, long seed) {
        int ix = Mth.floor(x);
        int iy = Mth.floor(y);
        int iz = Mth.floor(z);
        float fx = fade((float) (x - ix));
        float fy = fade((float) (y - iy));
        float fz = fade((float) (z - iz));
        float a = Mth.lerp(fz, layer(ix, iy, iz, fx, fy, seed), layer(ix, iy, iz + 1, fx, fy, seed));
        return a * 2.0f - 1.0f;
    }

    private static float layer(int x, int y, int z, float fx, float fy, long seed) {
        return Mth.lerp(fy, Mth.lerp(fx, hash(x, y, z, seed), hash(x + 1, y, z, seed)),
                Mth.lerp(fx, hash(x, y + 1, z, seed), hash(x + 1, y + 1, z, seed)));
    }

    private static float fade(float t) {
        return t * t * (3.0f - 2.0f * t);
    }
}
