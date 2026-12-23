package thaumcraftcreate;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.neoforged.fml.common.Mod;
import thaumcraft.common.lib.utils.EntityUtils;

/** Create Compat: what makes Thaumcraft and Create work together. */
@Mod(ThaumcraftCreate.MODID)
public class ThaumcraftCreate {
    public static final String MODID = "thaumcraftcreate";

    public ThaumcraftCreate() {
        // Whatever shows Thaumcraft's popups (goggles of revealing, void robe hood, fortress helm with goggles;
        // on the head, in a Curios slot or in the main hand) also shows Create's stress and speed overlay.
        GogglesItem.addIsWearingPredicate(EntityUtils::hasGoggles);
    }
}
