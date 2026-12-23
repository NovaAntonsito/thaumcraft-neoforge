package thaumcraft.client.fx;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.network.fx.PacketFXTelegraph;

/**
 * Draws the marks of {@link PacketFXTelegraph}. A mark is a grid of flat pixels, an eighth of a block each, laid on
 * whatever floor is under them: the border shows at once with short fibres standing on it, the inside fills from the
 * mob outwards (from the center in a circle), and everything turns white just before the blow.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class TelegraphRenderer {
    private static final float CELL = 0.125f;
    private static final int FLASH = 4;
    private static final List<Mark> MARKS = new ArrayList<>();

    /** order: when the pixel lights up, 0 to 1. shade: its own brightness, so the mark is not a flat color. */
    private record Pixel(float x, float y, float z, boolean border, float order, float shade) {
    }

    private static final class Mark {
        final ClientLevel level;
        final int owner;
        final int ticks;
        final Vec3 origin;
        final List<Pixel> pixels = new ArrayList<>();
        int age;

        Mark(ClientLevel level, PacketFXTelegraph m) {
            this.level = level;
            owner = m.owner();
            ticks = Math.max(1, m.ticks());
            origin = new Vec3(m.x(), m.y(), m.z());
            boolean lane = m.shape() == PacketFXTelegraph.Shape.LANE;
            float half = m.width() / 2.0f;
            float dx = -Mth.sin(m.yaw() * Mth.DEG_TO_RAD);
            float dz = Mth.cos(m.yaw() * Mth.DEG_TO_RAD);
            // The pixels follow the block grid, like everything else on the floor.
            float reach = lane ? m.length() + half : m.length();
            int x0 = Mth.floor((m.x() - reach) / CELL);
            int x1 = Mth.ceil((m.x() + reach) / CELL);
            int z0 = Mth.floor((m.z() - reach) / CELL);
            int z1 = Mth.ceil((m.z() + reach) / CELL);
            for (int i = x0; i <= x1; i++) {
                for (int j = z0; j <= z1; j++) {
                    float x = (float) ((i + 0.5) * CELL - m.x());
                    float z = (float) ((j + 0.5) * CELL - m.z());
                    float edge;
                    float order;
                    if (lane) {
                        float along = x * dx + z * dz;
                        float across = Math.abs(x * dz - z * dx);
                        edge = Math.min(Math.min(along, m.length() - along), half - across);
                        order = along / m.length();
                    } else if (m.shape() == PacketFXTelegraph.Shape.CONE) {
                        float along = x * dx + z * dz;
                        float across = Math.abs(x * dz - z * dx);
                        float r = Mth.sqrt(x * x + z * z);
                        edge = Math.min(Math.min(along, m.length() - r), PacketFXTelegraph.coneHalfWidth(along, m.length(), m.width()) - across);
                        order = r / m.length();
                    } else {
                        float r = Mth.sqrt(x * x + z * z);
                        edge = m.length() - r;
                        order = r / m.length();
                    }
                    if (edge < 0.0f) {
                        continue;
                    }
                    boolean border = edge < CELL * 1.3f;
                    float noise = noise(i, j);
                    if (!border && noise < 0.35f) {
                        continue;
                    }
                    Float y = floor(level, (i + 0.5) * CELL, m.y(), (j + 0.5) * CELL);
                    if (y != null) {
                        pixels.add(new Pixel(x - CELL / 2.0f, y - (float) m.y(), z - CELL / 2.0f, border, order, noise(j, i + 7)));
                    }
                }
            }
        }

        boolean gone() {
            Entity e = level.getEntity(owner);
            return age > ticks || e == null || e instanceof LivingEntity living && living.isDeadOrDying();
        }
    }

    private TelegraphRenderer() {
    }

    public static void add(PacketFXTelegraph message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            MARKS.add(new Mark(level, message));
        }
    }

    private static float noise(int i, int j) {
        int h = i * 374761393 + j * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFF) / 255.0f;
    }

    /** The top of the floor under a point, from a block and a half above it to a block and a half below. */
    private static Float floor(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int by = Mth.floor(y + 1.0); by >= Mth.floor(y - 1.5); by--) {
            pos.set(Mth.floor(x), by, Mth.floor(z));
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = by + shape.max(Direction.Axis.Y);
                return top > y + 1.5 ? null : (float) top + 0.02f;
            }
        }
        return null;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || MARKS.isEmpty()) {
            return;
        }
        MARKS.removeIf(m -> m.level != mc.level);
        for (Mark m : MARKS) {
            m.age++;
        }
        MARKS.removeIf(Mark::gone);
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MARKS.isEmpty()) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        PoseStack pose = event.getPoseStack();
        for (Mark m : MARKS) {
            pose.pushPose();
            pose.translate(m.origin.x - cam.x, m.origin.y - cam.y, m.origin.z - cam.z);
            draw(m, m.age + partial, pose.last(), buffer);
            pose.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void draw(Mark m, float age, PoseStack.Pose pose, VertexConsumer buffer) {
        float progress = Mth.clamp(age / m.ticks, 0.0f, 1.0f);
        boolean flash = age >= m.ticks - FLASH;
        float in = Mth.clamp(age / 4.0f, 0.0f, 1.0f);
        for (Pixel p : m.pixels) {
            if (!p.border && p.order > progress) {
                continue;
            }
            float s = 0.75f + 0.25f * p.shade;
            int r = flash ? 255 : (int) (255 * s);
            int g = flash ? 235 : (int) (70 * s);
            int b = flash ? 255 : (int) (215 * s);
            int a = (int) ((p.border ? 230 : 150) * in);
            float x1 = p.x + CELL;
            float z1 = p.z + CELL;
            quad(buffer, pose, p.x, p.y, p.z, p.x, p.y, z1, x1, p.y, z1, x1, p.y, p.z, r, g, b, a);
            // One pixel of the border in three grows a fibre that sways a little.
            if (p.border && p.shade > 0.66f) {
                float h = p.y + in * (0.1f + 0.45f * (p.shade - 0.66f) + 0.04f * Mth.sin(age * 0.4f + p.shade * 40.0f));
                float mx = p.x + CELL / 2.0f;
                float mz = p.z + CELL / 2.0f;
                quad(buffer, pose, p.x, p.y, mz, x1, p.y, mz, x1, h, mz, p.x, h, mz, r, g, b, a);
                quad(buffer, pose, mx, p.y, p.z, mx, p.y, z1, mx, h, z1, mx, h, p.z, r, g, b, a);
            }
        }
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float x2,
            float y2, float z2, float x3, float y3, float z3, int r, int g, int b, int a) {
        buffer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a);
        buffer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        buffer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        buffer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
    }
}
