package thaumcraftcreate;

import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes.TopFaceArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.common.tiles.crafting.TilePedestal;

/** What a mechanical arm can be told to work with. It only accepts the blocks that have a type here. */
public final class CCArmPoints {
    static final DeferredRegister<ArmInteractionPointType> TYPES =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, ThaumcraftCreate.MODID);

    static {
        TYPES.register("pedestal", PedestalType::new);
    }

    /** The infusion pedestals: the arm sets items down on top, or takes them from there. */
    private static class PedestalType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return level.getBlockEntity(pos) instanceof TilePedestal;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new TopFaceArmInteractionPoint(this, level, pos, state);
        }
    }

    private CCArmPoints() {
    }
}
