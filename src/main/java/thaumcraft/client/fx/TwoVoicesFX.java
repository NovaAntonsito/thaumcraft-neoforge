package thaumcraft.client.fx;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The waves of the scream of the two-faced villager: rings that leave each face in turn and widen as they go. */
public final class TwoVoicesFX {
    private static final int RIGHT = 0xD77BFF;
    private static final int LEFT = 0xFF7AB8;
    private static final int POINTS = 18;
    private static final int LIFE = 12;
    private static final float FRICTION = 0.96f;

    private TwoVoicesFX() {
    }

    public static void ring(LivingEntity from, float length, float farWidth, boolean right) {
        Vec3 dir = Vec3.directionFromRotation(0.0f, from.yBodyRot);
        Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
        Vec3 mouth = from.position().add(dir.scale(0.5)).add(side.scale(right ? 0.3 : -0.3)).add(0.0, 1.7, 0.0);
        Vector3f color = Vec3.fromRGB24(right ? RIGHT : LEFT).toVector3f();
        // The speed that takes a wave to the end of the cone within its life.
        double speed = length * (1.0f - FRICTION) / (1.0f - (float) Math.pow(FRICTION, LIFE));
        double widen = speed * farWidth / 2.0 / length;
        for (int i = 0; i < POINTS; i++) {
            float a = i * Mth.TWO_PI / POINTS;
            Vec3 out = side.scale(Mth.cos(a)).add(0.0, Mth.sin(a) * 0.6, 0.0);
            Vec3 at = mouth.add(out.scale(0.3));
            Particle p = Minecraft.getInstance().particleEngine.createParticle(new DustParticleOptions(color, 1.6f), at.x, at.y, at.z, 0.0, 0.0, 0.0);
            if (p != null) {
                Vec3 v = dir.scale(speed).add(out.scale(widen));
                p.setParticleSpeed(v.x, v.y - 0.02, v.z);
                p.setLifetime(LIFE);
            }
        }
    }
}
