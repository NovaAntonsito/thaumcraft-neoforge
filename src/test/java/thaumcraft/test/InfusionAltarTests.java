package thaumcraft.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.tiles.crafting.TileInfusionMatrix;
import thaumcraft.common.tiles.crafting.TilePedestal;

/** Game tests of the arcane, ancient and eldritch infusion altars: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class InfusionAltarTests {
    private static final String ARENA = "arena";
    /** The central pedestal; the matrix floats two blocks above it. */
    private static final BlockPos CENTER = new BlockPos(7, 3, 7);
    private static final int[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    @GameTest(template = ARENA, batch = "altars")
    public static void arcaneAltarHasNoBonus(GameTestHelper helper) {
        TileInfusionMatrix matrix = form(helper, "INFUSION", ConfigBlocks.stoneArcane.get(), ConfigBlocks.pillarArcane.get(), ConfigBlocks.pedestalArcane.get());
        check(helper, matrix, 5, 1.0f, 0.0f);
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void ancientAltarIsCheaperAndLessStable(GameTestHelper helper) {
        TileInfusionMatrix matrix = form(helper, "INFUSIONANCIENT", ConfigBlocks.ancientStone.get(), ConfigBlocks.pillarAncient.get(), ConfigBlocks.pedestalAncient.get());
        check(helper, matrix, 4, 0.9f, -0.1f);
        // Each outer pedestal takes another 1% off; the central one does not count.
        pair(helper, ConfigBlocks.pedestalAncient.get());
        check(helper, matrix, 4, 0.88f, -0.1f);
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void eldritchAltarIsFasterAndMoreStable(GameTestHelper helper) {
        TileInfusionMatrix matrix = form(helper, "INFUSIONELDRITCH", ConfigBlocks.stoneEldritchTile.get(), ConfigBlocks.pillarEldritch.get(), ConfigBlocks.pedestalEldritch.get());
        check(helper, matrix, 3, 1.05f, 0.2f);
        pair(helper, ConfigBlocks.pedestalEldritch.get());
        check(helper, matrix, 3, 1.055f, 0.3f);
        // Only one of the two holds an item: the pair is out of balance.
        ((TilePedestal) helper.getBlockEntity(CENTER.east(4))).setItem(0, new ItemStack(Items.STICK));
        check(helper, matrix, 3, 1.055f, 0.1f);
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void stonesUnderThePillarsChangeSpeedAndCost(GameTestHelper helper) {
        TileInfusionMatrix matrix = form(helper, "INFUSION", ConfigBlocks.stoneArcane.get(), ConfigBlocks.pillarArcane.get(), ConfigBlocks.pedestalArcane.get());
        for (int[] c : CORNERS) helper.setBlock(CENTER.offset(c[0], -1, c[1]), ConfigBlocks.matrixSpeed.get());
        check(helper, matrix, 3, 1.04f, 0.0f);
        for (int[] c : CORNERS) helper.setBlock(CENTER.offset(c[0], -1, c[1]), ConfigBlocks.matrixCost.get());
        check(helper, matrix, 7, 0.92f, 0.0f);
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void mixedStonesFormNoAltar(GameTestHelper helper) {
        build(helper, ConfigBlocks.ancientStone.get(), ConfigBlocks.pedestalAncient.get());
        helper.setBlock(CENTER.offset(1, 0, 1), ConfigBlocks.stoneArcane.get());
        helper.assertFalse(dust(helper, "INFUSIONANCIENT"), "a corner of another stone must not form the altar");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void alienisTurnsAncientStoneEldritch(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AspectList alienis = new AspectList().add(Aspect.ELDRITCH, 10);
        ItemStack ancient = new ItemStack(ConfigBlocks.ancientStone.get());
        helper.assertTrue(ThaumcraftCraftingManager.findMatchingCrucibleRecipe(helper.getLevel(), player, alienis, ancient) == null, "the recipe needs INFUSIONANCIENT finished");
        ThaumcraftCapabilities.getKnowledge(player).addResearch("INFUSIONANCIENT");
        ThaumcraftCapabilities.getKnowledge(player).setResearchStage("INFUSIONANCIENT", 3);
        var recipe = ThaumcraftCraftingManager.findMatchingCrucibleRecipe(helper.getLevel(), player, alienis, ancient);
        helper.assertTrue(recipe != null && recipe.getRecipeOutput().is(ConfigBlocks.stoneEldritchTile.get().asItem()), "10 alienis must give eldritch stone");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "altars")
    public static void scanningTheStonesUnlocksTheirKeys(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(CENTER, ConfigBlocks.ancientStone.get());
        helper.setBlock(CENTER.east(), ConfigBlocks.stoneEldritchTile.get());
        ScanningManager.scanTheThing(player, helper.absolutePos(CENTER));
        ScanningManager.scanTheThing(player, helper.absolutePos(CENTER.east()));
        var knowledge = ThaumcraftCapabilities.getKnowledge(player);
        helper.assertTrue(knowledge.isResearchKnown("!ORBLOCK1"), "ancient stone unlocks !ORBLOCK1");
        helper.assertTrue(knowledge.isResearchKnown("!ORBLOCK2"), "eldritch stone unlocks !ORBLOCK2");
        helper.succeed();
    }

    private static void build(GameTestHelper helper, Block stone, Block pedestal) {
        for (int[] c : CORNERS) {
            helper.setBlock(CENTER.offset(c[0], 0, c[1]), stone);
            helper.setBlock(CENTER.offset(c[0], 1, c[1]), stone);
        }
        helper.setBlock(CENTER, pedestal);
        helper.setBlock(CENTER.above(2), ConfigBlocks.infusionMatrix.get());
    }

    /** Uses salis mundus on the matrix as a player who only knows that research; false if no blueprint fits. */
    private static boolean dust(GameTestHelper helper, String research) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ThaumcraftCapabilities.getKnowledge(player).addResearch(research);
        Level level = helper.getLevel();
        BlockPos at = helper.absolutePos(CENTER.above(2));
        for (IDustTrigger trigger : new ArrayList<>(IDustTrigger.triggers)) {
            IDustTrigger.Placement place = trigger.getValidFace(level, player, at, Direction.UP);
            if (place != null) {
                trigger.execute(level, player, at, place, Direction.UP);
                return true;
            }
        }
        return false;
    }

    private static TileInfusionMatrix form(GameTestHelper helper, String research, Block stone, Block pillar, Block pedestal) {
        build(helper, stone, pedestal);
        helper.assertTrue(dust(helper, research), "salis mundus must form the altar of " + research);
        for (int[] c : CORNERS) {
            helper.assertBlockPresent(pillar, CENTER.offset(c[0], 0, c[1]));
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, CENTER.offset(c[0], 1, c[1]));
        }
        TileInfusionMatrix matrix = helper.getBlockEntity(CENTER.above(2));
        helper.assertTrue(matrix.validLocation(), "the matrix must accept the altar");
        return matrix;
    }

    /** Two pedestals facing each other across the matrix. */
    private static void pair(GameTestHelper helper, Block pedestal) {
        for (BlockPos pos : List.of(CENTER.east(4), CENTER.west(4))) helper.setBlock(pos, pedestal);
    }

    private static void check(GameTestHelper helper, TileInfusionMatrix matrix, int delay, float cost, float stability) {
        matrix.findPedestals();
        helper.assertValueEqual(matrix.getCountDelay(), delay, "ticks per step");
        helper.assertTrue(Math.abs(matrix.costMult - cost) < 1.0e-4f, "cost must be " + cost + ", was " + matrix.costMult);
        helper.assertTrue(Math.abs(matrix.stabilityReplenish - stability) < 1.0e-4f, "stability must be " + stability + ", was " + matrix.stabilityReplenish);
    }
}
