package thaumcraftcreate;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.registry.TCBlockEntities;
import thaumcraftcreate.display.CCDisplaySources;
import thaumcraftcreate.essentia.CCEssentia;

/** Create Compat: what makes Thaumcraft and Create work together. */
@Mod(ThaumcraftCreate.MODID)
public class ThaumcraftCreate {
    public static final String MODID = "thaumcraftcreate";

    public ThaumcraftCreate(IEventBus modEventBus) {
        // Whatever shows Thaumcraft's popups (goggles of revealing, void robe hood, fortress helm with goggles;
        // on the head, in a Curios slot or in the main hand) also shows Create's stress and speed overlay.
        GogglesItem.addIsWearingPredicate(EntityUtils::hasGoggles);
        // The other way around, engineer's goggles showing essentia, vis and nodes, is in EntityUtilsMixin.

        CCArmPoints.TYPES.register(modEventBus);
        CCDisplaySources.register(modEventBus);
        CCEssentia.register(modEventBus);
        modEventBus.addListener(ThaumcraftCreate::registerCapabilities);
        // Parsed with Thaumcraft's own in its common setup, after every mod is constructed.
        ResearchManager.jsonLocs.add(id("research/create"));
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Funnels, chutes and mechanical arms only see inventories through this capability; hoppers already worked.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TCBlockEntities.PEDESTAL.get(), (te, side) -> new InvWrapper(te));
        CCEssentia.registerCapabilities(event);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
