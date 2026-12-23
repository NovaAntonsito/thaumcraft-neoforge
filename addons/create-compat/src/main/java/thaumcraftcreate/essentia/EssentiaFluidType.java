package thaumcraftcreate.essentia;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import thaumcraft.api.aspects.Aspect;

/** Named after the essentia it is: "Liquid Ignis". */
public class EssentiaFluidType extends FluidType {
    public EssentiaFluidType() {
        super(Properties.create().descriptionId("fluid.thaumcraftcreate.essentia"));
    }

    @Override
    public Component getDescription(FluidStack stack) {
        Aspect aspect = CCEssentia.aspectOf(stack);
        return aspect == null ? super.getDescription(stack) : Component.translatable("fluid.thaumcraftcreate.essentia.of", aspect.getName());
    }
}
