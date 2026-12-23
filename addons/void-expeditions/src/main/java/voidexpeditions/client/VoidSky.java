package voidexpeditions.client;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import voidexpeditions.VoidExpeditions;
import voidexpeditions.maze.VoidStyle;
import voidexpeditions.registry.VEAttachments;
import voidexpeditions.run.ExpeditionDim;
import voidexpeditions.run.RunState;

/**
 * The void seen from the drifting islands: clouds and stars all around, below too, and the fog further away than in the
 * closed labyrinths, which keep the dimension's own.
 */
@EventBusSubscriber(modid = VoidExpeditions.MODID, value = Dist.CLIENT)
public final class VoidSky {
    private static final float SIZE = 50.0f;
    @Nullable
    private static ShaderInstance shader;

    private VoidSky() {
    }

    @EventBusSubscriber(modid = VoidExpeditions.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void register(RegisterShadersEvent event) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), VoidExpeditions.id("void_sky"), DefaultVertexFormat.POSITION),
                        s -> shader = s);
            } catch (Exception e) {
                VoidExpeditions.LOGGER.error("Void Expeditions: could not load the sky shader", e);
                shader = null;
            }
        }
    }

    private static boolean adrift() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ExpeditionDim.is(mc.level)) return false;
        RunState run = mc.player.getData(VEAttachments.RUN);
        return run.active && VoidStyle.at(run.stage, run.length) == VoidStyle.DRIFTING;
    }

    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shader == null || !adrift()) return;
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        Matrix4f view = event.getModelViewMatrix();
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                corner(b, axis, side, -1, -1);
                corner(b, axis, side, 1, -1);
                corner(b, axis, side, 1, 1);
                corner(b, axis, side, -1, 1);
            }
        }
        // The corners stay in the world's directions, which the shader draws by; the turn of the camera goes in the matrix.
        RenderSystem.getModelViewStack().pushMatrix().set(view);
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
    }

    private static void corner(BufferBuilder b, int axis, int side, int u, int v) {
        float s = side * SIZE;
        float p = u * SIZE;
        float q = v * SIZE;
        if (axis == 0) b.addVertex(s, p, q);
        else if (axis == 1) b.addVertex(p, s, q);
        else b.addVertex(p, q, s);
    }

    @SubscribeEvent
    static void onFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.NONE || !adrift()) return;
        float far = Math.min(Minecraft.getInstance().gameRenderer.getRenderDistance(), 160.0f);
        event.setNearPlaneDistance(far * 0.35f);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }
}
