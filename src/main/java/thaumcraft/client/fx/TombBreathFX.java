package thaumcraft.client.fx;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The cloud of rotten sand of the tainted husk: square puffs that fly out of its chest and fill the cone. */
public final class TombBreathFX {
    private static final int[] COLORS = { 0xC7A96A, 0xC7A96A, 0x8F7440, 0x7A3F8C, 0x5A2A70 };
    private static final int PER_TICK = 9;
    private static final int LIFE = 14;
    /** What is left of the speed of a puff after each tick: that of the dust particles. */
    private static final float FRICTION = 0.96f;

    private TombBreathFX() {
    }

    /** One tick of breath. */
    public static void blow(LivingEntity from, float length, float farWidth) {
        RandomSource rand = from.getRandom();
        Vec3 dir = Vec3.directionFromRotation(0.0f, from.yBodyRot);
        Vec3 chest = from.position().add(dir.x * 0.4, 1.15, dir.z * 0.4);
        // The speed that takes a puff to the end of the cone within its life.
        float speed = length * (1.0f - FRICTION) / (1.0f - (float) Math.pow(FRICTION, LIFE));
        for (int i = 0; i < PER_TICK; i++) {
            Vector3f color = Vec3.fromRGB24(COLORS[rand.nextInt(COLORS.length)]).toVector3f();
            Particle p = Minecraft.getInstance().particleEngine.createParticle(new DustParticleOptions(color, 2.2f), chest.x + rand.nextGaussian() * 0.12,
                    chest.y + rand.nextGaussian() * 0.25, chest.z + rand.nextGaussian() * 0.12, 0.0, 0.0, 0.0);
            if (p == null) {
                continue;
            }
            float side = Mth.nextFloat(rand, -0.5f, 0.5f) * farWidth / length;
            float up = Mth.nextFloat(rand, -0.2f, 0.14f);
            float v = speed * Mth.nextFloat(rand, 0.65f, 0.95f);
            p.setParticleSpeed((dir.x - dir.z * side) * v, up * v, (dir.z + dir.x * side) * v);
            p.setLifetime(LIFE + rand.nextInt(5));
        }
    }
}
