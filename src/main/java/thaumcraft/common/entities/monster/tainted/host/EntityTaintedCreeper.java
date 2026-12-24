package thaumcraft.common.entities.monster.tainted.host;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;
import thaumcraft.Config;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.lib.SoundsTC;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * The flower creeper: its head opens in four petals full of teeth. It has no new attack: it explodes like any creeper,
 * but once it opens it does not calm down, the marked circle is as far as the blast hurts, and it leaves taint fibres
 * where the land is already infested. The blast spares tainted mobs and blocks.
 */
public class EntityTaintedCreeper extends EntityTaintedHost {
    /** As long as the fuse of a creeper. */
    public static final int WARN_TICKS = 30;
    public static final float RADIUS = 4.5f;
    private static final float POWER = 3.0f;
    private static final int FIBRES = 14;

    private static final ExplosionDamageCalculator BLAST = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return !(entity instanceof ITaintedMob) && entity.position().distanceTo(explosion.center()) <= RADIUS + entity.getBbWidth() / 2.0
                    && super.shouldDamageEntity(explosion, entity);
        }

        @Override
        public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, float power) {
            return !TaintHelper.isTaint(state) && super.shouldBlockExplode(explosion, level, pos, state, power);
        }
    };

    public EntityTaintedCreeper(EntityType<? extends EntityTaintedCreeper> type, Level world) {
        super(type, world);
        xpReward = 10;
    }

    /** A creeper with half as much health again. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected boolean canUseSpecial(LivingEntity target) {
        return distanceToSqr(target) < 9.0 && getSensing().hasLineOfSight(target);
    }

    @Override
    protected void startSpecial(LivingEntity target) {
        face(target.position());
        mark(PacketFXTelegraph.Shape.CIRCLE, position(), 0.0f, RADIUS, RADIUS, WARN_TICKS);
        playSound(SoundsTC.TAINTED_CREEPER_WARN.get(), 1.5f, 1.0f);
    }

    @Override
    protected void tickSpecial(int phase, int ticks) {
        stand();
        if (ticks >= WARN_TICKS) {
            explode();
        }
    }

    private void explode() {
        dead = true;
        level().explode(this, Explosion.getDefaultDamageSource(level(), this), BLAST, getX(), getY(), getZ(), POWER, false, Level.ExplosionInteraction.MOB);
        if (!Config.WUSS_MODE.get() && EventHooks.canEntityGrief(level(), this)) {
            for (int i = 0; i < FIBRES; i++) {
                TaintHelper.spreadFibres(level(), blockPosition().offset(random.nextInt(7) - 3, random.nextInt(4) - 2, random.nextInt(7) - 3), true);
            }
        }
        triggerOnDeathMobEffects(RemovalReason.KILLED);
        discard();
    }

    /** It only explodes. */
    @Override
    public boolean doHurtTarget(Entity victim) {
        return false;
    }

    @Override
    protected int getSpecialCooldown() {
        return 20;
    }

    @Override
    public int getWarnTicks() {
        return WARN_TICKS;
    }

    @Override
    public float getOpenTarget() {
        return getPhase() == WARN ? 1.0f : 0.0f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundsTC.TAINTED_CREEPER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundsTC.TAINTED_CREEPER_DEATH.get();
    }
}
