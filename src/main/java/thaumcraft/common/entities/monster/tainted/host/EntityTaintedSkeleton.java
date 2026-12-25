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
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The spider-headed skeleton: its skull has grown legs and hangs from the neck by a tendon. Its special attack is the
 * leaping head: the skull rises chattering, leaps along the marked lane at the height of the face, clings to whoever it
 * meets, bites four times and is pulled back. Ducking lets it pass over, and hitting the skull while it is off the body
 * sends it back and leaves the body stunned.
 */
public class EntityTaintedSkeleton extends EntityTaintedThrower {
    public static final int BITE_EVERY = 8;
    public static final int BITE_TICKS = BITE_EVERY * 4;
    private static final double REACH = 8.0;
    private static final Vec3 SOCKET = new Vec3(0.0, 1.5, 0.0);
    private static final float HEAD_SIZE = 0.6f;

    public EntityTaintedSkeleton(EntityType<? extends EntityTaintedSkeleton> type, Level world) {
        super(type, world);
    }

    /** A skeleton with a quarter more health. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 25.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    @Override
    protected Vec3 getSocket() {
        return SOCKET;
    }

    @Override
    protected float getPieceSize() {
        return HEAD_SIZE;
    }

    @Override
    protected double getReach() {
        return REACH;
    }

    @Override
    protected double getArc() {
        return 0.35;
    }

    @Override
    protected double getAimHeight(LivingEntity target) {
        return target.getEyeHeight() - HEAD_SIZE / 2.0;
    }

    @Override
    protected boolean isPieceExposed() {
        return true;
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        super.startSpecial(target);
        mark(PacketFXTelegraph.Shape.CIRCLE, target.position(), 0.0f, 0.9f, 0.9f, WARN_TICKS + THROW_TICKS);
    }

    @Override
    protected void tickCling(int ticks, LivingEntity victim) {
        if (ticks >= BITE_TICKS) {
            pullBack(false);
        } else if (ticks % BITE_EVERY == 0) {
            strikeClinging(victim, 0.6f);
            playBite();
        }
    }

    @Override
    protected SoundEvent getWarnSound() {
        return SoundsTC.TAINTED_SKELETON_WARN.get();
    }

    @Override
    protected SoundEvent getThrowSound() {
        return SoundsTC.TAINTED_SKELETON_LEAP.get();
    }

    @Override
    protected SoundEvent getBiteSound() {
        return SoundsTC.TAINTED_SKELETON_BITE.get();
    }

    @Override
    protected SoundEvent getReturnSound() {
        return SoundsTC.TAINTED_SKELETON_RETURN.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_SKELETON_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_SKELETON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_SKELETON_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SKELETON_STEP, 0.15f, 0.8f);
    }
}
