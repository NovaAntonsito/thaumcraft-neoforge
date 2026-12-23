package voidexpeditions.block;

/**
 * When everything happens as a gate forms, in seconds since the caster touched it: the blocks glow and become the
 * round ring, the ring turns while its pieces light up two by two, and the void bursts open.
 */
public final class GateTimeline {
    /** The blocks start to change, the lowest ones first. */
    public static final float FORM = 0.45f;
    public static final float FORM_LENGTH = 0.55f;
    /** The glyph ring starts to turn. */
    public static final float SPIN = 1.75f;
    public static final int LOCKS = 8;
    /** The horizon opens, and can be walked into. */
    public static final float OPEN = 3.95f;
    public static final int OPEN_TICKS = Math.round(OPEN * 20);
    /** The burst is over. */
    public static final float END = 5.2f;

    private GateTimeline() {
    }

    /** When segment i (counted around the circle from the lowest one) starts to change. */
    public static float form(int i) {
        return FORM + 0.05f + 0.05f * Math.min(i, 16 - i);
    }

    /** When pair i of the pieces lights up. */
    public static float lock(int i) {
        return SPIN + 0.2f + i * 0.24f;
    }
}
