package thaumcraftcreate.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraftcreate.ThaumcraftCreate;
import thaumcraftcreate.essentia.CCEssentia;

@Mod(value = ThaumcraftCreate.MODID, dist = Dist.CLIENT)
public class ThaumcraftCreateClient {
    /** The glow Thaumcraft fills its jars with, colored by the aspect. */
    static final ResourceLocation GLOW = Thaumcraft.id("blocks/animatedglow");

    public ThaumcraftCreateClient(IEventBus modEventBus) {
        modEventBus.addListener(ThaumcraftCreateClient::registerExtensions);
        modEventBus.addListener(ThaumcraftCreateClient::registerRenderers);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return GLOW;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return GLOW;
            }

            @Override
            public int getTintColor(FluidStack stack) {
                Aspect aspect = CCEssentia.aspectOf(stack);
                return 0xFF000000 | (aspect == null ? 0xFFFFFF : aspect.getColor());
            }
        }, CCEssentia.ESSENTIA_TYPE);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CCEssentia.TRANSFUSER_BE.get(), context -> new EssentiaTransfuserRenderer());
    }
}
