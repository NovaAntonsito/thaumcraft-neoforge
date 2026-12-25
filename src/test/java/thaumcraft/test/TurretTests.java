package thaumcraft.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockActivatorRail;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;
import thaumcraft.common.registry.TCEntities;

/** Game tests of the automated crossbows and the arcane activator rail: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class TurretTests {
    private static final String ARENA = "arena";
    private static final BlockPos AT = new BlockPos(4, 2, 7);

    // ---- Placing and picking up ----

    @GameTest(template = ARENA)
    public static void placedOnADispenserItStaysAndLoads(GameTestHelper helper) {
        dispenserWithArrows(helper, AT.below(), 20);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(ConfigItems.turretBasic.get(), 2);
        helper.assertTrue(place(helper, player, stack, AT.below()).consumesAction(), "it must go on top of the dispenser");
        helper.assertTrue(stack.getCount() == 1, "one item is spent");
        helper.assertTrue(!place(helper, player, stack, AT.below()).consumesAction(), "there is no room for a second one");
        helper.runAfterDelay(5, () -> {
            List<EntityTurretCrossbow> turrets = helper.getEntities(TCEntities.TURRET_BASIC.get());
            helper.assertTrue(turrets.size() == 1, "the turret must not vanish");
            EntityTurretCrossbow turret = turrets.get(0);
            helper.assertTrue(player.getUUID().equals(turret.getOwnerUUID()), "it belongs to who placed it");
            helper.assertTrue(turret.getMainHandItem().is(Items.ARROW) && turret.getMainHandItem().getCount() == 20, "it must take the arrows below");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void aDispenserLookingAsideDoesNotLoadIt(GameTestHelper helper) {
        dispenserWithArrows(helper, AT.below(), 20);
        helper.setBlock(AT.below(), helper.getBlockState(AT.below()).setValue(DispenserBlock.FACING, Direction.NORTH));
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_BASIC.get(), null, 0);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(turret.getMainHandItem().isEmpty(), "only an upward dispenser loads it");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void itsOwnerPicksItUpWithItsArrows(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_ADVANCED.get(), owner, 7);
        other.setShiftKeyDown(true);
        turret.interact(other, InteractionHand.MAIN_HAND);
        helper.assertTrue(turret.isAlive(), "a stranger cannot take it");
        owner.setShiftKeyDown(true);
        turret.interact(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(turret.isRemoved(), "its owner can");
        helper.assertTrue(dropped(helper, ConfigItems.turretAdvanced.get()) == 1 && dropped(helper, Items.ARROW) == 7, "it drops itself and its arrows");
        helper.succeed();
    }

    @GameTest(template = ARENA)
    public static void killedItDropsItsArrowsOnce(GameTestHelper helper) {
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_BASIC.get(), null, 9);
        turret.kill();
        turret.kill();
        helper.assertTrue(dropped(helper, Items.ARROW) == 9, "arrows dropped: " + dropped(helper, Items.ARROW));
        helper.succeed();
    }

    // ---- Shooting ----

    @GameTest(template = ARENA, batch = "turret_basic", timeoutTicks = 300)
    public static void theBasicOneShootsMobsAndNotAnimals(GameTestHelper helper) {
        // Its back against a wall, where the arrow would otherwise start.
        helper.setBlock(AT.west(), Blocks.STONE);
        helper.setBlock(AT.west().above(), Blocks.STONE);
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_BASIC.get(), null, 10);
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 3));
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 2, 7));
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the husk must be hit");
            helper.assertTrue(turret.getMainHandItem().getCount() < 10, "arrows are spent");
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "the cow must not be hit");
        });
    }

    @GameTest(template = ARENA, batch = "turret_advanced")
    public static void theAdvancedOneShootsWhatItIsTold(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        EntityTurretCrossbowAdvanced turret = turret(helper, TCEntities.TURRET_ADVANCED.get(), owner, 0);
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 3));
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 2, 7));
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(6, 2, 10));
        pet.setOwnerUUID(owner.getUUID());
        pet.setTame(true, false);
        check(helper, turret, "by default", List.of(husk), List.of(cow, pet, owner, stranger));
        turret.setTargetAnimal(true);
        check(helper, turret, "with animals", List.of(husk, cow), List.of(pet, owner, stranger));
        boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        helper.getLevel().getServer().setPvpAllowed(true);
        turret.setTargetPlayer(true);
        check(helper, turret, "with players", List.of(husk, cow, stranger), List.of(pet, owner));
        helper.getLevel().getServer().setPvpAllowed(false);
        check(helper, turret, "without PvP", List.of(husk, cow), List.of(pet, owner, stranger));
        turret.setTargetPlayer(true);
        helper.assertTrue(!turret.getTargetPlayer(), "without PvP players cannot be chosen");
        helper.getLevel().getServer().setPvpAllowed(pvp);
        turret.setTargetFriendly(true);
        check(helper, turret, "friendly", List.of(pet), List.of(husk, cow, owner, stranger));

        CompoundTag tag = new CompoundTag();
        turret.addAdditionalSaveData(tag);
        EntityTurretCrossbowAdvanced copy = TCEntities.TURRET_ADVANCED.get().create(helper.getLevel());
        copy.readAdditionalSaveData(tag);
        helper.assertTrue(copy.getTargetAnimal() && copy.getTargetMob() && !copy.getTargetPlayer() && copy.getTargetFriendly(), "the choice must be saved");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "turret_friendly", timeoutTicks = 300)
    public static void toldSoItReallyShootsPets(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        EntityTurretCrossbowAdvanced turret = turret(helper, TCEntities.TURRET_ADVANCED.get(), owner, 10);
        turret.setTargetAnimal(true);
        turret.setTargetFriendly(true);
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(10, 2, 7));
        pet.setOwnerUUID(owner.getUUID());
        pet.setTame(true, false);
        helper.succeedWhen(() -> helper.assertTrue(pet.getHealth() < pet.getMaxHealth(), "the pet must be hit"));
    }

    private static void check(GameTestHelper helper, EntityTurretCrossbowAdvanced turret, String when, List<LivingEntity> yes, List<LivingEntity> no) {
        yes.forEach(e -> helper.assertTrue(turret.isValidTarget(e), when + " it must shoot " + e));
        no.forEach(e -> helper.assertTrue(!turret.isValidTarget(e), when + " it must not shoot " + e));
    }

    // ---- The arcane activator rail ----

    @GameTest(template = ARENA, timeoutTicks = 60)
    public static void theRailSwitchesItOnAndOff(GameTestHelper helper) {
        helper.setBlock(AT, ConfigBlocks.activatorRail.get());
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_BASIC.get(), null, 0);
        helper.setBlock(AT.north(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getBlockState(AT).getValue(BlockActivatorRail.POWERED), "the rail must be powered");
            helper.assertTrue(turret.isNoAi(), "a powered rail switches it off");
            helper.setBlock(AT.north(), Blocks.AIR);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!turret.isNoAi(), "an unpowered one switches it back on");
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void itRidesACartOverAPoweredRail(GameTestHelper helper) {
        for (int x = 3; x <= 9; ++x) {
            helper.setBlock(new BlockPos(x, 2, 7), Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, RailShape.EAST_WEST));
        }
        BlockPos middle = new BlockPos(6, 2, 7);
        helper.setBlock(middle, ConfigBlocks.activatorRail.get().defaultBlockState().setValue(BlockActivatorRail.SHAPE, RailShape.EAST_WEST));
        helper.setBlock(middle.below(), Blocks.REDSTONE_BLOCK);
        AbstractMinecart cart = helper.spawn(EntityType.MINECART, AT);
        EntityTurretCrossbow turret = turret(helper, TCEntities.TURRET_BASIC.get(), null, 0);
        turret.startRiding(cart, true);
        cart.setDeltaMovement(0.3, 0.0, 0.0);
        helper.succeedWhen(() -> {
            helper.assertTrue(cart.getX() > helper.absoluteVec(new Vec3(7.2, 0, 0)).x, "the cart must cross the rail");
            helper.assertTrue(turret.getVehicle() == cart, "the rail must not throw it out");
            helper.assertTrue(turret.isNoAi(), "the rail must switch it off");
        });
    }

    /** Eight rails away, up a slope, and no further. */
    @GameTest(template = ARENA)
    public static void theSignalRunsAlongTheRails(GameTestHelper helper) {
        for (int x = 2; x <= 12; ++x) {
            int y = x < 5 ? 2 : 3;
            if (y == 3) helper.setBlock(new BlockPos(x, 2, 7), Blocks.STONE);
            helper.setBlock(new BlockPos(x, y, 7), ConfigBlocks.activatorRail.get().defaultBlockState()
                    .setValue(BlockActivatorRail.SHAPE, x == 4 ? RailShape.ASCENDING_EAST : RailShape.EAST_WEST));
        }
        helper.setBlock(new BlockPos(2, 2, 6), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            for (int x = 2; x <= 12; ++x) {
                boolean powered = helper.getBlockState(new BlockPos(x, x < 5 ? 2 : 3, 7)).getValue(BlockActivatorRail.POWERED);
                helper.assertTrue(powered == (x <= 10), "rail " + x + " powered: " + powered);
            }
            helper.succeed();
        });
    }

    // ---- Recipes ----

    @GameTest(template = ARENA)
    public static void theRecipesLoad(GameTestHelper helper) {
        for (String id : List.of("arcane/automatedcrossbow", "arcane/advancedcrossbow", "arcane/activatorrail", "infusion/mindbiothaumic")) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Thaumcraft.id(id)).isPresent(), "no recipe " + id);
        }
        helper.succeed();
    }

    // ---- Helpers ----

    static <T extends EntityOwnedConstruct> T turret(GameTestHelper helper, EntityType<T> type, Player owner, int arrows) {
        T turret = type.create(helper.getLevel());
        turret.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        turret.setValidSpawn();
        if (owner != null) {
            turret.setOwned(true);
            turret.setOwnerId(owner.getUUID());
        }
        if (arrows > 0) {
            turret.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ARROW, arrows));
        }
        helper.getLevel().addFreshEntity(turret);
        return turret;
    }

    static InteractionResult place(GameTestHelper helper, Player player, ItemStack stack, BlockPos on) {
        BlockPos pos = helper.absolutePos(on);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), Direction.UP, pos, false)));
    }

    static int dropped(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void dispenserWithArrows(GameTestHelper helper, BlockPos pos, int arrows) {
        helper.setBlock(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        ((DispenserBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos))).setItem(3, new ItemStack(Items.ARROW, arrows));
    }
}
