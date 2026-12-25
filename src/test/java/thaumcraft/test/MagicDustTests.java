package thaumcraft.test;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.config.ConfigItems;

/** Game tests of salis mundus on a plain crafting table: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class MagicDustTests {
    private static final String ARENA = "arena";

    @GameTest(template = ARENA, batch = "magic_dust")
    public static void aCraftingTableMakesIt(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "crafter"));
        CraftingMenu menu = table(helper, player, Aspect.AIR, Aspect.FIRE, Aspect.WATER);
        helper.assertTrue(menu.getSlot(0).getItem().is(ConfigItems.salisMundus.get()), "the table gives " + menu.getSlot(0).getItem());

        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(ConfigItems.salisMundus.get()), "nothing was taken from the table");
        int bowls = 0;
        int flints = 0;
        int others = 0;
        for (int i = 1; i <= 9; ++i) {
            ItemStack left = menu.getSlot(i).getItem();
            if (left.is(Items.BOWL)) bowls += left.getCount();
            else if (left.is(Items.FLINT)) flints += left.getCount();
            else others += left.getCount();
        }
        helper.assertTrue(bowls == 1 && flints == 1 && others == 0, "left " + bowls + " bowls, " + flints + " flints, " + others + " others");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "magic_dust")
    public static void equalCrystalsDoNotWork(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "crafter"));
        CraftingMenu menu = table(helper, player, Aspect.AIR, Aspect.AIR, Aspect.WATER);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "two equal crystals give " + menu.getSlot(0).getItem());
        helper.succeed();
    }

    private static CraftingMenu table(GameTestHelper helper, FakePlayer player, Aspect... crystals) {
        CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
        int slot = 1;
        for (Aspect aspect : crystals) {
            menu.getSlot(slot++).set(ConfigItems.crystalEssence.get().makeCrystal(aspect, 1));
        }
        for (var item : List.of(Items.REDSTONE, Items.BOWL, Items.FLINT)) {
            menu.getSlot(slot++).set(new ItemStack(item));
        }
        return menu;
    }
}
