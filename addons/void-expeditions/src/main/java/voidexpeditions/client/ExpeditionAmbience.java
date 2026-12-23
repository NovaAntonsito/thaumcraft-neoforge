package voidexpeditions.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.maze.VoidStyle;
import voidexpeditions.registry.VEAttachments;
import voidexpeditions.registry.VESounds;
import voidexpeditions.run.ExpeditionDim;
import voidexpeditions.run.RunState;

/** What the void sounds like around the player: a loop for each style of labyrinth, one fading into the next. */
@EventBusSubscriber(modid = VoidExpeditions.MODID, value = Dist.CLIENT)
public final class ExpeditionAmbience {
    private static final float VOLUME = 0.3f;
    private static final float FADE = VOLUME / 60.0f;
    /** How often to try again if the loop is not playing: changing world stops every sound, and it may be muted. */
    private static final int RETRY = 20;
    @Nullable
    private static Loop loop;
    private static int wait;

    private ExpeditionAmbience() {
    }

    /** The style of the labyrinth the player's run is in, or null outside one. */
    @Nullable
    static VoidStyle here() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ExpeditionDim.is(mc.level)) return null;
        RunState run = mc.player.getData(VEAttachments.RUN);
        return run.active ? VoidStyle.at(run.stage, run.length) : null;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (wait > 0) wait--;
        VoidStyle style = here();
        if (style == null) {
            loop = null;
        } else if (loop == null || loop.style != style || wait == 0 && !mc.getSoundManager().isActive(loop)) {
            loop = new Loop(style);
            wait = RETRY;
            mc.getSoundManager().play(loop);
        }
    }

    private static SoundEvent sound(VoidStyle style) {
        return (switch (style) {
            case CRACKS -> VESounds.AMBIENT_CRACKS;
            case LIVING -> VESounds.AMBIENT_LIVING;
            case DRIFTING -> VESounds.AMBIENT_DRIFTING;
        }).get();
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final VoidStyle style;

        Loop(VoidStyle style) {
            super(sound(style), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.style = style;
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
            if (loop == this) {
                volume = Math.min(VOLUME, volume + FADE);
            } else if ((volume -= FADE) <= 0.0f) {
                stop();
            }
        }
    }
}
