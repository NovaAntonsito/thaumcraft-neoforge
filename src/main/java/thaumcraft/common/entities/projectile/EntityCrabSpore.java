package thaumcraft.common.entities.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEldritchCrab;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.registry.TCEntities;
import thaumcraft.common.registry.TCMobEffects;
import thaumcraft.common.taint.TaintColony;

/**
 * A spore fired by the tainted eldritch crab. It goes over everybody and bursts on the ground, in the circle the crab
 * marked, and leaves a puddle that infects for a while. It does not change the land. Not in Thaumcraft.
 */
public class EntityCrabSpore extends EntityTaintSpore {
    /** From the shot to the burst. */
    public static final int FLIGHT = 24;
    public static final float RADIUS = 1.5f;
    public static final int PUDDLE_TICKS = 60;

    private float damage;

    public EntityCrabSpore(EntityType<? extends EntityCrabSpore> type, Level world) {
        super(type, world);
    }

    public static EntityCrabSpore shoot(EntityTaintedEldritchCrab crab, Vec3 from, Vec3 to, float damage) {
        EntityCrabSpore e = new EntityCrabSpore(TCEntities.CRAB_SPORE.get(), crab.level());
        e.setOwner(crab);
        e.damage = damage;
        e.launch(from, to, FLIGHT);
        return e;
    }

    /** Only the ground stops it: whoever is out of the circle is safe. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return false;
    }

    @Override
    protected void burst(ServerLevel world, Vec3 at) {
        discard();
        world.playSound(null, BlockPos.containing(at), SoundsTC.TAINT_SPORE_BURST.get(), SoundSource.HOSTILE, 1.3f, 1.1f + random.nextFloat() * 0.2f);
        world.sendParticles(TRAIL, at.x, at.y + 0.3, at.z, 20, 0.7, 0.2, 0.7, 0.0);
        LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        for (LivingEntity e : world.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS + 1.0, 1.5, RADIUS + 1.0),
                e -> !TaintColony.isTainted(e) && e.position().subtract(at).horizontalDistanceSqr() <= Mth.square(RADIUS + e.getBbWidth() / 2.0))) {
            // Each spore of a volley counts, past the vanilla half second.
            e.invulnerableTime = 0;
            // It comes from above: no push, which would throw the victim out of the next circles.
            Vec3 motion = e.getDeltaMovement();
            boolean marked = e.hurtMarked;
            e.hurt(damageSources().mobProjectile(this, owner), damage);
            e.setDeltaMovement(motion);
            e.hurtMarked = marked;
        }
        AreaEffectCloud puddle = new AreaEffectCloud(world, at.x, at.y, at.z);
        puddle.setOwner(owner);
        puddle.setRadius(RADIUS);
        puddle.setRadiusPerTick(-RADIUS * 0.6f / PUDDLE_TICKS);
        puddle.setWaitTime(5);
        puddle.setDuration(PUDDLE_TICKS);
        puddle.setParticle(TRAIL);
        puddle.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 60, 0));
        world.addFreshEntity(puddle);
    }
}
