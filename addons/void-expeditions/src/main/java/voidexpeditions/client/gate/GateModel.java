package voidexpeditions.client.gate;

import java.util.EnumMap;
import java.util.Map;

import org.joml.Matrix4f;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import voidexpeditions.VoidExpeditions;

/**
 * The shapes of a formed gate: sixteen broken pieces of ancient stone held in a circle by the void between them, an
 * inner ring of glyphs that turns, and the terminal with a key for every glyph. Sizes are in blocks, the ring stands
 * in the xy plane around its middle, and the terminal stands on y = 0 with its dial leaning towards +z.
 */
final class GateModel {
    /** What a mesh is made of. The stones are lit by the world, energy and glyphs glow. */
    enum Material {
        STONE, STONE_DARK, STONE_BAND, STONE_SWIRL, OBSIDIAN, ENERGY, GLYPHS;

        final ResourceLocation texture = VoidExpeditions.id("textures/gate/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
    }

    static final class Part {
        final Map<Material, GateMesh> meshes = new EnumMap<>(Material.class);

        GateMesh of(Material material) {
            return meshes.computeIfAbsent(material, m -> new GateMesh());
        }
    }

    static final int SEGMENTS = 16;
    private static final float HALF = Mth.PI / SEGMENTS;

    /** The stones, in order around the circle from the lowest one. */
    static final Part[] PIECES = new Part[SEGMENTS];
    /** The turning glyph ring, in the same order. */
    static final Part[] TRACK = new Part[SEGMENTS];
    static final Part TERMINAL = new Part();
    /** The sixteen keys' glyphs on the terminal's dial, and its crystal and loose stones, which move on their own. */
    static final GateMesh[] KEYS = new GateMesh[SEGMENTS];
    static final Part DIAL = new Part();
    static final GateMesh CRYSTAL = new GateMesh().crystal(new Matrix4f(), 0.17f, 0.25f);
    static final Part[] LOOSE = new Part[7];
    /** Where each loose stone circles the terminal: angle, distance, height. */
    static final float[][] LOOSE_PLACE = new float[LOOSE.length][];

    static {
        for (int i = 0; i < SEGMENTS; i++) {
            PIECES[i] = piece(i);
            TRACK[i] = track(i);
        }
        terminal();
    }

    private GateModel() {
    }

    /** The angle of a segment's middle, from +x. */
    static float angle(int segment) {
        return (-90 + 22.5f * segment) * Mth.DEG_TO_RAD;
    }

    /** A fixed sequence, so that the ruin is broken the same way in every world. */
    private static final class Rolls {
        private long seed;

        Rolls(long seed) {
            this.seed = seed;
        }

        float next() {
            seed = seed * 16807 % 2147483647;
            return (float) (seed / 2147483647.0);
        }

        float centered() {
            return next() - 0.5f;
        }
    }

    private static Part piece(int i) {
        Part part = new Part();
        Rolls r = new Rolls(100 + i * 37L);
        float a = angle(i), a0 = a - HALF, a1 = a + HALF, cos = Mth.cos(a), sin = Mth.sin(a);
        float shift = 0.1f * r.centered(), gap0 = 0.03f + 0.05f * r.next(), gap1 = 0.03f + 0.05f * r.next();
        float depth = 0.36f + 0.1f * r.next();
        Matrix4f at = new Matrix4f().translate(shift * cos, shift * sin, 0.1f * r.centered())
                .rotateX(0.1f * r.centered()).rotateY(0.1f * r.centered());
        Material outer = i % 3 == 1 ? Material.STONE_SWIRL : i % 3 == 2 ? Material.STONE : Material.STONE_DARK;
        part.of(outer).arc(at, 2.92f, 3.52f + 0.12f * r.next(), a0 + gap0, a1 - gap1, -depth, depth, 4);
        part.of(i % 2 == 1 ? Material.STONE_DARK : Material.STONE)
                .arc(at, 2.92f, 3.3f, a0 + gap0 * 2.4f, a1 - gap1 * 2.4f, -depth - 0.05f, depth + 0.05f, 3);
        // A vein of energy on both faces, broken in five.
        for (int face = 1; face >= -1; face -= 2) {
            float from = 2.95f, b = a + 0.1f * r.centered();
            for (int q = 0; q < 5; q++) {
                float to = b + 0.075f * r.centered(), middle = (b + to) / 2;
                float z = face * (depth + (from < 3.27f ? 0.056f : 0.006f));
                part.of(Material.ENERGY).box(new Matrix4f(at)
                        .translate((from + 0.05f) * Mth.cos(middle), (from + 0.05f) * Mth.sin(middle), z)
                        .rotateZ(middle - Mth.HALF_PI + r.centered() * 1.3f), 0.045f, 0.14f, 0.03f);
                from += 0.115f;
                b = to;
            }
        }
        // The energy in the joint with the next piece.
        part.of(Material.ENERGY).arc(new Matrix4f(), 2.99f, 3.36f, a1 - gap1 - 0.02f, a1 + 0.06f, -0.22f, 0.22f, 1);
        // Splinters floating off the ring, none of them in the ground.
        if (i % 2 == 0) {
            for (int q = 0; q < 3; q++) {
                float out = 3.72f + 0.42f * r.next(), b = a + 0.32f * r.centered(), size = 0.08f + 0.14f * r.next();
                Matrix4f m = new Matrix4f().translate(out * Mth.cos(b), out * Mth.sin(b), 0.7f * r.centered())
                        .rotateX(r.next() * 3).rotateY(r.next() * 3).rotateZ(r.next() * 3);
                if (out * Mth.sin(b) > -3.2f) part.of(q % 2 == 1 ? Material.STONE : Material.OBSIDIAN).box(m, size, size, size);
            }
        }
        return part;
    }

    private static Part track(int i) {
        Part part = new Part();
        float a = angle(i);
        part.of(Material.OBSIDIAN).arc(new Matrix4f(), 2.6f, 2.86f, a - HALF + 0.035f, a + HALF - 0.035f, -0.13f, 0.13f, 3);
        for (int face = 1; face >= -1; face -= 2) {
            part.of(Material.GLYPHS).glyph(new Matrix4f().translate(2.73f * Mth.cos(a), 2.73f * Mth.sin(a), 0.145f * face)
                    .rotateY(face < 0 ? Mth.PI : 0).rotateZ((a - Mth.HALF_PI) * face), i, 0.27f);
        }
        return part;
    }

    private static void terminal() {
        TERMINAL.of(Material.STONE).box(new Matrix4f().translate(0, 0.08f, 0), 0.9f, 0.16f, 0.9f);
        TERMINAL.of(Material.STONE_BAND).box(new Matrix4f().translate(0, 0.3f, 0), 0.62f, 0.28f, 0.62f);
        TERMINAL.of(Material.ENERGY).box(new Matrix4f().translate(0, 0.465f, 0), 0.42f, 0.05f, 0.42f);
        TERMINAL.of(Material.STONE).box(new Matrix4f().translate(0.02f, 0.6f, 0).rotateY(0.18f), 0.56f, 0.2f, 0.56f);

        // The dial is built like the ring, in the xy plane, and laid flat.
        Matrix4f flat = new Matrix4f().rotateX(-Mth.HALF_PI);
        for (int q = 0; q < 4; q++) {
            float a = q * Mth.HALF_PI + 0.05f;
            DIAL.of(q % 2 == 1 ? Material.STONE : Material.STONE_BAND).arc(flat, 0, 0.64f, a, a + Mth.HALF_PI - 0.1f, -0.14f, -0.075f, 6);
        }
        float radius = 0.56f;
        DIAL.of(Material.OBSIDIAN).arc(flat, 0, radius, 0, Mth.TWO_PI, -0.07f, 0, 32);
        DIAL.of(Material.ENERGY).arc(flat, radius - 0.045f, radius + 0.015f, 0, Mth.TWO_PI, -0.09f, 0.03f, 32);
        DIAL.of(Material.ENERGY).arc(flat, radius * 0.44f, radius * 0.49f, 0, Mth.TWO_PI, -0.02f, 0.03f, 32);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.HALF_PI - i * Mth.PI / 8;
            DIAL.of(Material.STONE_DARK).arc(flat, radius * 0.53f, radius * 0.9f, a - HALF + 0.03f, a + HALF - 0.03f, -0.02f, 0.022f, 2);
            KEYS[i] = new GateMesh().glyph(new Matrix4f(flat).translate(radius * 0.72f * Mth.cos(a), radius * 0.72f * Mth.sin(a), 0.03f)
                    .rotateZ(a - Mth.HALF_PI), i, radius * 0.27f);
        }

        Rolls r = new Rolls(55);
        for (int q = 0; q < LOOSE.length; q++) {
            float size = 0.05f + 0.08f * r.next();
            LOOSE[q] = new Part();
            LOOSE[q].of(q % 2 == 1 ? Material.STONE : Material.OBSIDIAN).box(new Matrix4f(), size, size, size);
            LOOSE_PLACE[q] = new float[]{q * 0.9f, 0.66f + 0.16f * r.next(), 0.35f + 0.6f * r.next()};
        }
    }
}
