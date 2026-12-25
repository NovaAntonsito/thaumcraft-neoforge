package thaumcraft.test;

import java.util.Set;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerWarp.EnumWarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.registry.TCAttachments;

/** Game tests of /thaumcraft reset: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class ResetCommandTests {
    @GameTest(template = "arena", batch = "reset_command")
    public static void resetForgetsEverything(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "forgetful"));
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        Set<String> fresh = Set.copyOf(new PlayerKnowledge().getResearchList());
        knowledge.addResearch("!gotdream");
        ThaumcraftCapabilities.getAspects(player).addToAspectPool(Aspect.MAGIC, 30);
        player.getData(TCAttachments.WARP).set(EnumWarpType.PERMANENT, 9);
        CompoundTag dream = player.getData(TCAttachments.DREAM);
        dream.putInt("Something", 1);
        dream.put("Void", new CompoundTag());

        var source = helper.getLevel().getServer().createCommandSourceStack().withEntity(player);
        helper.getLevel().getServer().getCommands().performPrefixedCommand(source, "thaumcraft reset");

        helper.assertTrue(Set.copyOf(knowledge.getResearchList()).equals(fresh), "still knows " + knowledge.getResearchList());
        helper.assertTrue(!ThaumcraftCapabilities.getAspects(player).isKnowAspect(Aspect.MAGIC), "still knows an aspect");
        helper.assertTrue(player.getData(TCAttachments.WARP).getTotal() == 0, "still warped");
        helper.assertTrue(player.getData(TCAttachments.DREAM).isEmpty(), "still remembers " + player.getData(TCAttachments.DREAM));
        helper.succeed();
    }
}
