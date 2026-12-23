package thaumcraft.client.lib;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import thaumcraft.Thaumcraft;

/**
 * The client half of TC4's WorldProviderOuter: no sky and no clouds, fog everywhere, and a fixed dim purple fog
 * (10518688 scaled to 0.15).
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public class OuterLandsEffects extends DimensionSpecialEffects {
    public OuterLandsEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    private static final Vec3 FOG = Vec3.fromRGB24(10518688).scale(0.15);

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return FOG;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return true;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    /** Night vision takes any fog up to full brightness, which made this one glow pink: here it only lightens it a little. */
    @SubscribeEvent
    static void nightVisionFog(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        if (mc.level == null || !(mc.level.effects() instanceof OuterLandsEffects) || camera.getFluidInCamera() != FogType.NONE) return;
        if (!(camera.getEntity() instanceof LivingEntity viewer) || !viewer.hasEffect(MobEffects.NIGHT_VISION)
                || viewer.hasEffect(MobEffects.BLINDNESS) || viewer.hasEffect(MobEffects.DARKNESS)) return;
        float light = 1.0f + GameRenderer.getNightVisionScale(viewer, (float) event.getPartialTick());
        event.setRed((float) FOG.x * light);
        event.setGreen((float) FOG.y * light);
        event.setBlue((float) FOG.z * light);
    }
}
