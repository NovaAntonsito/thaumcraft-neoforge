package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The centipede silverfish: open along the back, it walks on human fingers. Its special attack is the tunnel: it digs
 * in, travels as a mound that nothing can hit, stops under the feet of its target, where the ground shakes in a marked
 * circle, and bursts out launching whoever still stands there. Then it digs away and comes up further off.
 */
public class EntityTaintedSilverfish extends EntityTaintedHost {
    public static final int DIG = 2;
    public static final int TUNNEL = 3;
    public static final int BURST = 4;
    public static final int DIG_AWAY = 5;
    public static final int FLEE = 6;
    public static final int EMERGE = 7;

    public static final int DIG_TICKS = 10;
    /** The shaking circle. The first phase of the attack is the dig: the warning that counts comes with the mound. */
    public static final int WARN_TICKS = 28;
    private static final int TUNNEL_MAX = 70;
    private static final int BURST_TICKS = 16;
    private static final int FLEE_TICKS = 40;
    public static final float RADIUS = 1.4f;

    private Vec3 spot = Vec3.ZERO;

    public EntityTaintedSilverfish(EntityType<? extends EntityTaintedSilverfish> type, Level world) {
        super(type, world);
        xpReward = 6;
    }

    /** A silverfish with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 2.0);
    }

    /** Whether it is below the ground now: only the mound shows. */
    public boolean isUnderground() {
        int p = getPhase();
        return p == TUNNEL || p == FLEE || p == WARN || (p == DIG || p == DIG_AWAY) && getPhaseTicks() >= DIG_TICKS - 2;
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d < 144.0 && target.onGround() && Math.abs(target.getY() - getY()) < 3.0 && canDig()
                && getNavigation().createPath(target, 0) != null;
    }

    private boolean canDig() {
        BlockPos below = getOnPos();
        return level().getBlockState(below).isFaceSturdy(level(), below, net.minecraft.core.Direction.UP);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        setPhase(DIG);
        face(target.position());
        playSound(SoundsTC.TAINTED_SILVERFISH_DIG.get(), 1.0f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        LivingEntity target = getTarget();
        switch (phase) {
            case DIG, DIG_AWAY -> {
                stand();
                groundParticles(position(), 4, 0.2, 0.1);
                if (ticks >= DIG_TICKS) {
                    if (phase == DIG) {
                        setPhase(TUNNEL);
                    } else {
                        setPhase(FLEE);
                        Vec3 away = DefaultRandomPos.getPosAway(this, 9, 3, spot);
                        if (away != null) {
                            getNavigation().moveTo(away.x, away.y, away.z, 1.6);
                        }
                    }
                }
            }
            case TUNNEL -> {
                rumble(ticks);
                if (target == null || !target.isAlive() || ticks > TUNNEL_MAX) {
                    comeUp();
                } else if (position().subtract(target.position()).horizontalDistanceSqr() < 1.2 * 1.2 && target.onGround()
                        && Math.abs(target.getY() - getY()) < 1.5) {
                    getNavigation().stop();
                    spot = target.position();
                    setPhase(WARN);
                    mark(PacketFXTelegraph.Shape.CIRCLE, spot, 0.0f, RADIUS, RADIUS, WARN_TICKS);
                    playSound(SoundsTC.TAINTED_SILVERFISH_WARN.get(), 1.5f, 1.0f);
                } else if (ticks % 4 == 1) {
                    getNavigation().moveTo(target, 1.6);
                }
            }
            case WARN -> {
                Vec3 to = spot.subtract(position());
                setDeltaMovement(to.x * 0.3, Math.min(getDeltaMovement().y, 0.0), to.z * 0.3);
                rumble(ticks);
                groundParticles(spot, 3, 0.6, 0.15);
                if (ticks >= WARN_TICKS) {
                    burst();
                }
            }
            case BURST -> {
                if (ticks >= BURST_TICKS && onGround()) {
                    if (canDig()) {
                        setPhase(DIG_AWAY);
                        playSound(SoundsTC.TAINTED_SILVERFISH_DIG.get(), 1.0f, 1.0f);
                    } else {
                        setPhase(IDLE);
                    }
                }
            }
            case FLEE -> {
                rumble(ticks);
                if (ticks >= FLEE_TICKS || ticks > 5 && getNavigation().isDone()) {
                    comeUp();
                }
            }
            default -> {
                stand();
                if (ticks >= DIG_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    private void burst() {
        setPhase(BURST);
        groundParticles(spot, 50, 0.5, 0.4);
        playSound(SoundsTC.TAINTED_SILVERFISH_BURST.get(), 1.2f, 1.0f);
        for (LivingEntity victim : victimsInCircle(spot, RADIUS)) {
            if (strike(victim, 2.0f)) {
                Vec3 out = victim.position().subtract(spot);
                Vec3 push = out.horizontalDistanceSqr() < 0.01 ? getLookAngle() : out.normalize();
                double resist = 1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                victim.setDeltaMovement(push.x * 0.35 * resist, 0.65 * resist, push.z * 0.35 * resist);
                victim.hurtMarked = true;
            }
        }
        setDeltaMovement(0.0, 0.55, 0.0);
    }

    private void comeUp() {
        getNavigation().stop();
        setPhase(EMERGE);
        groundParticles(position(), 14, 0.3, 0.2);
        playSound(SoundsTC.TAINTED_SILVERFISH_DIG.get(), 1.0f, 1.2f);
    }

    private void rumble(int ticks) {
        groundParticles(position(), 2, 0.25, 0.05);
        // The warning has a sound of its own, which already rumbles.
        if (getPhase() != WARN && ticks % 10 == 1) {
            playSound(SoundsTC.TAINTED_SILVERFISH_TUNNEL.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    /** Under the ground nothing reaches it, except what would hurt anything anywhere (/kill, the void). */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isUnderground() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !isUnderground() && super.isPushable();
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {
        if (!isUnderground()) {
            super.doPush(other);
        }
    }

    @Override
    protected int getSpecialCooldown() {
        return 100 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return getPhase() == BURST ? 1.0f : 0.1f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_SILVERFISH_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_SILVERFISH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_SILVERFISH_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!isUnderground()) {
            playSound(SoundEvents.SILVERFISH_STEP, 0.15f, 0.8f);
        }
    }
}
