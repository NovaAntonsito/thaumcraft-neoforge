package voidexpeditions.maze;

/** What the void has made of a labyrinth: the further into the run, the less of the old place is left. */
public enum VoidStyle {
    /** The void breaks through the stone. */
    CRACKS,
    /** The void has digested the stone: passages of flesh and bone. */
    LIVING;

    /** Cracks in the first encounters of a run, the living labyrinth from its middle on. */
    static VoidStyle at(float progress) {
        return progress < 0.4f ? CRACKS : LIVING;
    }
}
