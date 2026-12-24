package thaumcraft.test;

import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;

/** Game tests of the workbench charger: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class WorkbenchChargerTests {
    private static final String ARENA = "arena";
    private static final BlockPos BENCH = new BlockPos(7, 2, 7);

    /** Sets the vis of the 3x3 chunks around the workbench, the middle one being index 4. */
    private static void setVis(GameTestHelper helper, float... vis) {
        for (int i = 0; i < 9; ++i) {
            chunk(helper, i).setVis(vis[i]);
        }
    }

    private static AuraChunk chunk(GameTestHelper helper, int i) {
        Level level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BENCH).offset((i / 3 - 1) * 16, 0, (i % 3 - 1) * 16);
        level.getChunk(pos);
        AuraChunk chunk = AuraHandler.getAuraChunk(level.dimension(), pos.getX() >> 4, pos.getZ() >> 4);
        helper.assertTrue(chunk != null, "no aura in chunk " + i);
        return chunk;
    }

    private static float total(GameTestHelper helper) {
        float total = 0.0f;
        for (int i = 0; i < 9; ++i) {
            total += chunk(helper, i).getVis();
        }
        return total;
    }

    private static void near(GameTestHelper helper, float expected, float actual, String what) {
        helper.assertTrue(Math.abs(expected - actual) < 0.05f, what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = ARENA, batch = "charger_workbench")
    public static void workbenchUsesTheChunksAround(GameTestHelper helper) {
        helper.setBlock(BENCH, ConfigBlocks.arcaneWorkbench.get());
        TileArcaneWorkbench tile = helper.getBlockEntity(BENCH);
        setVis(helper, 10.6f, 10.6f, 10.6f, 10.6f, 50.6f, 10.6f, 10.6f, 10.6f, 10.6f);

        tile.getAura();
        helper.assertTrue(tile.auraVisServer == 50, "alone it reads its chunk, got " + tile.auraVisServer);
        tile.spendAura(20);
        near(helper, 30.6f, chunk(helper, 4).getVis(), "alone it drains its chunk");
        near(helper, 10.6f, chunk(helper, 0).getVis(), "alone it leaves the others");

        helper.setBlock(BENCH.above(), ConfigBlocks.arcaneWorkbenchCharger.get());
        tile.getAura();
        helper.assertTrue(tile.auraVisServer == 115, "with the charger it adds the 9 chunks with decimals, got " + tile.auraVisServer);
        tile.spendAura(100);
        near(helper, 15.4f, total(helper), "it takes exactly the cost");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "charger_low")
    public static void chunksWithLittleVisPayToo(GameTestHelper helper) {
        helper.setBlock(BENCH, ConfigBlocks.arcaneWorkbench.get());
        helper.setBlock(BENCH.above(), ConfigBlocks.arcaneWorkbenchCharger.get());
        TileArcaneWorkbench tile = helper.getBlockEntity(BENCH);

        setVis(helper, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f, 0.9f);
        tile.spendAura(5);
        near(helper, 3.1f, total(helper), "fractions count as paid");

        setVis(helper, 0, 0, 0, 0, 0, 0, 0, 0, 250);
        tile.spendAura(200);
        near(helper, 50.0f, total(helper), "one full chunk pays for all");

        setVis(helper, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        tile.spendAura(200);
        near(helper, 0.0f, total(helper), "without vis it ends");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "charger_focal")
    public static void focalManipulatorUsesTheChunksAround(GameTestHelper helper) {
        helper.setBlock(BENCH, ConfigBlocks.wandWorkbench.get());
        TileFocalManipulator tile = helper.getBlockEntity(BENCH);
        setVis(helper, 10, 10, 10, 10, 1, 10, 10, 10, 10);
        near(helper, 1.0f, tile.spendAura(20.0f), "alone it only has its chunk");

        helper.setBlock(BENCH.above(), ConfigBlocks.arcaneWorkbenchCharger.get());
        near(helper, 20.0f * 8 / 9, tile.spendAura(20.0f), "a ninth from each chunk that has vis");
        near(helper, 80.0f - 20.0f * 8 / 9, total(helper), "it takes what it returns");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "charger_block")
    public static void needsAWorkbenchBelowAndOpensIt(GameTestHelper helper) {
        BlockPos top = BENCH.above();
        var charger = ConfigBlocks.arcaneWorkbenchCharger.get();
        helper.setBlock(BENCH, ConfigBlocks.plankGreatwood.get());
        helper.assertTrue(!charger.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(top)), "it must not stay on planks");

        helper.setBlock(BENCH, ConfigBlocks.arcaneWorkbench.get());
        helper.setBlock(top, charger);
        MenuProvider[] opened = new MenuProvider[1];
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "charger_test")) {
            @Override
            public OptionalInt openMenu(MenuProvider menu, Consumer<RegistryFriendlyByteBuf> extraData) {
                opened[0] = menu;
                return OptionalInt.empty();
            }
        };
        helper.useBlock(top, player);
        helper.assertTrue(opened[0] != null && opened[0].createMenu(1, player.getInventory(), player) instanceof ContainerArcaneWorkbench,
                "the charger must open the workbench");

        helper.destroyBlock(BENCH);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(charger, top);
            helper.assertItemEntityPresent(charger.asItem(), top, 3.0);
        });
    }

    @GameTest(template = ARENA, batch = "charger_block")
    public static void theRecipeLoads(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(Thaumcraft.id("arcane/workbenchcharger"));
        helper.assertTrue(recipe.isPresent(), "missing recipe");
        helper.assertTrue(recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(ConfigBlocks.arcaneWorkbenchCharger.get().asItem()), "wrong result");
        helper.succeed();
    }
}
