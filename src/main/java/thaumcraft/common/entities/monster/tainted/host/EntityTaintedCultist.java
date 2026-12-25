package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import thaumcraft.Config;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;
import thaumcraft.common.registry.TCMobEffects;

/**
 * The devout crimson cultist: there is no face left under the hood, only a throat with teeth, and an eye has opened in the
 * chest. Its special attack is the crimson gaze: it floats with its arms spread while the eye lights up, and a beam goes
 * down the marked line. It burns and infects whoever stays in it. Blocks stop it.
 */
public class EntityTaintedCultist extends EntityTaintedHost {
    public static final int BEAM = 2;
    public static final int FADE = 3;

    public static final int WARN_TICKS = 30;
    public static final int BEAM_TICKS = 26;
    /** Ticks between two burns; the first comes at once. */
    public static final int BURN_EVERY = 7;
    private static final int FADE_TICKS = 25;
    public static final float WIDTH = 1.0f;
    private static final double REACH = 15.0;
    /** Where the eye is, floating. */
    public static final double EYE = 1.35;

    private Vec3 dir = Vec3.ZERO;

    public EntityTaintedCultist(EntityType<? extends EntityTaintedCultist> type, Level world) {
        super(type, world);
        xpReward = 20;
    }

    /** A crimson knight with twice the health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.FOLLOW_RANGE, 35.0);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 6.0 && d < 169.0 && Math.abs(target.getY() - getY()) < 2.5 && getSensing().hasLineOfSight(target);
    }

    private Vec3 eye() {
        return position().add(0.0, EYE, 0.0);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        dir = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(eye()).normalize();
        face(target.position());
        Vec3 end = look();
        mark(PacketFXTelegraph.Shape.LANE, position(), getYRot(), (float) end.subtract(eye()).horizontalDistance(), WIDTH, WARN_TICKS);
        playSound(SoundsTC.TAINTED_CULTIST_WARN.get(), 1.5f, 1.0f);
    }

    /** Where the gaze ends now, which both sides get to know. */
    private Vec3 look() {
        Vec3 end = reach(eye(), eye().add(dir.scale(REACH)));
        setAim(end.subtract(position()));
        return end;
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(BEAM);
                    playSound(SoundsTC.TAINTED_CULTIST_BEAM.get(), 1.5f, 1.0f);
                    burn();
                }
            }
            case BEAM -> {
                if (ticks >= BEAM_TICKS) {
                    infect(look());
                    setPhase(FADE);
                } else if (ticks % BURN_EVERY == 0) {
                    burn();
                }
            }
            default -> {
                if (ticks >= FADE_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void burn() {
        Vec3 from = eye();
        Vec3 end = look();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0), this::canHit)) {
            AABB body = e.getBoundingBox().inflate(WIDTH / 2.0, 0.2, WIDTH / 2.0);
            if ((body.contains(from) || body.clip(from, end).isPresent()) && strikeClinging(e, 0.4f)) {
                e.igniteForSeconds(2.0f);
                e.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 80, 0), this);
            }
        }
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WITCH, end.x, end.y, end.z, 8, 0.2, 0.2, 0.2, 0.0);
        }
    }

    /** Where the beam ends it leaves taint fibres, if the land lets them. */
    private void infect(Vec3 end) {
        if (Config.WUSS_MODE.get() || !EventHooks.canEntityGrief(level(), this)) {
            return;
        }
        BlockPos at = BlockPos.containing(end.subtract(dir.scale(0.1)));
        for (int i = 0; i < 5; i++) {
            TaintHelper.spreadFibres(level(), at.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1), true);
        }
    }

    /** The beam is drawn along with the body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getPhase() == IDLE ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(16.0);
    }

    @Override
    protected int getSpecialCooldown() {
        return 120 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN -> 0.8f;
            case BEAM -> 1.0f;
            case FADE -> 0.3f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_CULTIST_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_CULTIST_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_CULTIST_DEATH.get();
    }
}
