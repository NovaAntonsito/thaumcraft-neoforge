package voidexpeditions.run;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import thaumcraft.common.entities.monster.boss.EntityTaintacleGiant;
import thaumcraft.common.entities.monster.boss.EntityThaumcraftBoss;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.maze.VoidMazes;
import voidexpeditions.registry.VESounds;

/**
 * Falling off the islands of an expedition: players are back where they last stood, hurt, and bosses back in the middle
 * of their arena, so that neither the run nor its last portal is lost to the void.
 */
@EventBusSubscriber(modid = VoidExpeditions.MODID)
public final class VoidFalls {
    /** Below every island. */
    private static final double DEPTH = 26.0;
    /** Just under the islands: from here down, a fall is into the void. */
    private static final double EDGE = 49.0;
    private static final float DAMAGE = 5.0f;
    /** Further than this from where they last stood, a player is in another labyrinth. */
    private static final double SAME_PLACE = 400.0;
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();
    /** Those on their way down, who have already heard it. */
    private static final Set<UUID> FALLING = new HashSet<>();

    private VoidFalls() {
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !ExpeditionDim.is(p.level()) || !p.isAlive() || p.isSpectator()) return;
        // Until the client has arrived, the player may still be at the height they left from.
        if (p.isChangingDimension()) return;
        if (p.getY() < DEPTH) {
            BlockPos portal = Expeditions.portal(p);
            Vec3 stood = STOOD.get(p.getUUID());
            Vec3 to = stood != null && stood.closerThan(p.position(), SAME_PLACE) ? stood
                    : new Vec3(portal.getX() + 1.5, portal.getY(), portal.getZ() + 1.5);
            p.stopRiding();
            back(p, to);
            FALLING.remove(p.getUUID());
            if (!p.getAbilities().instabuild) p.hurt(p.damageSources().fellOutOfWorld(), DAMAGE);
        } else if (p.getY() < EDGE && p.fallDistance > 2.0f) {
            if (FALLING.add(p.getUUID())) p.playNotifySound(VESounds.FALL.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        } else if (p.onGround()) {
            FALLING.remove(p.getUUID());
            if (p.tickCount % 5 != 0) return;
            BlockPos under = p.getOnPos();
            BlockState state = p.level().getBlockState(under);
            if (state.isCollisionShapeFullBlock(p.level(), under)) STOOD.put(p.getUUID(), Vec3.atBottomCenterOf(under.above()));
        }
    }

    @SubscribeEvent
    static void onEntityTick(EntityTickEvent.Post event) {
        Entity e = event.getEntity();
        if (e.getY() >= DEPTH || !(e instanceof EntityThaumcraftBoss || e instanceof EntityTaintacleGiant)
                || e.level().isClientSide || !ExpeditionDim.is(e.level()) || !e.isAlive()) return;
        BlockPos arena = VoidMazes.arena(e.blockPosition());
        if (arena != null) back(e, Vec3.atBottomCenterOf(arena));
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STOOD.remove(event.getEntity().getUUID());
        FALLING.remove(event.getEntity().getUUID());
    }

    private static void back(Entity e, Vec3 to) {
        e.teleportTo(to.x, to.y, to.z);
        e.setDeltaMovement(Vec3.ZERO);
        e.hurtMarked = true;
        e.resetFallDistance();
        ServerLevel level = (ServerLevel) e.level();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1.0, to.z, 40, 0.3, 0.8, 0.3, 0.1);
        level.playSound(null, to.x, to.y, to.z, VESounds.FALL_RETURN.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
