package thaumcraft.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.common.lib.events.PlayerEvents;

/** Game tests of the dream journal: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class DreamJournalTests {
    private static final String ARENA = "arena";

    @GameTest(template = ARENA, batch = "dream_journal")
    public static void wakingUpAfterACrystalGivesItOnce(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "dreamer"));
        PlayerEvents.wakeUp(new PlayerWakeUpEvent(player, false, false));
        helper.assertTrue(journals(player) == 0, "a journal without having touched a crystal");

        ThaumcraftCapabilities.getKnowledge(player).addResearch("!gotcrystals");
        PlayerEvents.wakeUp(new PlayerWakeUpEvent(player, false, false));
        PlayerEvents.wakeUp(new PlayerWakeUpEvent(player, false, false));
        helper.assertTrue(journals(player) == 1, "expected one journal, got " + journals(player));
        helper.assertTrue(ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("!gotdream"), "the dream is not known");
        helper.succeed();
    }

    private static int journals(FakePlayer player) {
        return player.getInventory().countItem(ConfigItems.dreamJournal.get());
    }

    /** What the journal draws, at every step of the cycle, is a recipe that works. */
    @GameTest(template = ARENA, batch = "dream_journal")
    public static void theRecipeShownWorks(GameTestHelper helper) {
        RecipeMagicDust recipe = new RecipeMagicDust(CraftingBookCategory.MISC);
        NonNullList<Ingredient> shown = recipe.getIngredients();
        for (int step = 0; step < 6; ++step) {
            List<ItemStack> grid = new ArrayList<>();
            for (int i = 0; i < 9; ++i) {
                ItemStack[] options = i < shown.size() ? shown.get(i).getItems() : new ItemStack[] {ItemStack.EMPTY};
                grid.add(options[(step + i) % options.length]);
            }
            helper.assertTrue(recipe.matches(CraftingInput.of(3, 3, grid), helper.getLevel()), "does not work at step " + step);
        }
        helper.succeed();
    }
}
