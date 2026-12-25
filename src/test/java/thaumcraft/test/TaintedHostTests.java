package thaumcraft.test;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thaumcraft.Thaumcraft;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedBrainyZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCreeper;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedCultist;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEldritchCrab;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEnderman;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEndermite;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedEvoker;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedFlier;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHusk;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedInhabitedZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedLarva;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPhantom;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedPillager;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSilverfish;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSkeleton;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSlime;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSpider;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVex;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedVindicator;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombie;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedZombieVillager;
import thaumcraft.common.entities.monster.tainted.host.TaintedHosts;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.registry.TCEntities;
import thaumcraft.common.registry.TCMobEffects;
import thaumcraft.common.taint.TaintBrood;
import thaumcraft.common.taint.TaintColony;

/** Game tests of the tainted hosts: ./gradlew runGameTestServer */
@GameTestHolder(Thaumcraft.MODID)
@PrefixGameTestTemplate(false)
public class TaintedHostTests {
    private static final String ARENA = "arena";
    private static final Vec3 HOST_AT = new Vec3(3.5, 2.0, 7.5);
    private static final Vec3 VICTIM_AT = new Vec3(8.0, 2.0, 7.5);

    // ---- Conversion ----

    @GameTest(template = ARENA, batch = "taint_far")
    public static void farFromSeedsMobsStayThemselves(GameTestHelper helper) {
        helper.getLevel().getEntities(TCEntities.TAINT_SEED.get(), e -> true).forEach(e -> e.discard());
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        EntityUtils.makeTainted(zombie);
        helper.assertTrue(zombie.isAlive() && EntityUtils.getChampionMod(zombie) == 13, "far from seeds the zombie must stay, with the old modifier");
        helper.assertTrue(TaintedHosts.create(helper.getLevel(), EntityType.ZOMBIE, 0) == null, "tier 0 has no hosts");
        helper.assertTrue(TaintedHosts.create(helper.getLevel(), EntityType.COW, 3) == null, "a cow has no host");
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void nearASeedMobsTurnIntoTheirHosts(GameTestHelper helper) {
        withSeed(helper, () -> {
            convertAndCheck(helper, EntityType.ZOMBIE, TCEntities.TAINTED_ZOMBIE.get(), 25.0f);
            convertAndCheck(helper, EntityType.SILVERFISH, TCEntities.TAINTED_SILVERFISH.get(), 10.0f);
            convertAndCheck(helper, EntityType.SPIDER, TCEntities.TAINTED_SPIDER.get(), 20.0f);
            convertAndCheck(helper, EntityType.HUSK, TCEntities.TAINTED_HUSK.get(), 25.0f);
            convertAndCheck(helper, EntityType.SKELETON, TCEntities.TAINTED_SKELETON.get(), 25.0f);
            convertAndCheck(helper, EntityType.ENDERMITE, TCEntities.TAINTED_ENDERMITE.get(), 10.0f);
        });
    }

    /** The hosts of tier 2 need an infestation of tier 2. */
    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void tierTwoHostsWaitForTierTwo(GameTestHelper helper) {
        withSeed(helper, () -> {
            for (EntityType<? extends Mob> type : java.util.List.of(EntityType.ZOMBIE_VILLAGER, EntityType.CREEPER, EntityType.PHANTOM, EntityType.PILLAGER,
                    TCEntities.BRAINY_ZOMBIE.get(), TCEntities.INHABITED_ZOMBIE.get())) {
                Mob mob = helper.spawnWithNoFreeWill(type, new BlockPos(5, 2, 5));
                EntityUtils.makeTainted(mob);
                helper.assertTrue(mob.isAlive() && EntityUtils.getChampionMod(mob) == 13, type + " must stay itself at tier 1");
                mob.discard();
            }
            thaumcraft.common.blocks.world.taint.TaintHelper.addTaintSeed(helper.getLevel(), helper.absolutePos(new BlockPos(12, 2, 12)), 2);
            convertAndCheck(helper, EntityType.ZOMBIE_VILLAGER, TCEntities.TAINTED_ZOMBIE_VILLAGER.get(), 30.0f);
            convertAndCheck(helper, EntityType.CREEPER, TCEntities.TAINTED_CREEPER.get(), 30.0f);
            convertAndCheck(helper, EntityType.PHANTOM, TCEntities.TAINTED_PHANTOM.get(), 30.0f);
            convertAndCheck(helper, EntityType.PILLAGER, TCEntities.TAINTED_PILLAGER.get(), 36.0f);
            convertAndCheck(helper, TCEntities.BRAINY_ZOMBIE.get(), TCEntities.TAINTED_BRAINY_ZOMBIE.get(), 38.0f);
            convertAndCheck(helper, TCEntities.INHABITED_ZOMBIE.get(), TCEntities.TAINTED_INHABITED_ZOMBIE.get(), 45.0f);
            helper.assertTrue(helper.getEntities(TCEntities.ELDRITCH_CRAB.get()).isEmpty(), "the crab must not come out when the husk turns");
            for (int size : new int[] { 1, 2, 4 }) {
                net.minecraft.world.entity.monster.Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, new BlockPos(5, 2, 5));
                slime.setSize(size, true);
                EntityUtils.makeTainted(slime);
                helper.assertTrue(slime.isRemoved() == (size == 4), "only big slimes turn, not one of size " + size);
                slime.discard();
            }
            helper.assertEntitiesPresent(TCEntities.TAINTED_SLIME.get(), 1);
            helper.assertTrue(helper.getEntities(EntityType.SLIME).isEmpty(), "the slime must not split when it turns");
        });
    }

    /** Those of tier 3 need an infestation of tier 3. Both cultists turn into the same one. */
    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void tierThreeHostsWaitForTierThree(GameTestHelper helper) {
        withSeed(helper, () -> {
            BlockPos at = helper.absolutePos(new BlockPos(12, 2, 12));
            thaumcraft.common.blocks.world.taint.TaintHelper.addTaintSeed(helper.getLevel(), at, 2);
            for (EntityType<? extends Mob> type : TIER_THREE) {
                Mob mob = helper.spawnWithNoFreeWill(type, new BlockPos(5, 2, 5));
                helper.assertTrue(!TaintedHosts.canConvert(mob), type + " must stay itself at tier 2");
                mob.discard();
            }
            thaumcraft.common.blocks.world.taint.TaintHelper.addTaintSeed(helper.getLevel(), at, 3);
            convertAndCheck(helper, EntityType.ENDERMAN, TCEntities.TAINTED_ENDERMAN.get(), 80.0f);
            convertAndCheck(helper, EntityType.EVOKER, TCEntities.TAINTED_EVOKER.get(), 48.0f);
            convertAndCheck(helper, EntityType.VEX, TCEntities.TAINTED_VEX.get(), 28.0f);
            convertAndCheck(helper, EntityType.VINDICATOR, TCEntities.TAINTED_VINDICATOR.get(), 48.0f);
            convertAndCheck(helper, TCEntities.CULTIST_KNIGHT.get(), TCEntities.TAINTED_CULTIST.get(), 60.0f);
            convertAndCheck(helper, TCEntities.CULTIST_CLERIC.get(), TCEntities.TAINTED_CULTIST.get(), 60.0f);
            convertAndCheck(helper, TCEntities.ELDRITCH_CRAB.get(), TCEntities.TAINTED_ELDRITCH_CRAB.get(), 40.0f);
        });
    }

    private static final java.util.List<EntityType<? extends Mob>> TIER_THREE = java.util.List.of(EntityType.ENDERMAN, EntityType.EVOKER, EntityType.VEX,
            EntityType.VINDICATOR, TCEntities.CULTIST_KNIGHT.get(), TCEntities.CULTIST_CLERIC.get(), TCEntities.ELDRITCH_CRAB.get());

    private static void convertAndCheck(GameTestHelper helper, EntityType<? extends Mob> from, EntityType<? extends EntityTaintedHost> to, float health) {
        Mob mob = helper.spawnWithNoFreeWill(from, new BlockPos(5, 2, 5));
        mob.setCustomName(Component.literal("Bob"));
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        EntityUtils.makeTainted(mob);
        helper.assertTrue(mob.isRemoved(), from + " must be replaced");
        helper.assertEntitiesPresent(to, 1);
        EntityTaintedHost host = helper.getEntities(to).get(0);
        helper.assertTrue(host.getHealth() == health, to + " health is " + host.getHealth());
        helper.assertTrue(host.hasCustomName() && host.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "name and gear must carry over");
        host.discard();
    }

    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void mobsWithoutAHostKeepTheOldModifier(GameTestHelper helper) {
        withSeed(helper, () -> {
            Mob creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(5, 2, 5));
            EntityUtils.makeTainted(creeper);
            helper.assertTrue(creeper.isAlive() && EntityUtils.getChampionMod(creeper) == 13, "the creeper must stay, with the old modifier");
            Mob baby = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(9, 2, 9));
            baby.setBaby(true);
            EntityUtils.makeTainted(baby);
            helper.assertTrue(baby.isAlive() && EntityUtils.getChampionMod(baby) == 13, "a baby zombie must stay, with the old modifier");
        });
    }

    /** The killing blow on an infected mob: it turns, and leaves neither a corpse nor drops of the original. */
    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void theKillingBlowTurnsWithoutDrops(GameTestHelper helper) {
        withSeed(helper, () -> {
            for (EntityType<? extends Mob> type : java.util.List.of(EntityType.SPIDER, EntityType.ZOMBIE)) {
                int turned = 0;
                for (int i = 0; i < 40; i++) {
                    Mob mob = helper.spawnWithNoFreeWill(type, new BlockPos(5, 2, 5));
                    mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
                    mob.setGuaranteedDrop(EquipmentSlot.MAINHAND);
                    mob.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 200));
                    mob.setHealth(1.5f);
                    mob.hurt(helper.getLevel().damageSources().generic(), 5.0f);
                    if (mob.isRemoved()) {
                        turned++;
                        helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "the turned " + type + " dropped something");
                    }
                    helper.getEntities(EntityType.ITEM).forEach(ItemEntity::discard);
                    mob.discard();
                }
                int hosts = type == EntityType.SPIDER ? helper.getEntities(TCEntities.TAINTED_SPIDER.get()).size()
                        : helper.getEntities(TCEntities.TAINTED_ZOMBIE.get()).size();
                helper.assertTrue(turned > 5 && turned < 35, type + " turned " + turned + " times in 40, about half expected");
                helper.assertTrue(hosts == turned, "one host for each " + type + ": " + hosts + " of " + turned);
            }
            clear(helper);
        });
    }

    @GameTest(template = ARENA, batch = "taint_near_slow", timeoutTicks = 900)
    public static void zombiesStandingOnTaintTurn(GameTestHelper helper) {
        spawnSeed(helper);
        helper.setBlock(new BlockPos(5, 1, 5), ConfigBlocks.taintRock.get());
        for (int i = 0; i < 6; i++) {
            Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            zombie.setNoAi(true);
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(!helper.getEntities(TCEntities.TAINTED_ZOMBIE.get()).isEmpty(), "no zombie has turned yet");
            clear(helper);
        });
    }

    /** What the taint structures bring comes out as a host if the mob has one, and as the old tainted mob if not. */
    @GameTest(template = ARENA, batch = "taint_near", timeoutTicks = 60)
    public static void theBroodIsMadeOfHosts(GameTestHelper helper) {
        withSeed(helper, () -> {
            java.util.Set<EntityType<?>> seen = new java.util.HashSet<>();
            for (int i = 0; i < 40; i++) {
                Mob mob = TaintBrood.crawlOut(helper.getLevel(), helper.absolutePos(new BlockPos(5, 2, 5)));
                helper.assertTrue(mob != null && mob.isAlive() && mob.getPersistentData().getInt(TaintBrood.TIER_TAG) == 1, "a mob of tier 1 must come out");
                helper.assertTrue(TaintColony.isRoaming(mob), mob.getType() + " must count for the cap");
                helper.assertTrue(mob instanceof EntityTaintedHost && mob.getMaxHealth() == 10.0f, mob.getType() + " must be a host with its own health");
                seen.add(mob.getType());
                mob.discard();
            }
            helper.assertTrue(seen.equals(java.util.Set.of(TCEntities.TAINTED_SILVERFISH.get(), TCEntities.TAINTED_ENDERMITE.get())), "came out: " + seen);
            for (EntityType<? extends Mob> type : TIER_THREE) {
                helper.assertTrue(!(TaintBrood.create(helper.getLevel(), type, 2) instanceof EntityTaintedHost), type + " has no host at tier 2");
                helper.assertTrue(TaintBrood.create(helper.getLevel(), type, 3) instanceof EntityTaintedHost, type + " must be born as a host at tier 3");
            }
            for (EntityType<? extends Mob> type : java.util.List.of(EntityType.ZOMBIE_VILLAGER, EntityType.SLIME, EntityType.CREEPER,
                    EntityType.PHANTOM, EntityType.PILLAGER, TCEntities.BRAINY_ZOMBIE.get(), TCEntities.INHABITED_ZOMBIE.get())) {
                helper.assertTrue(!(TaintBrood.create(helper.getLevel(), type, 1) instanceof EntityTaintedHost), type + " has no host at tier 1");
                helper.assertTrue(TaintBrood.create(helper.getLevel(), type, 2) instanceof EntityTaintedHost, type + " must be born as a host at tier 2");
            }
            for (EntityType<? extends Mob> type : java.util.List.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.SKELETON, EntityType.SPIDER)) {
                helper.assertTrue(TaintBrood.create(helper.getLevel(), type, 1) instanceof EntityTaintedHost, type + " must be born as a host");
            }
        });
    }

    private static void spawnSeed(GameTestHelper helper) {
        EntityTaintSeed seed = helper.spawn(TCEntities.TAINT_SEED.get(), new BlockPos(12, 2, 12));
        seed.setNoAi(true);
        thaumcraft.common.blocks.world.taint.TaintHelper.addTaintSeed(helper.getLevel(), seed.blockPosition(), 1);
    }

    private static void withSeed(GameTestHelper helper, Runnable test) {
        spawnSeed(helper);
        helper.runAfterDelay(5, () -> {
            test.run();
            clear(helper);
            helper.succeed();
        });
    }

    private static void clear(GameTestHelper helper) {
        helper.killAllEntitiesOfClass(Mob.class);
    }

    // ---- Attacks ----

    /** What happened to the victim during an attack. */
    private static final class Watch {
        int ticks;
        int firstDamage = -1;
        int hits;
        double highest;
        boolean held;
        boolean special;
        boolean done;
        float lastHealth;
        boolean warned;
    }

    /**
     * Puts a host in front of a victim that does nothing, waits for the special attack to run whole, and hands over what
     * happened. each runs every tick, before looking.
     */
    private static <T extends EntityTaintedHost> void duel(GameTestHelper helper, EntityType<T> type, Consumer<T> each, LivingEntity victim,
            java.util.function.BiConsumer<T, Watch> check) {
        T host = helper.spawn(type, HOST_AT);
        onlySpecial(host);
        Watch w = new Watch();
        w.lastHealth = victim.getHealth();
        helper.onEachTick(() -> {
            if (w.done) {
                return;
            }
            host.setTarget(victim);
            each.accept(host);
            if (host.getPhase() != EntityTaintedHost.IDLE) {
                w.special = true;
                w.ticks++;
            } else if (w.special) {
                w.done = true;
                check.accept(host, w);
                helper.succeed();
                return;
            }
            if (victim.getHealth() < w.lastHealth) {
                w.hits++;
                if (w.firstDamage < 0) {
                    w.firstDamage = w.ticks;
                }
            }
            w.lastHealth = victim.getHealth();
            w.highest = Math.max(w.highest, victim.getY() - helper.absoluteVec(VICTIM_AT).y);
            w.held |= victim.hasEffect(TCMobEffects.TAINT_HOLD);
        });
    }

    /** Leaves a host with its special attack alone: no bites in between, nor walks out of its reach, nor targets of its own. */
    private static void onlySpecial(EntityTaintedHost host) {
        host.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal
                || g instanceof net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal
                || g instanceof EntityTaintedFlier.SwoopGoal);
        host.targetSelector.removeAllGoals(g -> true);
    }

    private static Mob victim(GameTestHelper helper) {
        Mob victim = helper.spawnWithNoFreeWill(EntityType.VILLAGER, VICTIM_AT);
        victim.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
        victim.setHealth(100.0f);
        return victim;
    }

    private static void near(GameTestHelper helper, String what, double value, double from, double to) {
        Thaumcraft.LOGGER.info("[host test] {}: {}", what, value);
        helper.assertTrue(value >= from && value <= to, what + " is " + value + ", expected " + from + " to " + to);
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void zombieEmbraceCatchesWhoStays(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_ZOMBIE.get(), z -> { }, victim, (z, w) -> {
            near(helper, "zombie first damage tick", w.firstDamage, EntityTaintedZombie.WARN_TICKS, 45);
            near(helper, "zombie chews", w.hits, 4, 4);
            near(helper, "zombie damage", 100.0f - victim.getHealth(), 7, 10);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
            near(helper, "zombie spit distance", victim.distanceTo(z), 2.0, 9.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void zombieEmbraceMissesWhoStepsAside(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] staggered = new boolean[1];
        duel(helper, TCEntities.TAINTED_ZOMBIE.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.0);
            }
            staggered[0] |= z.getPhase() == EntityTaintedZombie.STAGGER;
        }, victim, (z, w) -> {
            near(helper, "zombie hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(staggered[0], "it must stagger after missing");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void spiderBeatsWhoStays(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_SPIDER.get(), z -> { }, victim, (z, w) -> {
            near(helper, "spider first damage tick", w.firstDamage, 30, 36);
            near(helper, "spider hits", w.hits, 5, 5);
            near(helper, "spider damage", 100.0f - victim.getHealth(), 7, 10);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void spiderLandsOnTheMark(GameTestHelper helper) {
        Mob victim = victim(helper);
        Vec3[] mark = new Vec3[1];
        double[] off = { -1.0 };
        duel(helper, TCEntities.TAINTED_SPIDER.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && mark[0] == null) {
                mark[0] = victim.position();
            }
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 15) {
                victim.teleportTo(victim.getX() + 2.6, victim.getY(), victim.getZ() + 2.0);
            }
            if (z.getPhase() == EntityTaintedSpider.STAGGER && off[0] < 0.0) {
                off[0] = z.position().distanceTo(mark[0]);
            }
        }, victim, (z, w) -> {
            near(helper, "spider hits on a dodge", w.hits, 0, 0);
            near(helper, "spider distance from the mark on landing", off[0], 0.0, 0.6);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 500)
    public static void silverfishBurstsUnderWhoStays(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] seen = new boolean[8];
        duel(helper, TCEntities.TAINTED_SILVERFISH.get(), z -> {
            seen[z.getPhase()] = true;
            if (z.getPhase() == EntityTaintedSilverfish.TUNNEL) {
                float before = z.getHealth();
                z.hurt(helper.getLevel().damageSources().generic(), 3.0f);
                helper.assertTrue(z.getHealth() == before, "nothing must reach it underground");
            }
        }, victim, (z, w) -> {
            near(helper, "silverfish first damage tick", w.firstDamage, EntityTaintedSilverfish.WARN_TICKS + EntityTaintedSilverfish.DIG_TICKS, 110);
            near(helper, "silverfish hits", w.hits, 1, 2);
            near(helper, "silverfish launch height", w.highest, 1.5, 6.0);
            for (int i = 1; i < 8; i++) {
                helper.assertTrue(seen[i], "phase " + i + " never happened");
            }
            helper.assertTrue(!z.isUnderground(), "it must end above the ground");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 500)
    public static void silverfishMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_SILVERFISH.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX() + 2.5, victim.getY(), victim.getZ());
            }
        }, victim, (z, w) -> near(helper, "silverfish hits on a dodge", w.hits, 0, 0));
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void huskBlindsAndPushesWhoStays(GameTestHelper helper) {
        Mob victim = victim(helper);
        victim.teleportTo(victim.getX() - 1.5, victim.getY(), victim.getZ());
        double start = victim.getX();
        duel(helper, TCEntities.TAINTED_HUSK.get(), z -> {
            if (z.getPhase() == EntityTaintedHusk.BREATH && z.getPhaseTicks() == 10) {
                helper.assertTrue(victim.hasEffect(MobEffects.BLINDNESS) && victim.hasEffect(MobEffects.HUNGER), "the cloud must blind and starve");
            }
        }, victim, (z, w) -> {
            near(helper, "husk first damage tick", w.firstDamage, EntityTaintedHusk.WARN_TICKS, 36);
            near(helper, "husk hits", w.hits, 3, 4);
            near(helper, "husk damage", 100.0f - victim.getHealth(), 5.5, 8.0);
            near(helper, "husk push", victim.getX() - start, 0.8, 6.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void huskMissesWhoGetsBehind(GameTestHelper helper) {
        Mob victim = victim(helper);
        victim.teleportTo(victim.getX() - 1.5, victim.getY(), victim.getZ());
        duel(helper, TCEntities.TAINTED_HUSK.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(z.getX() - 1.5, z.getY(), z.getZ());
            }
        }, victim, (z, w) -> near(helper, "husk hits on a dodge", w.hits, 0, 0));
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void skeletonHeadBitesWhoStays(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] seen = new boolean[6];
        duel(helper, TCEntities.TAINTED_SKELETON.get(), z -> {
            seen[z.getPhase()] = true;
            if (z.getPhase() == EntityTaintedSkeleton.CLING && z.getPhaseTicks() == 5) {
                double d = z.getParts()[0].position().distanceTo(victim.getEyePosition());
                helper.assertTrue(d < 1.2, "the skull must be on the face, not " + d + " away");
            }
        }, victim, (z, w) -> {
            near(helper, "skeleton first damage tick", w.firstDamage, EntityTaintedSkeleton.WARN_TICKS, 40);
            near(helper, "skeleton bites", w.hits, 4, 4);
            near(helper, "skeleton damage", 100.0f - victim.getHealth(), 6.5, 9.0);
            helper.assertTrue(seen[EntityTaintedSkeleton.RETURN] && !seen[EntityTaintedSkeleton.STAGGER], "it must come back whole");
        });
    }

    /** Something as tall as a ducking player: the skull aimed at a standing one passes over. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void skeletonHeadPassesOverWhoDucks(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(VICTIM_AT));
        helper.getLevel().addFreshEntity(player);
        boolean[] seen = new boolean[6];
        duel(helper, TCEntities.TAINTED_SKELETON.get(), z -> {
            seen[z.getPhase()] = true;
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                player.setShiftKeyDown(true);
            }
        }, player, (z, w) -> {
            player.discard();
            near(helper, "skeleton hits on a duck", w.hits, 0, 0);
            helper.assertTrue(seen[EntityTaintedSkeleton.THROW] && seen[EntityTaintedSkeleton.STAGGER], "it must leap, miss and stagger");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hittingTheSkullBreaksTheAttack(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] seen = new boolean[6];
        duel(helper, TCEntities.TAINTED_SKELETON.get(), z -> {
            seen[z.getPhase()] = true;
            if (z.getPhase() == EntityTaintedSkeleton.CLING && z.getPhaseTicks() == 3) {
                float before = z.getHealth();
                var skull = z.getParts()[0];
                helper.assertTrue(skull.isPickable() && helper.getLevel().getEntities(victim, victim.getBoundingBox().inflate(0.6)).contains(skull),
                        "the skull must be there to be hit");
                skull.hurt(helper.getLevel().damageSources().generic(), 2.0f);
                helper.assertTrue(z.getHealth() < before, "a blow to the skull must hurt it");
            }
        }, victim, (z, w) -> {
            near(helper, "skeleton bites when hit", w.hits, 1, 1);
            helper.assertTrue(seen[EntityTaintedSkeleton.STAGGER] && !z.getParts()[0].isPickable(), "it must be stunned, with the skull back");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 600)
    public static void endermiteLarvaeClimbAndComeBack(GameTestHelper helper) {
        Mob victim = victim(helper);
        victim.teleportTo(victim.getX() - 1.0, victim.getY(), victim.getZ());
        int[] most = new int[2];
        duel(helper, TCEntities.TAINTED_ENDERMITE.get(), z -> {
            var larvae = helper.getEntities(TCEntities.TAINTED_LARVA.get());
            most[0] = Math.max(most[0], larvae.size());
            most[1] = Math.max(most[1], (int) larvae.stream().filter(l -> l.getPhase() == EntityTaintedLarva.CLING).count());
        }, victim, (z, w) -> {
            near(helper, "endermite first damage tick", w.firstDamage, EntityTaintedEndermite.WARN_TICKS + 5, 80);
            near(helper, "endermite larvae", most[0], 5, 5);
            near(helper, "endermite larvae clinging at once", most[1], 4, 5);
            near(helper, "endermite damage", 100.0f - victim.getHealth(), 5.0, 8.0);
            helper.assertTrue(z.getHealth() == z.getMaxHealth(), "it loses nothing if they all come back");
            helper.assertTrue(helper.getEntities(TCEntities.TAINTED_LARVA.get()).isEmpty(), "no larva may be left over");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 600)
    public static void killingLarvaeHurtsTheBody(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] killed = new int[1];
        duel(helper, TCEntities.TAINTED_ENDERMITE.get(), z -> {
            if (z.getPhase() == EntityTaintedEndermite.SPLIT && z.getPhaseTicks() == 8) {
                for (EntityTaintedLarva larva : helper.getEntities(TCEntities.TAINTED_LARVA.get()).subList(0, 3)) {
                    larva.hurt(helper.getLevel().damageSources().generic(), 5.0f);
                    killed[0]++;
                }
            }
        }, victim, (z, w) -> {
            near(helper, "larvae killed", killed[0], 3, 3);
            near(helper, "endermite health after losing three", z.getHealth(), 5.4, 5.6);
        });
    }

    /** Killing the body takes its larvae with it. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void larvaeDieWithTheirBody(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedEndermite body = helper.spawn(TCEntities.TAINTED_ENDERMITE.get(), HOST_AT);
        onlySpecial(body);
        boolean[] killed = new boolean[1];
        helper.onEachTick(() -> {
            body.setTarget(victim);
            if (!killed[0] && body.getPhase() == EntityTaintedEndermite.SPLIT && body.getPhaseTicks() == 10) {
                killed[0] = true;
                body.kill();
                helper.runAfterDelay(5, () -> {
                    helper.assertTrue(helper.getEntities(TCEntities.TAINTED_LARVA.get()).isEmpty(), "larvae left without a body");
                    helper.succeed();
                });
            }
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void villagerScreamShovesAndCalls(GameTestHelper helper) {
        Mob victim = victim(helper);
        victim.teleportTo(victim.getX() - 1.5, victim.getY(), victim.getZ());
        double start = victim.getX();
        EntityTaintedZombie friend = helper.spawn(TCEntities.TAINTED_ZOMBIE.get(), new Vec3(3.5, 2.0, 12.5));
        friend.goalSelector.removeAllGoals(g -> true);
        friend.targetSelector.removeAllGoals(g -> true);
        duel(helper, TCEntities.TAINTED_ZOMBIE_VILLAGER.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN) {
                helper.assertTrue(friend.getTarget() == null, "nobody has called yet");
            } else if (z.getPhase() == EntityTaintedZombieVillager.SCREAM && z.getPhaseTicks() == 10) {
                helper.assertTrue(friend.getTarget() == victim, "the scream must call the others");
                helper.assertTrue(victim.hasEffect(MobEffects.CONFUSION), "the scream must dizzy");
            }
        }, victim, (z, w) -> {
            near(helper, "villager first damage tick", w.firstDamage, EntityTaintedZombieVillager.WARN_TICKS, 34);
            near(helper, "villager waves", w.hits, 3, 4);
            near(helper, "villager damage", 100.0f - victim.getHealth(), 4.5, 7.0);
            near(helper, "villager push", victim.getX() - start, 2.0, 7.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void aWallStopsTheScream(GameTestHelper helper) {
        Mob victim = victim(helper);
        victim.teleportTo(victim.getX() - 1.5, victim.getY(), victim.getZ());
        duel(helper, TCEntities.TAINTED_ZOMBIE_VILLAGER.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                for (int y = 2; y < 5; y++) {
                    for (int d = 6; d < 9; d++) {
                        helper.setBlock(new BlockPos(5, y, d), net.minecraft.world.level.block.Blocks.STONE);
                    }
                }
            }
        }, victim, (z, w) -> near(helper, "villager hits through a wall", w.hits, 0, 0));
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void slimeSwallowsAndSpits(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] air = { 1000 };
        boolean[] inside = new boolean[1];
        duel(helper, TCEntities.TAINTED_SLIME.get(), z -> {
            air[0] = Math.min(air[0], victim.getAirSupply());
            if (z.getPhase() == EntityTaintedSlime.DIGEST && z.getPhaseTicks() == 20) {
                inside[0] = z.getBoundingBox().contains(victim.getBoundingBox().getCenter()) && z.distanceTo(victim) < 0.7;
            }
        }, victim, (z, w) -> {
            near(helper, "slime first damage tick", w.firstDamage, EntityTaintedSlime.WARN_TICKS + EntityTaintedSlime.LEAP_TICKS, 45);
            near(helper, "slime hits", w.hits, 5, 5);
            near(helper, "slime damage", 100.0f - victim.getHealth(), 8.0, 10.0);
            near(helper, "slime air left", air[0], 0, 30);
            helper.assertTrue(inside[0], "the victim must be inside while it is digested");
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "and free when spat");
            near(helper, "slime spit distance", victim.distanceTo(z), 2.0, 9.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hurtingTheSlimeMakesItSpit(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] digested = new int[1];
        duel(helper, TCEntities.TAINTED_SLIME.get(), z -> {
            if (z.getPhase() == EntityTaintedSlime.DIGEST) {
                digested[0]++;
                if (z.getPhaseTicks() == 10) {
                    z.hurt(helper.getLevel().damageSources().generic(), EntityTaintedSlime.LET_GO);
                }
            }
        }, victim, (z, w) -> near(helper, "slime ticks full when hurt", digested[0], 9, 14));
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void slimeMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_SLIME.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX() + 2.6, victim.getY(), victim.getZ() + 2.0);
            }
        }, victim, (z, w) -> near(helper, "slime hits on a dodge", w.hits, 0, 0));
    }

    /** It hops to who it wants to bite, and bites. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void slimeHopsToItsTarget(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedSlime slime = helper.spawn(TCEntities.TAINTED_SLIME.get(), HOST_AT);
        slime.targetSelector.removeAllGoals(g -> true);
        helper.onEachTick(() -> {
            slime.setSpecialCooldown(40);
            slime.setTarget(victim);
            if (victim.getHealth() < 100.0f) {
                helper.succeed();
            }
        });
    }

    /** The blast reaches as far as the mark, spares the tainted, and leaves fibres on infested land. */
    @GameTest(template = ARENA, batch = "taint_blast", timeoutTicks = 200)
    public static void creeperBlastStaysInTheMark(GameTestHelper helper) {
        spawnSeed(helper);
        Mob near = victim(helper);
        near.teleportTo(near.getX() - 2.5, near.getY(), near.getZ());
        Mob far = victim(helper);
        far.teleportTo(far.getX() + 0.7, far.getY(), far.getZ() + 1.0);
        EntityTaintedZombie friend = helper.spawn(TCEntities.TAINTED_ZOMBIE.get(), HOST_AT.add(0.0, 0.0, 2.0));
        friend.setNoAi(true);
        EntityTaintedCreeper creeper = helper.spawn(TCEntities.TAINTED_CREEPER.get(), HOST_AT);
        onlySpecial(creeper);
        int[] fuse = new int[1];
        helper.onEachTick(() -> {
            if (creeper.isAlive()) {
                creeper.setTarget(near);
                if (creeper.getPhase() == EntityTaintedHost.WARN) {
                    fuse[0]++;
                }
                return;
            }
            near(helper, "creeper fuse", fuse[0], EntityTaintedCreeper.WARN_TICKS - 1, EntityTaintedCreeper.WARN_TICKS + 1);
            near(helper, "creeper damage at 2 blocks", 100.0f - near.getHealth(), 10.0, 45.0);
            near(helper, "creeper damage out of the mark", 100.0f - far.getHealth(), 0.0, 0.0);
            helper.assertTrue(friend.getHealth() == friend.getMaxHealth(), "the blast must spare tainted mobs");
            int fibres = 0;
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(12, 5, 14))) {
                if (helper.getBlockState(pos).is(ConfigBlocks.taintFibre.get())) {
                    fibres++;
                }
            }
            near(helper, "creeper fibres", fibres, 1, 60);
            clear(helper);
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void phantomCarriesAndDrops(GameTestHelper helper) {
        Mob victim = victim(helper);
        double[] apart = new double[1];
        duel(helper, TCEntities.TAINTED_PHANTOM.get(), z -> {
            if (z.getPhase() == EntityTaintedPhantom.CAGE && z.getPhaseTicks() > 3) {
                apart[0] = Math.max(apart[0], victim.position().subtract(z.position()).horizontalDistance());
            }
        }, victim, (z, w) -> {
            near(helper, "phantom first damage tick", w.firstDamage, EntityTaintedPhantom.WARN_TICKS + EntityTaintedPhantom.DIVE_TICKS, 40);
            near(helper, "phantom hits", w.hits, 4, 5);
            near(helper, "phantom damage", 100.0f - victim.getHealth(), 6.5, 10.0);
            near(helper, "phantom height", w.highest, 3.5, 6.0);
            near(helper, "phantom victim out of the cage", apart[0], 0.0, 0.6);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void phantomMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] staggered = new boolean[1];
        duel(helper, TCEntities.TAINTED_PHANTOM.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
            staggered[0] |= z.getPhase() == EntityTaintedPhantom.STAGGER;
        }, victim, (z, w) -> {
            near(helper, "tainted_phantom hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(staggered[0], "it must stagger after missing");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hurtingThePhantomMakesItDrop(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] held = new int[1];
        duel(helper, TCEntities.TAINTED_PHANTOM.get(), z -> {
            if (z.getPhase() == EntityTaintedPhantom.CAGE) {
                held[0]++;
                if (z.getPhaseTicks() == 5) {
                    z.hurt(helper.getLevel().damageSources().generic(), EntityTaintedPhantom.LET_GO + 2.0f);
                }
            }
        }, victim, (z, w) -> {
            near(helper, "tainted_phantom ticks holding when hurt", held[0], 4, 9);
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be free");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void phantomSwoopsOnItsTarget(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedPhantom phantom = helper.spawn(TCEntities.TAINTED_PHANTOM.get(), HOST_AT);
        phantom.targetSelector.removeAllGoals(g -> true);
        double[] top = new double[1];
        helper.onEachTick(() -> {
            phantom.setSpecialCooldown(40);
            phantom.setTarget(victim);
            top[0] = Math.max(top[0], phantom.getY() - victim.getY());
            if (victim.getHealth() < 100.0f) {
                near(helper, "phantom flight height", top[0], 2.5, 7.0);
                helper.succeed();
            }
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void pillagerDragsAndGrinds(GameTestHelper helper) {
        Mob victim = victim(helper);
        double[] nearest = { 100.0 };
        duel(helper, TCEntities.TAINTED_PILLAGER.get(), z -> nearest[0] = Math.min(nearest[0], z.distanceTo(victim)), victim, (z, w) -> {
            near(helper, "pillager first damage tick", w.firstDamage, EntityTaintedPillager.WARN_TICKS, 40);
            near(helper, "pillager hits", w.hits, 4, 4);
            near(helper, "pillager damage", 100.0f - victim.getHealth(), 8.0, 10.0);
            near(helper, "pillager drags to", nearest[0], 0.8, 1.6);
            near(helper, "pillager throws to", z.distanceTo(victim), 2.0, 9.0);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void pillagerMissesWhoStepsAside(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] staggered = new boolean[1];
        duel(helper, TCEntities.TAINTED_PILLAGER.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
            staggered[0] |= z.getPhase() == EntityTaintedPillager.STAGGER;
        }, victim, (z, w) -> {
            near(helper, "tainted_pillager hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(staggered[0], "it must stagger after missing");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hurtingThePillagerCutsTheTendon(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] held = new int[1];
        duel(helper, TCEntities.TAINTED_PILLAGER.get(), z -> {
            if (z.getPhase() == EntityTaintedPillager.CLING) {
                held[0]++;
                if (z.getPhaseTicks() == 5) {
                    z.hurt(helper.getLevel().damageSources().generic(), EntityTaintedPillager.LET_GO + 2.0f);
                }
            }
        }, victim, (z, w) -> {
            near(helper, "tainted_pillager ticks holding when hurt", held[0], 4, 7);
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be free");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void brainShakesAndSlams(GameTestHelper helper) {
        Mob victim = victim(helper);
        double[] sides = new double[2];
        double z0 = victim.getZ();
        duel(helper, TCEntities.TAINTED_BRAINY_ZOMBIE.get(), z -> {
            sides[0] = Math.min(sides[0], victim.getZ() - z0);
            sides[1] = Math.max(sides[1], victim.getZ() - z0);
        }, victim, (z, w) -> {
            near(helper, "brain first damage tick", w.firstDamage, EntityTaintedBrainyZombie.WARN_TICKS + EntityTaintedBrainyZombie.LASH_TICKS, 38);
            near(helper, "brain hits", w.hits, 4, 4);
            near(helper, "brain damage", 100.0f - victim.getHealth(), 7.0, 9.0);
            near(helper, "brain lift", w.highest, 1.0, 2.0);
            near(helper, "brain swing", sides[1] - sides[0], 1.4, 3.0);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void brainMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] staggered = new boolean[1];
        duel(helper, TCEntities.TAINTED_BRAINY_ZOMBIE.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
            staggered[0] |= z.getPhase() == EntityTaintedBrainyZombie.STAGGER;
        }, victim, (z, w) -> {
            near(helper, "tainted_brainy_zombie hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(staggered[0], "it must stagger after missing");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void aBlowCutsTheNerves(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] held = new int[1];
        duel(helper, TCEntities.TAINTED_BRAINY_ZOMBIE.get(), z -> {
            if (z.getPhase() == EntityTaintedBrainyZombie.PUPPET) {
                held[0]++;
                if (z.getPhaseTicks() == 5) {
                    z.hurt(helper.getLevel().damageSources().generic(), EntityTaintedBrainyZombie.LET_GO + 2.0f);
                }
            }
        }, victim, (z, w) -> {
            near(helper, "tainted_brainy_zombie ticks holding when hurt", held[0], 4, 7);
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be free");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void crabPinsAndBites(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_INHABITED_ZOMBIE.get(), z -> { }, victim, (z, w) -> {
            near(helper, "crab first damage tick", w.firstDamage, EntityTaintedInhabitedZombie.WARN_TICKS, 40);
            near(helper, "crab hits", w.hits, 5, 5);
            near(helper, "crab damage", 100.0f - victim.getHealth(), 9.0, 11.0);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void crabMissesWhoStepsAside(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] staggered = new boolean[1];
        duel(helper, TCEntities.TAINTED_INHABITED_ZOMBIE.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
            staggered[0] |= z.getPhase() == EntityTaintedInhabitedZombie.STAGGER;
        }, victim, (z, w) -> {
            near(helper, "tainted_inhabited_zombie hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(staggered[0], "it must stagger after missing");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hittingTheCrabSendsItBack(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] held = new int[1];
        duel(helper, TCEntities.TAINTED_INHABITED_ZOMBIE.get(), z -> {
            if (z.getPhase() == EntityTaintedInhabitedZombie.CLING) {
                held[0]++;
                if (z.getPhaseTicks() == 5) {
                    helper.assertTrue(z.getParts()[0].isPickable(), "the crab must be within reach");
                    z.getParts()[0].hurt(helper.getLevel().damageSources().generic(), 1.0f);
                }
            }
        }, victim, (z, w) -> {
            near(helper, "tainted_inhabited_zombie ticks holding when hurt", held[0], 4, 7);
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be free");
        });
    }

    // ---- Tier 3 ----

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void endermanStrikesThroughThePortal(GameTestHelper helper) {
        Mob victim = victim(helper);
        double from = victim.getX();
        duel(helper, TCEntities.TAINTED_ENDERMAN.get(), z -> { }, victim, (z, w) -> {
            near(helper, "enderman first damage tick", w.firstDamage, EntityTaintedEnderman.WARN_TICKS, 42);
            near(helper, "enderman hits", w.hits, 3, 3);
            near(helper, "enderman damage", 100.0f - victim.getHealth(), 9, 13);
            near(helper, "enderman pushes towards itself", from - victim.getX(), 0.3, 2.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void endermanMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_ENDERMAN.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
        }, victim, (z, w) -> {
            near(helper, "enderman hits on a dodge", w.hits, 0, 0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void evokerMawChewsAndSpits(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_EVOKER.get(), z -> keepLarva(helper, z), victim, (z, w) -> {
            near(helper, "evoker first damage tick", w.firstDamage, EntityTaintedEvoker.WARN_TICKS, 42);
            near(helper, "evoker hits", w.hits, 3, 4);
            near(helper, "evoker damage", 100.0f - victim.getHealth(), 7, 11);
            near(helper, "evoker spits up", w.highest, 1.5, 5.0);
            helper.assertTrue(w.held && !victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be held and then let go");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void evokerMissesWhoLeavesTheCircle(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_EVOKER.get(), z -> {
            keepLarva(helper, z);
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
        }, victim, (z, w) -> {
            near(helper, "evoker hits on a dodge", w.hits, 0, 0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void hurtingTheEvokerMakesTheMawSpit(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] held = new int[1];
        duel(helper, TCEntities.TAINTED_EVOKER.get(), z -> {
            keepLarva(helper, z);
            if (z.getPhase() == EntityTaintedEvoker.MAW) {
                held[0]++;
                if (z.getPhaseTicks() == 5) {
                    z.hurt(helper.getLevel().damageSources().generic(), EntityTaintedEvoker.LET_GO + 2.0f);
                }
            }
        }, victim, (z, w) -> {
            near(helper, "evoker ticks chewing when hurt", held[0], 4, 8);
            helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "the victim must be free");
        });
    }

    /** With a larva of its own around the evoker calls no more: it uses the maw. */
    private static void keepLarva(GameTestHelper helper, EntityTaintedEvoker evoker) {
        if (helper.getEntities(TCEntities.TAINTED_VEX.get()).isEmpty()) {
            helper.spawnWithNoFreeWill(TCEntities.TAINTED_VEX.get(), new BlockPos(2, 2, 2)).setOwner(evoker);
        }
    }

    /** With none around it calls two larvae, which go for its target and wither after a while. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 1200)
    public static void evokerCallsLarvae(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedEvoker evoker = helper.spawn(TCEntities.TAINTED_EVOKER.get(), HOST_AT);
        onlySpecial(evoker);
        helper.onEachTick(() -> {
            evoker.setTarget(victim);
            victim.setHealth(100.0f);
            if (evoker.getPhase() == EntityTaintedHost.IDLE) {
                evoker.setSpecialCooldown(0);
            }
        });
        helper.succeedWhen(() -> {
            java.util.List<EntityTaintedVex> larvae = helper.getEntities(TCEntities.TAINTED_VEX.get());
            near(helper, "larvae", larvae.size(), 2, 2);
            helper.assertTrue(larvae.stream().allMatch(v -> evoker.getUUID().equals(v.getOwnerId()) && v.getTarget() == victim), "they are its own, after its target");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void vexDrillsThereAndBack(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_VEX.get(), z -> { }, victim, (z, w) -> {
            near(helper, "vex first damage tick", w.firstDamage, EntityTaintedVex.WARN_TICKS, 38);
            near(helper, "vex hits", w.hits, 2, 2);
            near(helper, "vex damage", 100.0f - victim.getHealth(), 8, 10);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void vexMissesWhoStepsAsideTwice(GameTestHelper helper) {
        Mob victim = victim(helper);
        boolean[] turned = new boolean[1];
        duel(helper, TCEntities.TAINTED_VEX.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20 || z.getPhase() == EntityTaintedVex.TURN && z.getPhaseTicks() == 14) {
                // It flies around: aside is across its way, wherever it comes from.
                Vec3 way = victim.position().subtract(z.position()).multiply(1.0, 0.0, 1.0).normalize();
                victim.teleportTo(victim.getX() - way.z * 2.0, victim.getY(), victim.getZ() + way.x * 2.0);
            }
            turned[0] |= z.getPhase() == EntityTaintedVex.TURN;
        }, victim, (z, w) -> {
            near(helper, "vex hits on a dodge", w.hits, 0, 0);
            helper.assertTrue(turned[0], "it must come back");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void vindicatorSawsDownTheLane(GameTestHelper helper) {
        Mob victim = victim(helper);
        double[] from = new double[1];
        duel(helper, TCEntities.TAINTED_VINDICATOR.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN) {
                from[0] = z.getX();
            }
        }, victim, (z, w) -> {
            near(helper, "vindicator first damage tick", w.firstDamage, EntityTaintedVindicator.WARN_TICKS, 60);
            near(helper, "vindicator hits", w.hits, 2, 4);
            near(helper, "vindicator damage", 100.0f - victim.getHealth(), 8, 17);
            near(helper, "vindicator advance", z.getX() - from[0], 4.0, 7.0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void vindicatorMissesWhoStepsAside(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_VINDICATOR.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 2.8);
            }
        }, victim, (z, w) -> {
            near(helper, "vindicator hits on a dodge", w.hits, 0, 0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void cultistBurnsWhoStaysInTheLine(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_CULTIST.get(), z -> { }, victim, (z, w) -> {
            near(helper, "cultist first damage tick", w.firstDamage, EntityTaintedCultist.WARN_TICKS, 34);
            near(helper, "cultist damage", 100.0f - victim.getHealth(), 9, 15);
            helper.assertTrue(victim.hasEffect(TCMobEffects.FLUX_TAINT), "it must infect");
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void cultistMissesWhoLeavesTheLine(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_CULTIST.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                victim.teleportTo(victim.getX(), victim.getY(), victim.getZ() + 1.6);
            }
        }, victim, (z, w) -> {
            near(helper, "cultist hits on a dodge", w.hits, 0, 0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void blocksStopTheGaze(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_CULTIST.get(), z -> {
            if (z.getPhase() == EntityTaintedHost.WARN && z.getPhaseTicks() == 20) {
                helper.setBlock(new BlockPos(6, 2, 7), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(new BlockPos(6, 3, 7), net.minecraft.world.level.block.Blocks.STONE);
            }
        }, victim, (z, w) -> {
            near(helper, "cultist hits through a wall", w.hits, 0, 0);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void crabMortarHitsWhoStandsStill(GameTestHelper helper) {
        Mob victim = victim(helper);
        duel(helper, TCEntities.TAINTED_ELDRITCH_CRAB.get(), z -> { }, victim, (z, w) -> {
            near(helper, "mortar first damage tick", w.firstDamage, EntityTaintedEldritchCrab.WARN_TICKS + 20, 56);
            near(helper, "mortar damage", 100.0f - victim.getHealth(), 12, 18);
        });
    }

    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void crabMortarMissesWhoKeepsMoving(GameTestHelper helper) {
        Mob victim = victim(helper);
        int[] tick = new int[1];
        duel(helper, TCEntities.TAINTED_ELDRITCH_CRAB.get(), z -> {
            if (z.getPhase() != EntityTaintedHost.IDLE) {
                // As fast as a player walks, round in a square.
                int side = tick[0]++ / 20 % 4;
                victim.teleportTo(victim.getX() + (side == 0 ? 0.2 : side == 2 ? -0.2 : 0.0), victim.getY(), victim.getZ() + (side == 1 ? 0.2 : side == 3 ? -0.2 : 0.0));
            }
        }, victim, (z, w) -> {
            near(helper, "mortar damage on the move", 100.0f - victim.getHealth(), 0, 0);
        });
    }

    /** Biting does not keep it from its special attack: face to face it still warns and strikes. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void aHostInMeleeStillUsesItsAttack(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedZombie zombie = helper.spawn(TCEntities.TAINTED_ZOMBIE.get(), VICTIM_AT.add(-1.2, 0.0, 0.0));
        zombie.targetSelector.removeAllGoals(g -> true);
        helper.onEachTick(() -> {
            zombie.setTarget(victim);
            if (zombie.getPhase() == EntityTaintedZombie.CHEW && zombie.getPhaseTicks() > 2) {
                helper.succeed();
            }
        });
    }

    /** Killing the holder frees the victim within a moment. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 400)
    public static void killingTheHolderFreesTheVictim(GameTestHelper helper) {
        Mob victim = victim(helper);
        EntityTaintedZombie zombie = helper.spawn(TCEntities.TAINTED_ZOMBIE.get(), HOST_AT);
        onlySpecial(zombie);
        boolean[] killed = new boolean[1];
        helper.onEachTick(() -> {
            zombie.setTarget(victim);
            if (!killed[0] && zombie.getPhase() == EntityTaintedZombie.CHEW && zombie.getPhaseTicks() == 12) {
                helper.assertTrue(victim.hasEffect(TCMobEffects.TAINT_HOLD), "held while chewed");
                killed[0] = true;
                zombie.kill();
                helper.runAfterDelay(10, () -> {
                    helper.assertTrue(!victim.hasEffect(TCMobEffects.TAINT_HOLD), "free after the holder dies");
                    helper.succeed();
                });
            }
        });
    }

    /** Every sound of the hosts, the structures and the land is registered, has its files in the mod and a subtitle in both languages. */
    @GameTest(template = ARENA, batch = "attacks")
    public static void everySoundIsThere(GameTestHelper helper) {
        com.google.gson.JsonObject sounds = json("sounds.json");
        com.google.gson.JsonObject en = json("lang/en_us.json");
        com.google.gson.JsonObject es = json("lang/es_es.json");
        int count = 0;
        for (var id : net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!id.getNamespace().equals(Thaumcraft.MODID) || !id.getPath().startsWith("taint")) {
                continue;
            }
            count++;
            helper.assertTrue(sounds.has(id.getPath()), id + " is not in sounds.json");
            var entry = sounds.getAsJsonObject(id.getPath());
            // The loops of the land are the only ones without a subtitle, like those of the biomes.
            if (!id.getPath().matches("taint_zone\\d")) {
                String subtitle = entry.get("subtitle").getAsString();
                helper.assertTrue(en.has(subtitle) && es.has(subtitle), subtitle + " is not translated");
            }
            for (var file : entry.getAsJsonArray("sounds")) {
                String path = "/assets/thaumcraft/sounds/" + (file.isJsonObject() ? file.getAsJsonObject().get("name") : file).getAsString().substring("thaumcraft:".length()) + ".ogg";
                helper.assertTrue(Thaumcraft.class.getResource(path) != null, path + " is missing");
            }
        }
        near(helper, "taint sounds", count, 50, 1000);
        helper.succeed();
    }

    private static com.google.gson.JsonObject json(String asset) {
        try (var in = new java.io.InputStreamReader(Thaumcraft.class.getResourceAsStream("/assets/thaumcraft/" + asset), java.nio.charset.StandardCharsets.UTF_8)) {
            return com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Tainted mobs leave each other alone. */
    @GameTest(template = ARENA, batch = "attacks", timeoutTicks = 100)
    public static void hostsDoNotFightEachOther(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityTaintedSpider spider = helper.spawn(TCEntities.TAINTED_SPIDER.get(), HOST_AT);
        EntityTaintedZombie zombie = helper.spawn(TCEntities.TAINTED_ZOMBIE.get(), VICTIM_AT);
        helper.assertTrue(!spider.canAttack(zombie) && spider.isAlliedTo(zombie), "hosts are allies");
        zombie.addEffect(new MobEffectInstance(TCMobEffects.FLUX_TAINT, 100));
        zombie.hurt(level.damageSources().generic(), 5.0f);
        float hurt = zombie.getHealth();
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(zombie.getHealth() >= hurt, "the taint poison must not harm a host");
            helper.succeed();
        });
    }
}
