package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumcraft.common.entities.projectile.EntityCrabSpore;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The eldritch crab with a broken shell: it lifts like a lid, and something lives inside. Its special attack is the spore
 * mortar: it digs its legs in, raises the shell and fires a volley of spores. Each marks its own circle, on the place where
 * the target stands at that moment, so that the way out is to keep moving.
 */
public class EntityTaintedEldritchCrab extends EntityTaintedHost {
    public static final int VOLLEY = 2;
    public static final int CLOSE = 3;

    public static final int WARN_TICKS = 26;
    public static final int SPORES = 5;
    public static final int SHOOT_EVERY = 8;
    private static final int CLOSE_TICKS = 24;

    public EntityTaintedEldritchCrab(EntityType<? extends EntityTaintedEldritchCrab> type, Level world) {
        super(type, world);
        xpReward = 15;
    }

    /** An eldritch crab with twice the health, and a shell that does not come off. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 5.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45f));
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        double d = distanceToSqr(target);
        return onGround() && d > 9.0 && d < 324.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        playSound(SoundsTC.TAINTED_ELDRITCH_CRAB_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        LivingEntity target = getTarget();
        if (phase != CLOSE && target != null) {
            face(target.position());
        }
        switch (phase) {
            case WARN -> {
                if (ticks >= WARN_TICKS) {
                    setPhase(VOLLEY);
                    shoot(target);
                }
            }
            case VOLLEY -> {
                if (ticks >= SHOOT_EVERY * SPORES) {
                    setPhase(CLOSE);
                } else if (ticks % SHOOT_EVERY == 0) {
                    shoot(target);
                }
            }
            default -> {
                if (ticks >= CLOSE_TICKS) {
                    setPhase(IDLE);
                }
            }
        }
    }

    /** One spore, to where the target is now. */
    private void shoot(@Nullable LivingEntity target) {
        if (target == null || !canHit(target) || distanceToSqr(target) > 576.0) {
            return;
        }
        // On a jump, the floor under it.
        Vec3 to = reach(target.position().add(0.0, 0.1, 0.0), target.position().add(0.0, -4.0, 0.0));
        Vec3 from = position().add(0.0, getBbHeight() + 0.2, 0.0);
        level().addFreshEntity(EntityCrabSpore.shoot(this, from, to, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f));
        mark(PacketFXTelegraph.Shape.CIRCLE, to, 0.0f, EntityCrabSpore.RADIUS, EntityCrabSpore.RADIUS, EntityCrabSpore.FLIGHT);
        playSound(SoundsTC.TAINTED_ELDRITCH_CRAB_SHOOT.get(), 1.2f, 0.9f + random.nextFloat() * 0.2f);
    }


    @Override
    protected int getSpecialCooldown() {
        return 150 + random.nextInt(60);
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return switch (getPhase()) {
            case WARN, VOLLEY -> 1.0f;
            default -> 0.0f;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_ELDRITCH_CRAB_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_ELDRITCH_CRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_ELDRITCH_CRAB_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.15f, 0.8f);
    }
}
