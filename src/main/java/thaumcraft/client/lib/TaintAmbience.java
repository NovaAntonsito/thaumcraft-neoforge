package thaumcraft.client.lib;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.SoundsTC;

/**
 * What infested land sounds like: a loop for each tier, one fading into the next, a warning on the way in and, now and
 * then, something out there. The heartbeat of tier 3 comes from the heart itself. Not in Thaumcraft.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class TaintAmbience {
    private static final float[] VOLUME = { 0.0f, 0.4f, 0.5f, 0.6f };
    /** Ticks a loop takes to fade in or out. */
    private static final float FADE = 60.0f;
    /** How often to try again if the loop is not playing: changing world stops every sound, and it may be muted. */
    private static final int RETRY = 20;
    /** Ticks outside before coming back in sounds again, for whoever walks along the edge. */
    private static final int ENTER_AGAIN = 600;

    private static int tier;
    private static int outside = ENTER_AGAIN;
    private static int nextOddity;
    private static int wait;
    @Nullable
    private static Loop loop;

    private TaintAmbience() {
    }

    /** From the server: the tier where the player stands, 0 for none. */
    public static void setTier(int t) {
        tier = Math.clamp(t, 0, 3);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            tier = 0;
            outside = ENTER_AGAIN;
            loop = null;
            return;
        }
        if (mc.isPaused()) return;
        if (wait > 0) wait--;
        if (tier == 0) {
            outside++;
            loop = null;
            return;
        }
        RandomSource random = mc.level.random;
        if (outside >= ENTER_AGAIN) {
            mc.getSoundManager().play(new SimpleSoundInstance(SoundsTC.TAINT_ZONE_ENTER.get().getLocation(), SoundSource.AMBIENT, 0.8f, 1.0f,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
            nextOddity = 200;
        }
        outside = 0;
        if (loop == null || loop.tier != tier || wait == 0 && !mc.getSoundManager().isActive(loop)) {
            loop = new Loop(tier);
            wait = RETRY;
            mc.getSoundManager().play(loop);
        }
        if (--nextOddity <= 0) {
            nextOddity = 140 + random.nextInt(420 / tier);
            double a = random.nextDouble() * Math.PI * 2.0;
            double d = 6.0 + random.nextDouble() * 6.0;
            SoundEvent sound = tier > 1 && random.nextBoolean() ? SoundsTC.TAINT_ZONE_MOAN.get() : SoundsTC.TAINT_ZONE_DRIP.get();
            mc.level.playLocalSound(mc.player.getX() + Math.cos(a) * d, mc.player.getY() + random.nextInt(4) - 1, mc.player.getZ() + Math.sin(a) * d,
                    sound, SoundSource.AMBIENT, 1.0f, 0.85f + random.nextFloat() * 0.3f, false);
        }
    }

    private static SoundEvent sound(int tier) {
        return (switch (tier) {
            case 1 -> SoundsTC.TAINT_ZONE1;
            case 2 -> SoundsTC.TAINT_ZONE2;
            default -> SoundsTC.TAINT_ZONE3;
        }).get();
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final int tier;

        Loop(int tier) {
            super(sound(tier), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.tier = tier;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0f;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            float step = VOLUME[tier] / FADE;
            if (loop == this) {
                volume = Math.min(VOLUME[tier], volume + step);
            } else if ((volume -= step) <= 0.0f) {
                stop();
            }
        }
    }
}
