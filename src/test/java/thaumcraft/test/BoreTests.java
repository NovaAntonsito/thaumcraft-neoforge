package thaumcraft.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.registry.TCEntities;

/** Game tests of the arcane bore: ./gradlew runGameTestServer. They mostly dig up, away from the other arenas. */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class BoreTests {
    private static final String ARENA = "arena";
    private static final BlockPos AT = new BlockPos(4, 2, 7);
    private static final BlockPos ROCK = AT.above(3);

    /** Even with a pickaxe that breaks 3x3 by hand. */
    @GameTest(template = ARENA, batch = "bore_vis", timeoutTicks = 200)
    public static void oneVisDigsFourBlocksIntoTheChest(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        EnumInfusionEnchantment.addInfusionEnchantment(pick, EnumInfusionEnchantment.DESTRUCTIVE, 1);
        // With more than it can hold it takes nothing from the aura.
        EntityArcaneBore bore = bore(helper, pick, null, 50.0f);
        rock(helper, Blocks.STONE);
        helper.setBlock(AT.south(), Blocks.CHEST);
        power(helper);
        helper.assertTrue(bore.getDigRadius() == 6 && bore.getDigDepth() == 48, "radius " + bore.getDigRadius() + ", depth " + bore.getDigDepth());
        helper.runAfterDelay(100, () -> {
            int dug = 18 - left(helper, Blocks.STONE);
            helper.assertTrue(dug >= 4 && dug < 18, "blocks dug: " + dug);
            helper.assertTrue(bore.getCharge() == 50.0f - dug / 4.0f, "vis left: " + bore.getCharge() + " after " + dug);
            ChestBlockEntity chest = helper.getBlockEntity(AT.south());
            helper.assertTrue(chest.countItem(Items.COBBLESTONE) == dug, "cobblestone in the chest: " + chest.countItem(Items.COBBLESTONE));
            helper.assertTrue(pick.getDamageValue() == 0, "the pickaxe lasts 50 blocks per use");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, batch = "bore_wear", timeoutTicks = 100)
    public static void thePickaxeWearsButNeverBreaks(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(pick.getMaxDamage() - 2);
        EntityArcaneBore bore = bore(helper, pick, null, 5.0f);
        CompoundTag tag = new CompoundTag();
        bore.addAdditionalSaveData(tag);
        tag.putInt("dug", 49);
        bore.readAdditionalSaveData(tag);
        helper.assertTrue(bore.getFacing() == Direction.UP && bore.getCharge() == 5.0f, "facing and vis are saved");
        rock(helper, Blocks.STONE);
        power(helper);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(left(helper, Blocks.STONE) == 17, "it stops after the block that wears it out, left: " + left(helper, Blocks.STONE));
            helper.assertTrue(bore.isWornOut() && !bore.getMainHandItem().isEmpty(), "the pickaxe stays");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, batch = "bore_ahead", timeoutTicks = 200)
    public static void itDigsAheadOverTheWholeFace(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        owner.setYRot(Direction.EAST.toYRot());
        helper.assertTrue(TurretTests.place(helper, owner, new ItemStack(ConfigItems.turretBore.get()), AT.below()).consumesAction(), "it must be placed");
        EntityArcaneBore bore = helper.getEntities(TCEntities.ARCANE_BORE.get()).getFirst();
        helper.assertTrue(bore.getFacing() == Direction.EAST, "it faces where its owner looks: " + bore.getFacing());
        bore.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_PICKAXE));
        BlockPos wall = AT.east(3);
        BlockPos.betweenClosed(wall.offset(0, 0, -2), wall.offset(0, 2, 2)).forEach(p -> helper.setBlock(p, Blocks.GLASS));
        bore.setCharge(50.0f);
        power(helper);
        helper.runAfterDelay(150, () -> {
            int dug = 0;
            for (BlockPos p : BlockPos.betweenClosed(wall.offset(0, 0, -2), wall.offset(0, 2, 2))) {
                if (helper.getBlockState(p).isAir()) ++dug;
            }
            helper.assertTrue(dug >= 4, "glass dug: " + dug);
            helper.assertTrue(helper.getBlockState(wall).isAir(), "straight ahead too");
            helper.assertTrue(TurretTests.dropped(helper, Items.GLASS) == 0, "glass drops nothing without silk touch");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, batch = "bore_protected", timeoutTicks = 200)
    public static void itLeavesProtectedBlocks(GameTestHelper helper) {
        bore(helper, new ItemStack(Items.IRON_PICKAXE), null, 5.0f);
        rock(helper, Blocks.STONE);
        power(helper);
        BlockPos safe = helper.absolutePos(ROCK);
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (event.getLevel() == helper.getLevel() && event.getPos().equals(safe)) event.setCanceled(true);
        });
        helper.runAfterDelay(150, () -> {
            helper.assertBlockPresent(Blocks.STONE, ROCK);
            helper.assertTrue(left(helper, Blocks.STONE) < 14, "it goes on with the rest, left: " + left(helper, Blocks.STONE));
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, batch = "bore_signal", timeoutTicks = 200)
    public static void onlyWithASignalOrOnAnUnpoweredRail(GameTestHelper helper) {
        EntityArcaneBore bore = bore(helper, new ItemStack(Items.IRON_PICKAXE), null, 0.0f);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!bore.isActive(), "off without a signal");
            power(helper);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(bore.isActive(), "on with it");
            helper.setBlock(AT.below().north(), Blocks.STONE);
            helper.setBlock(AT, ConfigBlocks.activatorRail.get());
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(bore.isActive(), "an unpowered rail switches it on");
            helper.setBlock(AT.north(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(!bore.isActive(), "a powered one off");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void itsOwnersHitsTurnItAndPickItUp(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        EntityArcaneBore bore = bore(helper, new ItemStack(Items.IRON_PICKAXE), owner, 0.0f);
        owner.setPos(bore.getX() - 3.0, bore.getY(), bore.getZ());
        owner.setYRot(Direction.EAST.toYRot());
        bore.hurt(helper.getLevel().damageSources().playerAttack(owner), 5.0f);
        helper.assertTrue(bore.getFacing() == Direction.WEST, "it must face its owner: " + bore.getFacing());
        helper.assertTrue(bore.getHealth() == bore.getMaxHealth(), "without harm");
        bore.hurt(helper.getLevel().damageSources().playerAttack(other), 5.0f);
        helper.assertTrue(bore.getFacing() == Direction.WEST && bore.getHealth() < bore.getMaxHealth(), "a stranger harms it");
        owner.setShiftKeyDown(true);
        bore.interact(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(bore.isRemoved() && TurretTests.dropped(helper, ConfigItems.turretBore.get()) == 1
                && TurretTests.dropped(helper, Items.IRON_PICKAXE) == 1, "its owner takes it with its pickaxe");
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void theBoreRecipeLoads(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Thaumcraft.id("infusion/arcanebore")).isPresent(), "no recipe");
        helper.succeed();
    }

    // ---- Helpers ----

    /** A bore that digs up. */
    private static EntityArcaneBore bore(GameTestHelper helper, ItemStack pick, Player owner, float vis) {
        EntityArcaneBore bore = TurretTests.turret(helper, TCEntities.ARCANE_BORE.get(), owner, 0);
        bore.setItemInHand(InteractionHand.MAIN_HAND, pick);
        bore.setFacing(Direction.UP);
        bore.setCharge(vis);
        return bore;
    }

    /** Next to the block under it. */
    private static void power(GameTestHelper helper) {
        helper.setBlock(AT.below().north(), Blocks.REDSTONE_BLOCK);
    }

    /** 3 x 3 x 2 over it. */
    private static Iterable<BlockPos> rock() {
        return BlockPos.betweenClosed(ROCK.offset(-1, 0, -1), ROCK.offset(1, 1, 1));
    }

    private static void rock(GameTestHelper helper, Block block) {
        rock().forEach(p -> helper.setBlock(p, block));
    }

    private static int left(GameTestHelper helper, Block block) {
        int left = 0;
        for (BlockPos p : rock()) {
            if (helper.getBlockState(p).is(block)) ++left;
        }
        return left;
    }
}
