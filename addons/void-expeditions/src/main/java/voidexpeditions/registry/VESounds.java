package voidexpeditions.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredRegister;
import voidexpeditions.VoidExpeditions;

/** All made for the mod by {@code tools/gen_dungeon_sounds.py}. */
public final class VESounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, VoidExpeditions.MODID);

    /** The loops of the labyrinths, one for each {@link voidexpeditions.maze.VoidStyle}. */
    public static final Supplier<SoundEvent> AMBIENT_CRACKS = register("ambient.cracks");
    public static final Supplier<SoundEvent> AMBIENT_LIVING = register("ambient.living");
    public static final Supplier<SoundEvent> AMBIENT_DRIFTING = register("ambient.drifting");

    /** Dropping off the islands, and being back on them. */
    public static final Supplier<SoundEvent> FALL = register("fall");
    public static final Supplier<SoundEvent> FALL_RETURN = register("fall_return");
    /** Through a portal to the next encounter, and home from the last. */
    public static final Supplier<SoundEvent> ENCOUNTER = register("encounter");
    public static final Supplier<SoundEvent> VICTORY = register("victory");

    /** What the living labyrinth is made of. */
    public static final SoundType FLESH = block("flesh");
    public static final SoundType BONE = block("bone");
    public static final SoundType NODULE = block("nodule");

    private VESounds() {
    }

    /** The game plays breaks at 0.8 of their pitch and hits at half of it, which {@code sounds.json} makes up for. */
    private static SoundType block(String name) {
        Supplier<SoundEvent> broken = register("block." + name + ".break");
        Supplier<SoundEvent> step = register("block." + name + ".step");
        return new DeferredSoundType(1.0f, 1.0f, broken, step, broken, register("block." + name + ".hit"), step);
    }

    private static Supplier<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(VoidExpeditions.id(name)));
    }
}
