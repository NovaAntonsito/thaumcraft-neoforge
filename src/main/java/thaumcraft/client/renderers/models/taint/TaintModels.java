package thaumcraft.client.renderers.models.taint;

import net.minecraft.util.Mth;
import thaumcraft.client.renderers.models.taint.TaintPart.Tex;

/**
 * The moving parts of the taint structures, in the pixels of their blueprint: the origin block goes from 0 to 16.
 * Each model is posed and then drawn by its renderer; times are in seconds.
 */
public final class TaintModels {
    private static final Tex[] FLESH = {Tex.FLESH};
    private static final Tex[] MEAT = {Tex.MEAT};
    private static final Tex[] BONE = {Tex.BONE};
    private static final float PI = Mth.PI;

    private TaintModels() {
    }

    /** A swing that repeats k times every 6 seconds. */
    static float wave(float t, float k, float phase) {
        return Mth.sin(2.0f * PI * k * t / 6.0f + phase);
    }

    static float smooth(float a, float b, float x) {
        float k = Mth.clamp((x - a) / (b - a), 0.0f, 1.0f);
        return k * k * (3.0f - 2.0f * k);
    }

    /** From 0 to 1 with a small overshoot. */
    static float pop(float t, float a, float b) {
        float k = Mth.clamp((t - a) / (b - a), 0.0f, 1.0f) - 1.0f;
        return 1.0f + 2.7f * k * k * k + 1.7f * k * k;
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }

    /** A cup of petals around three spores. */
    public static final class Mortar {
        public final TaintPart root = new TaintPart();
        private final TaintPart body = root.child(8, 48, 8);
        private final TaintPart[] petals = new TaintPart[4];
        private final TaintPart[] tips = new TaintPart[4];
        private final TaintPart spores;

        public Mortar() {
            body.box(10, 6, 10, -5, 0, -5, Tex.MEAT);
            spores = body.child(0, 0, 0);
            spores.lit(5, 5, 5, -5, 6, -5, Tex.SPORE).lit(5, 5, 5, 0, 7, -4, Tex.SPORE).lit(5, 5, 5, -4, 6, 1, Tex.SPORE);
            for (int i = 0; i < 4; ++i) {
                petals[i] = body.child(0, 0, 0, 0, i * PI / 2, 0).child(0, 0, 5);
                petals[i].box(14, 12, 4, -7, 0, 0, Tex.FLESH, i * 4, 0).box(10, 10, 1, -5, 1, -1, Tex.MEAT, i * 3, 0);
                tips[i] = petals[i].child(0, 12, 1);
                tips[i].box(10, 9, 3, -5, 0, -1, Tex.FLESH, 0, i * 5).box(6, 7, 1, -3, 0, -2, Tex.MEAT).box(2, 5, 2, -4, 8, -1, Tex.BONE)
                        .box(2, 5, 2, 2, 8, -1, Tex.BONE);
            }
        }

        /** shot: seconds since it started to swell (it fires at 1.6), or negative. */
        public void pose(float time, float shot) {
            float t = shot < 0 ? 0 : shot + 0.8f;
            float swell = smooth(0.8f, 2.35f, t) * (1 - smooth(2.35f, 2.5f, t));
            float open = pop(t, 2.4f, 2.7f) * (1 - smooth(4.6f, 5.5f, t));
            float recoil = smooth(2.4f, 2.5f, t) * (1 - smooth(2.6f, 2.9f, t));
            body.scale(1 + 0.13f * swell, 1 + 0.08f * swell - 0.16f * recoil, 1 + 0.13f * swell);
            for (int i = 0; i < 4; ++i) {
                petals[i].rx = 0.12f + 1.15f * open + 0.03f * wave(time, 2, i) + 0.06f * swell;
                tips[i].rx = -0.75f + 0.95f * open;
            }
            spores.visible = t < 2.5f || t > 5.2f;
        }
    }

    /** A neck that arches over to the ground, with gulps running up it. */
    public static final class Siphon {
        public final TaintPart root = new TaintPart();
        private final TaintPart[] neck;
        private final TaintPart[] jaws = new TaintPart[4];

        public Siphon() {
            TaintPart base = root.child(8, 30, 8);
            neck = TaintPart.chain(base, new Tex[] {Tex.FLESH, Tex.MEAT, Tex.FLESH}, false,
                    11, 13, 11, 13, 11, 12, 11, 12, 11, 11, 11, 10, 11, 10, 11, 9, 11, 9);
            TaintPart head = neck[8].child(0, 11, 0).box(12, 6, 12, -6, 0, -6, Tex.FLESH);
            for (int i = 0; i < 4; ++i) {
                jaws[i] = head.child(0, 5, 0, 0, i * PI / 2 + PI / 4, 0).child(0, 0, 5);
                jaws[i].box(7, 10, 3, -3.5f, 0, -1, Tex.FLESH).box(5, 8, 1, -2.5f, 1, -2, Tex.MEAT).box(2, 5, 2, -1, 9, -1, Tex.BONE);
            }
            base.eye(5, 5, 3, -6.5f, -8, 7).eye(5, 5, 3, 1.5f, -8, 7);
        }

        public void pose(float time) {
            for (int i = 0; i < neck.length; ++i) {
                neck[i].rz = (i > 0 ? -0.355f : -0.02f) + 0.015f * wave(time, 2, -i * 0.5f);
            }
            for (int i = 0; i < 4; ++i) {
                jaws[i].rx = 0.42f + 0.16f * wave(time, 4, i);
            }
        }
    }

    /** Two doors of membrane and ribs, and an arm on each side. */
    public static final class Womb {
        public final TaintPart root = new TaintPart();
        private final TaintPart[] doors = new TaintPart[2];
        private final TaintPart[][] arms = new TaintPart[2][];

        public Womb() {
            for (int i = 0; i < 2; ++i) {
                boolean left = i == 0;
                doors[i] = root.child(left ? -16 : 16, 0, 15);
                doors[i].box(16, 48, 2, left ? 0 : -16, 0, -1, Tex.MEMBRANE);
                for (int y : left ? new int[] {5, 21, 37} : new int[] {13, 29}) {
                    doors[i].box(18, 4, 3, left ? -1 : -17, y, 1, Tex.BONE).box(3, 3, 3, left ? 16 : -19, y + 0.5f, 0, Tex.BONE);
                }
                arms[i] = TaintPart.chain(root.child(left ? -26 : 26, 62, 10, 1.1f, 0, left ? 0.5f : -0.5f), FLESH, true, 10, 7, 10, 6, 10, 5, 9, 4);
            }
        }

        /** birth: seconds since the mob began to kick (the doors open at 1.7), or negative. */
        public void pose(float time, float birth) {
            float t = birth < 0 ? 0 : birth + 0.6f;
            float open = pop(t, 2.3f, 2.7f) * (1 - smooth(4.9f, 5.7f, t));
            float kick = t < 2.3f ? Mth.abs(Mth.sin(t * 5.2f)) * smooth(0.6f, 1.4f, t) : 0;
            for (int i = 0; i < 2; ++i) {
                doors[i].ry = (i == 0 ? -1 : 1) * (1.75f * open + 0.07f * kick);
                for (int j = 0; j < 4; ++j) {
                    arms[i][j].rx = 0.32f + 0.06f * wave(time, 1, i + j * 0.6f);
                    arms[i][j].rz = 0.05f * wave(time, 2, i * 2 + j);
                }
            }
        }
    }

    /** An eye with lids and a crown of tentacles on a pole with ribs. */
    public static final class Watcher {
        public final TaintPart root = new TaintPart();
        private final TaintPart neck = root.child(8, 64, 8);
        private final TaintPart head = neck.child(0, 17, 0);
        private final TaintPart eye = head.child(0, 0, 0);
        private final TaintPart[] lids = new TaintPart[2];
        private final TaintPart[][] crown = new TaintPart[4][];

        public Watcher() {
            for (int i = 0; i < 3; ++i) {
                for (int s = -1; s <= 1; s += 2) {
                    root.child(8 + s * 8, 22 + i * 14, 8, 0, 0, -s * 0.35f).box(9 - i, 3, 3, s > 0 ? 0 : i - 9, 0, -1.5f, Tex.BONE);
                }
            }
            neck.box(10, 7, 10, -5, 0, -5, Tex.MEAT);
            head.box(20, 20, 8, -10, -10, -10, Tex.FLESH).box(18, 18, 6, -9, -9, -3, Tex.CRUST);
            eye.eye(14, 14, 12, -7, -7, -3);
            for (int i = 0; i < 2; ++i) {
                boolean up = i == 0;
                lids[i] = head.child(0, 0, -1).box(20, 9, 13, -10, up ? 1 : -10, -2, Tex.FLESH, 3, up ? 4 : 12);
                for (int j = 0; j < 4; ++j) {
                    lids[i].box(2, 4, 2, -8 + j * 4.7f, up ? -2 : -1.5f, 10, Tex.BONE);
                }
            }
            int[][] at = {{-7, -6}, {7, -6}, {-3, -8}, {4, -7}};
            for (int i = 0; i < 4; ++i) {
                crown[i] = TaintPart.chain(head.child(at[i][0], 9, at[i][1], -0.3f, 0, -at[i][0] * 0.09f), i % 2 == 0 ? MEAT : FLESH, false, 8, 4, 8, 3, 7, 2);
            }
        }

        public void pose(float time, float yaw, float pitch, float alert) {
            neck.rz = 0.02f * wave(time, 1, 0);
            head.rotate(pitch * 0.6f, yaw, 0);
            eye.rx = pitch * 0.4f;
            float blink = time % 6 < 0.15f ? 0.3f : 0;
            float open = 0.12f + 0.5f * alert - blink;
            lids[0].rx = -open;
            lids[1].rx = open;
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 3; ++j) {
                    crown[i][j].rx = (j > 0 ? 0.12f : -0.3f) + 0.12f * wave(time, 2, i + j) * (1 + alert);
                    crown[i][j].rz = 0.1f * wave(time, 1, i * 2 + j);
                }
            }
        }
    }

    /** The attack of the watcher: marks on the ground that fill up, a white flash, and four tentacles. */
    public static final class Tentacles {
        /** Radius of the marked disc, in cells of half a block. */
        private static final int CELLS = 3;
        public final TaintPart root = new TaintPart();
        private final TaintPart shade = root.child(0, 0.2f, 0);
        private final TaintPart[] rings = new TaintPart[CELLS * 2];
        private final TaintPart flash = root.child(0, 0.6f, 0);
        private final TaintPart[] stalks = new TaintPart[4];
        private final TaintPart[][] arms = new TaintPart[4][];

        public Tentacles() {
            for (int i = 0; i < rings.length; ++i) rings[i] = root.child(0, 0.4f, 0);
            for (int a = -CELLS; a < CELLS; ++a) {
                for (int b = -CELLS; b < CELLS; ++b) {
                    float r = Mth.sqrt((a + 0.5f) * (a + 0.5f) + (b + 0.5f) * (b + 0.5f)) / CELLS;
                    if (r > 1) continue;
                    shade.box(8, 0.5f, 8, a * 8, 0, b * 8, Tex.VEIN, a * 8 + 24, b * 8 + 24);
                    rings[Math.min(rings.length - 1, (int) (r * rings.length))].lit(8, 0.5f, 8, a * 8, 0, b * 8, Tex.VEIN_LIT);
                    flash.lit(8, 0.5f, 8, a * 8, 0, b * 8, Tex.WHITE);
                }
            }
            for (int i = 0; i < 4; ++i) {
                float a = i * PI / 2 + 0.6f;
                stalks[i] = root.child(Mth.cos(a) * 17, -2, Mth.sin(a) * 17, 0, -a + PI / 2, 0);
                arms[i] = TaintPart.chain(stalks[i], i % 2 == 0 ? MEAT : FLESH, true, 9, 8, 9, 7, 9, 6, 8, 5, 8, 4);
            }
        }

        /** t: seconds since the marks appeared; strike: when the tentacles come up. */
        public void pose(float time, float t, float strike) {
            float left = strike - t;
            shade.visible = left > -0.1f;
            for (int i = 0; i < rings.length; ++i) {
                rings[i].visible = left > 0.25f && t >= (strike - 0.3f) * i / rings.length;
            }
            flash.visible = left <= 0.25f && left > 0;
            float up = left > 0 ? 0 : pop(t, strike, strike + 0.35f) * (1 - smooth(strike + 2.3f, strike + 2.9f, t));
            for (int i = 0; i < 4; ++i) {
                stalks[i].visible = up > 0.02f;
                stalks[i].sy = Mth.clamp(up, 0.02f, 1.1f);
                for (int j = 0; j < 5; ++j) {
                    arms[i][j].rx = (j > 0 ? -0.38f * up : 0.55f) + 0.06f * wave(time, 4, i * 2 - j * 0.6f);
                    arms[i][j].rz = 0.08f * wave(time, 3, i - j * 0.5f);
                }
            }
        }
    }

    /** A pair of lungs behind ribs, under a funnel. */
    public static final class Bellows {
        public final TaintPart root = new TaintPart();
        private final TaintPart[] lungs = new TaintPart[2];

        public Bellows() {
            for (int i = 0; i < 4; ++i) {
                TaintPart h = root.child(8, 78, 8, 0, i * PI / 2, 0).child(0, 0, 7, 0.45f, 0, 0).box(16, 9, 3, -8, 0, -2, Tex.FLESH, i * 4, 0);
                for (int x : new int[] {-6, -1, 4}) h.box(2, 5, 2, x, 8, -1.5f, Tex.BONE);
            }
            for (int i = 0; i < 2; ++i) {
                int s = i == 0 ? 1 : -1;
                TaintPart g = lungs[i] = root.child(8 + s * 8, 60, 8);
                g.box(16, 30, 18, side(s, 2, 16), -32, -9, Tex.FLESH).box(22, 16, 22, side(s, 1, 22), -42, -11, Tex.FLESH, 5, 0)
                        .box(10, 6, 12, side(s, 3, 10), -3, -6, Tex.FLESH).lit(4, 4, 2, side(s, 9, 4), -14, 8, Tex.SPORE)
                        .lit(5, 5, 2, side(s, 12, 5), -34, 10, Tex.SPORE);
                for (int j = 0; j < 3; ++j) {
                    root.child(8, 52 - j * 14, 8).box(32, 4, 4, side(s, 4, 32), 0, -20, Tex.BONE).box(4, 4, 30, side(s, 34, 4), 0, -18, Tex.BONE)
                            .box(9, 4, 4, side(s, 28, 9), 0, 12, Tex.BONE);
                }
            }
        }

        /** breath: how far into the current breath, from 0 to 1. */
        public void pose(float breath) {
            float k = breath < 0.55f ? smooth(0, 0.55f, breath) : 1 - smooth(0.58f, 0.84f, breath);
            for (TaintPart g : lungs) g.scale(0.82f + 0.3f * k, 0.92f + 0.1f * k, 0.8f + 0.34f * k);
        }
    }

    /** Six ribs that close over the seed. */
    public static final class Ribcage {
        public final TaintPart root = new TaintPart();
        private final TaintPart[][] ribs = new TaintPart[6][];

        public Ribcage() {
            for (int i = 0; i < 6; ++i) {
                TaintPart b = root.child(8, 0, 8, 0, i * PI / 3 + PI / 6, 0).child(0, 4, 33);
                ribs[i] = TaintPart.chain(b, BONE, false, 16, 9, 15, 8, 14, 7, 13, 6, 11, 4);
                for (int j = 0; j < 3; ++j) ribs[i][j].child(0, 8, 3, 0.9f, 0, 0).box(3, 7, 3, -1.5f, 0, -1, Tex.BONE);
                b.box(13, 7, 11, -6.5f, -5, -5, Tex.FLESH, i * 3, 0);
            }
        }

        /** closed: seconds since it closed (it opens again before 5), or negative. */
        public void pose(float time, float closed) {
            for (int i = 0; i < 6; ++i) {
                float t = closed - i % 2 * 0.05f;
                float k = closed < 0 ? 0 : pop(t, 0, 0.35f) * (1 - smooth(4.2f, 5.0f, t));
                for (int j = 0; j < 5; ++j) {
                    ribs[i][j].rx = (j > 0 ? lerp(-0.07f, -0.5f, k) : lerp(0.28f, 0.12f, k)) + 0.015f * wave(time, 2, i);
                }
            }
        }
    }

    /** The heart, from its middle: two halves over an eye, hanging from its arch. */
    public static final class Heart {
        public final TaintPart root = new TaintPart();
        private final TaintPart[] halves = new TaintPart[2];

        public Heart() {
            for (int i = 0; i < 2; ++i) {
                int s = i == 0 ? 1 : -1;
                TaintPart g = halves[i] = root.child(0, 0, -12);
                g.box(18, 28, 26, side(s, 0, 18), -12, 0, Tex.MEAT, i * 6 + 3, 0).box(13, 12, 20, side(s, 0, 13), -24, 3, Tex.MEAT, 7, 0)
                        .box(7, 9, 14, side(s, 0, 7), -33, 6, Tex.MEAT).box(21, 10, 20, side(s, 0, 21), 16, 2, Tex.MEAT, 0, 5)
                        .box(3, 30, 2, side(s, 9, 3), -14, 26, Tex.VEIN).box(10, 3, 2, side(s, 9, 10), 6, 26, Tex.VEIN)
                        .box(2, 16, 14, side(s, 18, 2), -6, 6, Tex.VEIN).box(16, 4, 24, side(s, 1, 16), -8, 1, Tex.FLESH);
                for (int j = 0; j < 4; ++j) g.box(3, 3, 3, side(s, -1, 3), -19 + j * 9 + (s > 0 ? 0 : 4), 25, Tex.BONE);
            }
            root.child(0, -3, -2).eye(14, 14, 12, -7, -7, -6);
            root.child(-9, 24, -3, 0, 0, 0.12f).box(9, 30, 9, -4.5f, 0, -4.5f, Tex.FLESH);
            root.child(8, 24, -6, 0, 0, -0.12f).box(9, 30, 9, -4.5f, 0, -4.5f, Tex.FLESH);
            for (int s = -1; s <= 1; s += 2) {
                for (int q = -1; q <= 1; q += 2) {
                    root.child(s * 14, 8, q * 7).box(40, 5, 5, s > 0 ? 0 : -40, 0, -2.5f, Tex.MEAT, s * 4 + 4, 0);
                }
            }
        }

        /** beat: how far into the current heartbeat, from 0 to 1. open: seconds since it opened, or negative. */
        public void pose(float beat, float open) {
            float a = (beat - 0.12f) / 0.055f;
            float b = (beat - 0.32f) / 0.06f;
            float k = (float) (Math.exp(-a * a) + 0.7 * Math.exp(-b * b));
            float o = open < 0 ? 0 : pop(open, 0, 0.35f) * (1 - smooth(3.3f, 4.0f, open));
            root.scale(1.25f + 0.09f * k, 1.25f + 0.06f * k, 1.25f + 0.09f * k);
            halves[0].ry = 0.62f * o;
            halves[1].ry = -0.62f * o;
        }
    }

    /** The left end of something w wide that starts x away from the middle, on side s. */
    private static float side(int s, float x, float w) {
        return s > 0 ? x : -x - w;
    }
}
