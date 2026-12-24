package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;

/**
 * The hatching husk: the eldritch crab no longer waits inside, it fights from the open chest. Its special attack is the
 * thrown crab: the body arches, the crab shoots down the marked lane on its cord, pins whoever it meets with its claws
 * and bites four times. Hitting the crab while it is out sends it back and leaves the body stunned.
 */
public class EntityTaintedInhabitedZombie extends EntityTaintedThrower {
    public static final int BITE_EVERY = 9;
    public static final int BITE_TICKS = BITE_EVERY * 4 + 5;
    private static final double REACH = 7.0;
    private static final Vec3 SOCKET = new Vec3(0.0, 0.85, 0.0);
    private static final float CRAB_SIZE = 0.8f;

    public EntityTaintedInhabitedZombie(EntityType<? extends EntityTaintedInhabitedZombie> type, Level world) {
        super(type, world);
    }

    /** An inhabited zombie with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 45.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 35.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected Vec3 getSocket() {
        return SOCKET;
    }

    @Override
    protected float getPieceSize() {
        return CRAB_SIZE;
    }

    @Override
    protected double getReach() {
        return REACH;
    }

    @Override
    protected double getArc() {
        return 0.3;
    }

    @Override
    protected double getAimHeight(LivingEntity target) {
        return target.getBbHeight() * 0.55 - CRAB_SIZE / 2.0;
    }

    @Override
    protected boolean isPieceExposed() {
        return true;
    }

    @Override
    protected void tickCling(int ticks, LivingEntity victim) {
        if (ticks >= BITE_TICKS) {
            pullBack(false);
            return;
        }
        hold(victim, false);
        if (ticks % BITE_EVERY == 0) {
            strikeClinging(victim, 0.35f);
            playBite();
        }
    }

    @Override
    protected SoundEvent getWarnSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_WARN.get();
    }

    @Override
    protected SoundEvent getThrowSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_THROW.get();
    }

    @Override
    protected SoundEvent getBiteSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_BITE.get();
    }

    @Override
    protected SoundEvent getReturnSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_RETURN.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_INHABITED_ZOMBIE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ZOMBIE_STEP, 0.15f, 0.8f);
    }
}
