package voidexpeditions.maze;

/** What the void has made of a labyrinth: the further into the run, the less of the old place is left. */
public enum VoidStyle {
    /** The void breaks through the stone. */
    CRACKS,
    /** The void has digested the stone: passages of flesh and bone. */
    LIVING,
    /** The labyrinth has come apart: islands and broken bridges adrift in the void. */
    DRIFTING;

    /** Cracks in the first encounters of a run, the living labyrinth in its middle and the islands at its end. */
    public static VoidStyle at(int encounter, int length) {
        float progress = progress(encounter, length);
        return progress < 0.4f ? CRACKS : progress < 0.8f ? LIVING : DRIFTING;
    }

    /** From 0 in the first encounter of a run to 1 in the last. */
    static float progress(int encounter, int length) {
        return length <= 1 ? 1.0f : (encounter - 1) / (float) (length - 1);
    }
}
