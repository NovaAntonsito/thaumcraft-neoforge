package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumcraft.common.lib.SoundsTC;

/**
 * The living crossbow: its ribs have opened into the arms of a bow that shoots a barbed bone. Its special attack is the
 * rib harpoon: it draws, shoots down the marked lane, drags whoever it nails to its chest, grinds them between the ribs
 * three times and throws them away. Enough damage to it while it pulls or grinds makes it let go.
 */
public class EntityTaintedPillager extends EntityTaintedThrower {
    /** After the drag, which is the clinging phase. */
    public static final int GRIND = 6;

    public static final int GRIND_EVERY = 9;
    public static final int GRIND_TICKS = GRIND_EVERY * 3;
    /** The damage that makes it let go. */
    public static final float LET_GO = 6.0f;
    private static final int PULL_TICKS = 30;
    private static final double PULL_SPEED = 0.55;
    /** How close the victim is dragged. */
    private static final double CLOSE = 1.15;
    private static final double REACH = 10.0;
    private static final Vec3 SOCKET = new Vec3(0.0, 1.05, 0.0);

    public EntityTaintedPillager(EntityType<? extends EntityTaintedPillager> type, Level world) {
        super(type, world);
    }

    /** A pillager with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected Vec3 getSocket() {
        return SOCKET;
    }

    @Override
    protected float getPieceSize() {
        return 0.4f;
    }

    @Override
    protected double getReach() {
        return REACH;
    }

    @Override
    protected double getArc() {
        return 0.1;
    }

    @Override
    protected double getAimHeight(LivingEntity target) {
        return target.getBbHeight() * 0.55 - 0.2;
    }

    @Override
    protected boolean isPieceExposed() {
        return getPhase() == THROW;
    }

    @Override
    protected boolean isClinging() {
        return super.isClinging() || getPhase() == GRIND;
    }

    @Override
    protected void tickCling(int ticks, LivingEntity victim) {
        if (getSuffered() >= LET_GO) {
            pullBack(true);
            return;
        }
        hold(victim, false);
        Vec3 out = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        double distance = out.length();
        out = distance < 0.01 ? Vec3.directionFromRotation(0.0f, getYRot()) : out.scale(1.0 / distance);
        if (getPhase() == CLING) {
            if (distance <= CLOSE + 0.25) {
                setPhase(GRIND);
                victim.setDeltaMovement(0.0, Math.min(0.0, victim.getDeltaMovement().y), 0.0);
                victim.hurtMarked = true;
            } else if (ticks >= PULL_TICKS) {
                pullBack(false);
            } else {
                // Low steps do not stop it.
                double up = victim.horizontalCollision ? 0.35 : victim.getDeltaMovement().y;
                double speed = Math.min(PULL_SPEED, distance - CLOSE);
                victim.setDeltaMovement(-out.x * speed, up, -out.z * speed);
                victim.hurtMarked = true;
                victim.fallDistance = 0.0f;
            }
            return;
        }
        if (ticks >= GRIND_TICKS) {
            pullBack(false);
            shove(victim, out, 1.0);
        } else if (ticks % GRIND_EVERY == 1) {
            strikeClinging(victim, 0.4f);
            playSound(SoundsTC.TAINTED_PILLAGER_GRIND.get(), 1.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    @Override
    protected SoundEvent getWarnSound() {
        return SoundsTC.TAINTED_PILLAGER_WARN.get();
    }

    @Override
    protected SoundEvent getThrowSound() {
        return SoundsTC.TAINTED_PILLAGER_SHOOT.get();
    }

    @Override
    protected SoundEvent getBiteSound() {
        return SoundsTC.TAINTED_PILLAGER_HIT.get();
    }

    @Override
    protected SoundEvent getReturnSound() {
        return SoundsTC.TAINTED_PILLAGER_RETURN.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundsTC.TAINTED_PILLAGER_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_PILLAGER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_PILLAGER_DEATH.get();
    }
}
