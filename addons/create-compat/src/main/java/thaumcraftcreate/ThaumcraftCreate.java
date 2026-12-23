package thaumcraftcreate;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.BaublesHelper;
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
        // And the other way around: the engineer's goggles show essentia, vis and aura nodes. This looks at the
        // items and not at GogglesItem.isWearingGoggles, which would ask hasGoggles again and never end.
        EntityUtils.addGogglesPredicate(ThaumcraftCreate::wearsEngineersGoggles);

        CCArmPoints.TYPES.register(modEventBus);
        CCDisplaySources.register(modEventBus);
        CCEssentia.register(modEventBus);
        modEventBus.addListener(ThaumcraftCreate::registerCapabilities);
        // Parsed with Thaumcraft's own in its common setup, after every mod is constructed.
        ResearchManager.jsonLocs.add(id("research/create"));
    }

    private static boolean wearsEngineersGoggles(Player player) {
        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof GogglesItem) return true;
        for (ItemStack stack : BaublesHelper.getBaubles(player)) {
            if (stack.getItem() instanceof GogglesItem) return true;
        }
        return false;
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
