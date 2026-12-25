package thaumcraft.common.config;

import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.common.items.consumables.ItemZombieBrain;
import thaumcraft.common.registry.TCFluids;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import thaumcraft.common.items.consumables.ItemAlumentum;
import thaumcraft.common.items.tools.ItemResonator;
import thaumcraft.common.items.tools.ItemHandMirror;
import thaumcraft.common.items.curios.ItemPrimordialPearl;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.items.casters.ItemCaster;
import thaumcraft.common.items.curios.ItemThaumonomicon;
import thaumcraft.Config;
import net.minecraft.world.item.Rarity;
import thaumcraft.common.items.consumables.ItemLabel;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.common.items.consumables.ItemResearchNote;
import thaumcraft.common.items.tools.ItemScribingTools;
import thaumcraft.common.items.tools.ItemThaumometer;
import thaumcraft.common.items.resources.ItemCrystalEssence;
import thaumcraft.common.items.resources.ItemMagicDust;

/**
 * Port of ConfigItems. Field names follow thaumcraft.api.items.ItemsTC.
 * <p>
 * 1.12.2 used one item with metadata variants ("ingot" 0-2, "nugget" 0-10). Since 1.13 metadata is gone,
 * so each variant is its own item: ingot_thaumium, nugget_iron, ... (same names as the original textures).
 */
public final class ConfigItems {
    private ConfigItems() {
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Thaumcraft.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Thaumcraft.MODID);

    public static final DeferredItem<Item> amber = ITEMS.registerSimpleItem("amber");
    public static final DeferredItem<Item> quicksilver = ITEMS.registerSimpleItem("quicksilver");

    /** "thaumium","void","brass" */
    public static final Map<String, DeferredItem<Item>> ingots = variants("ingot", "thaumium", "void", "brass");
    /** "iron","copper","tin","silver","lead","quicksilver","thaumium","void","brass","quartz","rareearth" */
    public static final Map<String, DeferredItem<Item>> nuggets = variants("nugget",
            "iron", "copper", "tin", "silver", "lead", "quicksilver", "thaumium", "void", "brass", "quartz", "rareearth");

    /** "brass","iron","thaumium","void" */
    /** "iron","gold","copper","tin","silver","lead","cinnabar","quartz": the native clusters. */
    public static final Map<String, DeferredItem<Item>> clusters = variants("cluster",
            "iron", "gold", "copper", "tin", "silver", "lead", "cinnabar", "quartz");
    public static final Map<String, DeferredItem<Item>> plate = variants("plate", "brass", "iron", "thaumium", "void");
    public static final DeferredItem<Item> mechanismSimple = ITEMS.registerSimpleItem("mechanism_simple");
    public static final DeferredItem<Item> mechanismComplex = ITEMS.registerSimpleItem("mechanism_complex");
    public static final DeferredItem<Item> visResonator = ITEMS.registerSimpleItem("vis_resonator");
    public static final DeferredItem<Item> mirroredGlass = ITEMS.registerSimpleItem("mirrored_glass");
    public static final DeferredItem<Item> morphicResonator = ITEMS.registerSimpleItem("morphic_resonator");
    public static final DeferredItem<Item> fabric = ITEMS.registerSimpleItem("fabric");
    public static final DeferredItem<Item> filter = ITEMS.registerSimpleItem("filter");
    public static final DeferredItem<Item> jarBrace = ITEMS.registerSimpleItem("jar_brace");
    public static final DeferredItem<ItemPhial> phial = ITEMS.registerItem("phial", ItemPhial::new);
    public static final DeferredItem<ItemLabel> label = ITEMS.registerItem("label", ItemLabel::new);

    public static final DeferredItem<ItemScribingTools> scribingTools = ITEMS.registerItem("scribing_tools", ItemScribingTools::new);
    public static final DeferredItem<ItemResearchNote> researchNote = ITEMS.registerItem("research_note", ItemResearchNote::new);
    // Dream branch: a page of the void explorer's journal.
    public static final DeferredItem<thaumcraft.common.items.consumables.ItemVoidJournalPage> voidJournalPage =
            ITEMS.registerItem("void_journal_page", thaumcraft.common.items.consumables.ItemVoidJournalPage::new);
    // Dream branch: a note that leads to a place in the world.
    public static final DeferredItem<thaumcraft.common.items.consumables.ItemCartographicNote> cartographicNote =
            ITEMS.registerItem("cartographic_note", thaumcraft.common.items.consumables.ItemCartographicNote::new);

    public static final DeferredItem<ItemMagicDust> salisMundus = ITEMS.registerItem("salis_mundus", ItemMagicDust::new);

    public static final DeferredItem<Item> tallow = ITEMS.registerSimpleItem("tallow");
    public static final DeferredItem<ItemBathSalts> bathSalts = ITEMS.registerItem("bath_salts", ItemBathSalts::new);
    public static final DeferredItem<ItemZombieBrain> brain = ITEMS.registerItem("brain", ItemZombieBrain::new);
    /** FluidRegistry.addBucketForFluid(FluidPure): the universal bucket of the original is a plain bucket item now. */
    public static final DeferredItem<BucketItem> purifyingFluidBucket = ITEMS.registerItem("purifying_fluid_bucket",
            p -> new BucketItem(TCFluids.PURIFYING.get(), p.craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<ItemThaumometer> thaumometer = ITEMS.registerItem("thaumometer", ItemThaumometer::new);
    // Not in Thaumcraft 4 (dream branch): a map of the aura, its nodes and anomalies.
    public static final DeferredItem<thaumcraft.common.items.tools.ItemAuraAtlas> auraAtlas = ITEMS.registerItem("aura_atlas", thaumcraft.common.items.tools.ItemAuraAtlas::new);
    public static final DeferredItem<ItemResonator> resonator = ITEMS.registerItem("resonator", ItemResonator::new);
    public static final DeferredItem<ItemAlumentum> alumentum = ITEMS.registerItem("alumentum", ItemAlumentum::new);
    public static final DeferredItem<ItemCaster> casterBasic = ITEMS.registerItem("caster_basic", p -> new ItemCaster(0, p));
    // Not in Thaumcraft 6: the wands of Thaumcraft 4 (dream branch). Rods and caps are plain parts; wood is a stick.
    public static final DeferredItem<thaumcraft.common.items.casters.wands.ItemWand> wand = ITEMS.registerItem("wand", thaumcraft.common.items.casters.wands.ItemWand::new);
    /** "greatwood","obsidian","blaze","ice","quartz","bone","reed","silverwood" */
    public static final Map<String, DeferredItem<Item>> wandRods = variants("wand_rod",
            "greatwood", "obsidian", "blaze", "ice", "quartz", "bone", "reed", "silverwood");
    /** The usable caps, then the inert ones that infusion charges. */
    public static final Map<String, DeferredItem<Item>> wandCaps = variants("wand_cap",
            "iron", "copper", "gold", "silver", "thaumium", "void", "silver_inert", "thaumium_inert", "void_inert");
    public static final DeferredItem<thaumcraft.common.items.casters.ItemFocus> focus1 =
            ITEMS.registerItem("focus_1", p -> new thaumcraft.common.items.casters.ItemFocus(15, p));
    public static final DeferredItem<thaumcraft.common.items.casters.ItemFocus> focus2 =
            ITEMS.registerItem("focus_2", p -> new thaumcraft.common.items.casters.ItemFocus(25, p));
    public static final DeferredItem<thaumcraft.common.items.casters.ItemFocus> focus3 =
            ITEMS.registerItem("focus_3", p -> new thaumcraft.common.items.casters.ItemFocus(50, p));
    public static final DeferredItem<thaumcraft.common.items.casters.ItemFocusPouch> focusPouch =
            ITEMS.registerItem("focus_pouch", thaumcraft.common.items.casters.ItemFocusPouch::new);

    public static final DeferredItem<ItemThaumonomicon> thaumonomicon = ITEMS.registerItem("thaumonomicon",
            p -> new ItemThaumonomicon(false, p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<ItemThaumonomicon> thaumonomiconCheat = ITEMS.registerItem("thaumonomicon_cheat",
            p -> new ItemThaumonomicon(true, p.rarity(Rarity.EPIC)));

    public static final DeferredItem<thaumcraft.common.items.curios.ItemDreamJournal> dreamJournal = ITEMS.registerItem("dream_journal",
            p -> new thaumcraft.common.items.curios.ItemDreamJournal(p.rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<ItemCrystalEssence> crystalEssence = ITEMS.registerItem("crystal_essence", ItemCrystalEssence::new);

    // Stage 6b.
    public static final DeferredItem<ItemPrimordialPearl> primordialPearl = ITEMS.registerItem("primordial_pearl", ItemPrimordialPearl::new);
    public static final DeferredItem<Item> voidSeed = ITEMS.registerSimpleItem("void_seed");
    public static final DeferredItem<thaumcraft.common.items.eldritch.ItemEldritchEye> eldritchEye = ITEMS.registerItem("eldritch_eye", thaumcraft.common.items.eldritch.ItemEldritchEye::new);
    public static final DeferredItem<thaumcraft.common.items.eldritch.ItemObeliskPlacer> obeliskPlacer = ITEMS.registerItem("obelisk_placer", thaumcraft.common.items.eldritch.ItemObeliskPlacer::new);
    // Stage 12d: TC4's ItemEldritchObject meta 2 and ItemResource meta 9.
    public static final DeferredItem<thaumcraft.common.items.eldritch.ItemRunedTablet> runedTablet = ITEMS.registerItem("runed_tablet", thaumcraft.common.items.eldritch.ItemRunedTablet::new);
    public static final DeferredItem<thaumcraft.common.items.eldritch.ItemKnowledgeFragment> knowledgeFragment = ITEMS.registerItem("knowledge_fragment", thaumcraft.common.items.eldritch.ItemKnowledgeFragment::new);
    /** "clockwork","biothaumic" */
    public static final Map<String, DeferredItem<Item>> mind = variants("mind", "clockwork", "biothaumic");
    public static final DeferredItem<ItemHandMirror> handMirror = ITEMS.registerItem("hand_mirror", ItemHandMirror::new);

    // Stage 9c.
    public static final DeferredItem<thaumcraft.common.items.curios.ItemLootBag> lootBagCommon = ITEMS.registerItem("loot_bag_common",
            p -> new thaumcraft.common.items.curios.ItemLootBag(0, p));
    public static final DeferredItem<thaumcraft.common.items.curios.ItemLootBag> lootBagUncommon = ITEMS.registerItem("loot_bag_uncommon",
            p -> new thaumcraft.common.items.curios.ItemLootBag(1, p));
    public static final DeferredItem<thaumcraft.common.items.curios.ItemLootBag> lootBagRare = ITEMS.registerItem("loot_bag_rare",
            p -> new thaumcraft.common.items.curios.ItemLootBag(2, p));
    public static final DeferredItem<thaumcraft.common.items.curios.ItemPechWand> pechWand = ITEMS.registerItem("pech_wand",
            thaumcraft.common.items.curios.ItemPechWand::new);

    // Stage 9d-1: the crimson cult gear (ThaumcraftMaterials ARMORMAT_CULTIST_PLATE / ROBE, factors 18 and 17).
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistPlateArmor> crimsonPlateHelm = cultistPlate("crimson_plate_helm", net.minecraft.world.item.ArmorItem.Type.HELMET);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistPlateArmor> crimsonPlateChest = cultistPlate("crimson_plate_chest", net.minecraft.world.item.ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistPlateArmor> crimsonPlateLegs = cultistPlate("crimson_plate_legs", net.minecraft.world.item.ArmorItem.Type.LEGGINGS);
    // Stage 9d-4: the crimson praetor armor (ARMORMAT_CULTIST_LEADER, factor 30).
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistLeaderArmor> crimsonPraetorHelm = cultistLeader("crimson_praetor_helm", net.minecraft.world.item.ArmorItem.Type.HELMET);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistLeaderArmor> crimsonPraetorChest = cultistLeader("crimson_praetor_chest", net.minecraft.world.item.ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistLeaderArmor> crimsonPraetorLegs = cultistLeader("crimson_praetor_legs", net.minecraft.world.item.ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistBoots> crimsonBoots = ITEMS.registerItem("crimson_boots",
            p -> new thaumcraft.common.items.armor.ItemCultistBoots(p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.BOOTS.getDurability(15))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistRobeArmor> crimsonRobeHelm = cultistRobe("crimson_robe_helm", net.minecraft.world.item.ArmorItem.Type.HELMET);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistRobeArmor> crimsonRobeChest = cultistRobe("crimson_robe_chest", net.minecraft.world.item.ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<thaumcraft.common.items.armor.ItemCultistRobeArmor> crimsonRobeLegs = cultistRobe("crimson_robe_legs", net.minecraft.world.item.ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<thaumcraft.common.items.tools.ItemCrimsonBlade> crimsonBlade = ITEMS.registerItem("crimson_blade",
            p -> new thaumcraft.common.items.tools.ItemCrimsonBlade(p.rarity(Rarity.EPIC)));
    /** ItemCurio: one item per 1.12 variant. The rites are the crimson cult's book. */
    public static final Map<String, DeferredItem<thaumcraft.common.items.curios.ItemCurio>> curio = curioVariants(
            "arcane", "preserved", "ancient", "eldritch", "knowledge", "twisted");
    public static final DeferredItem<thaumcraft.common.items.curios.ItemCurio> crimsonRites = ITEMS.registerItem("crimson_rites",
            p -> new thaumcraft.common.items.curios.ItemCurio(6, p));

    // Stage 9b.
    public static final DeferredItem<thaumcraft.common.items.consumables.ItemBottleTaint> bottleTaint =
            ITEMS.registerItem("bottle_taint", thaumcraft.common.items.consumables.ItemBottleTaint::new);
    /** The 1.12 spawn eggs were one item; now each mob has its own (same colors as ConfigEntities). */
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintSeedSpawnEgg = ITEMS.registerItem("taint_seed_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINT_SEED, 10618530, 4465237, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintSeedPrimeSpawnEgg = ITEMS.registerItem("taint_seed_prime_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINT_SEED_PRIME, 10618530, 5583718, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintCrawlerSpawnEgg = ITEMS.registerItem("taint_crawler_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINT_CRAWLER, 10618530, 3158064, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintacleSpawnEgg = ITEMS.registerItem("taintacle_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTACLE, 10618530, 4469572, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintSwarmSpawnEgg = ITEMS.registerItem("taint_swarm_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINT_SWARM, 10618530, 16744576, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintacleGiantSpawnEgg = ITEMS.registerItem("taintacle_giant_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTACLE_GIANT, 6842578, 10618530, p));

    // Stage 9c-2.
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> thaumSlimeSpawnEgg = ITEMS.registerItem("thaum_slime_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.THAUMIC_SLIME, 10618530, -32513, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> brainyZombieSpawnEgg = ITEMS.registerItem("brainy_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.BRAINY_ZOMBIE, -16129, -16744448, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> giantBrainyZombieSpawnEgg = ITEMS.registerItem("giant_brainy_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.GIANT_BRAINY_ZOMBIE, -16129, -16760832, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> wispSpawnEgg = ITEMS.registerItem("wisp_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.WISP, -16129, -1, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> fireBatSpawnEgg = ITEMS.registerItem("firebat_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.FIRE_BAT, -16129, -806354944, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> mindSpiderSpawnEgg = ITEMS.registerItem("mind_spider_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.MIND_SPIDER, 4996656, 4473924, p));
    // Stage 9c-3.
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> pechSpawnEgg = ITEMS.registerItem("pech_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.PECH, -16129, -12582848, p));
    // Stage 9d-2.
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> cultistKnightSpawnEgg = ITEMS.registerItem("cultist_knight_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.CULTIST_KNIGHT, 9438728, 128, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> cultistClericSpawnEgg = ITEMS.registerItem("cultist_cleric_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.CULTIST_CLERIC, 9438728, 8388608, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> cultistPortalLesserSpawnEgg = ITEMS.registerItem("cultist_portal_lesser_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.CULTIST_PORTAL_LESSER, 9438728, 6316242, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> eldritchGuardianSpawnEgg = ITEMS.registerItem("eldritch_guardian_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.ELDRITCH_GUARDIAN, 8421504, 0, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> eldritchCrabSpawnEgg = ITEMS.registerItem("eldritch_crab_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.ELDRITCH_CRAB, 8421504, 5570560, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> inhabitedZombieSpawnEgg = ITEMS.registerItem("inhabited_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.INHABITED_ZOMBIE, 8421504, 5570560, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> cultistPortalGreaterSpawnEgg = ITEMS.registerItem("cultist_portal_greater_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.CULTIST_PORTAL_GREATER, 6842578, 32896, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> cultistLeaderSpawnEgg = ITEMS.registerItem("cultist_leader_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.CULTIST_LEADER, 6842578, 9438728, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> eldritchWardenSpawnEgg = ITEMS.registerItem("eldritch_warden_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.ELDRITCH_WARDEN, 6842578, 8421504, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> eldritchGolemSpawnEgg = ITEMS.registerItem("eldritch_golem_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.ELDRITCH_GOLEM, 6842578, 8947848, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedZombieSpawnEgg = ITEMS.registerItem("tainted_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_ZOMBIE, 44975, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedSilverfishSpawnEgg = ITEMS.registerItem("tainted_silverfish_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_SILVERFISH, 7237230, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedSpiderSpawnEgg = ITEMS.registerItem("tainted_spider_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_SPIDER, 3419431, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedHuskSpawnEgg = ITEMS.registerItem("tainted_husk_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_HUSK, 7958625, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedSkeletonSpawnEgg = ITEMS.registerItem("tainted_skeleton_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_SKELETON, 12698049, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedEndermiteSpawnEgg = ITEMS.registerItem("tainted_endermite_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_ENDERMITE, 1447446, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedZombieVillagerSpawnEgg = ITEMS.registerItem("tainted_zombie_villager_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_ZOMBIE_VILLAGER, 5651507, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedSlimeSpawnEgg = ITEMS.registerItem("tainted_slime_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_SLIME, 5349438, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedCreeperSpawnEgg = ITEMS.registerItem("tainted_creeper_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_CREEPER, 894731, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedPhantomSpawnEgg = ITEMS.registerItem("tainted_phantom_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_PHANTOM, 4411786, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedPillagerSpawnEgg = ITEMS.registerItem("tainted_pillager_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_PILLAGER, 5451574, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedBrainyZombieSpawnEgg = ITEMS.registerItem("tainted_brainy_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_BRAINY_ZOMBIE, 4885050, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedInhabitedZombieSpawnEgg = ITEMS.registerItem("tainted_inhabited_zombie_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_INHABITED_ZOMBIE, 3811882, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedEndermanSpawnEgg = ITEMS.registerItem("tainted_enderman_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_ENDERMAN, 1447446, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedEvokerSpawnEgg = ITEMS.registerItem("tainted_evoker_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_EVOKER, 9804699, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedVexSpawnEgg = ITEMS.registerItem("tainted_vex_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_VEX, 8032420, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedVindicatorSpawnEgg = ITEMS.registerItem("tainted_vindicator_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_VINDICATOR, 2580065, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedCultistSpawnEgg = ITEMS.registerItem("tainted_cultist_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_CULTIST, 5509136, 10618530, p));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> taintedEldritchCrabSpawnEgg = ITEMS.registerItem("tainted_eldritch_crab_spawn_egg",
            p -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(thaumcraft.common.registry.TCEntities.TAINTED_ELDRITCH_CRAB, 2760752, 10618530, p));

    // Stage 8a.
    public static final DeferredItem<thaumcraft.common.golems.ItemGolemPlacer> golemPlacer =
            ITEMS.registerItem("golem", thaumcraft.common.golems.ItemGolemPlacer::new);
    public static final DeferredItem<thaumcraft.common.golems.ItemGolemBell> golemBell =
            ITEMS.registerItem("golem_bell", thaumcraft.common.golems.ItemGolemBell::new);
    /** ItemTurretPlacer: "basic","advanced","bore" */
    public static final DeferredItem<thaumcraft.common.entities.construct.ItemTurretPlacer> turretBasic = ITEMS.registerItem("turret_basic",
            p -> new thaumcraft.common.entities.construct.ItemTurretPlacer(thaumcraft.common.registry.TCEntities.TURRET_BASIC, p));
    public static final DeferredItem<thaumcraft.common.entities.construct.ItemTurretPlacer> turretAdvanced = ITEMS.registerItem("turret_advanced",
            p -> new thaumcraft.common.entities.construct.ItemTurretPlacer(thaumcraft.common.registry.TCEntities.TURRET_ADVANCED, p));
    public static final DeferredItem<thaumcraft.common.entities.construct.ItemTurretPlacer> turretBore = ITEMS.registerItem("turret_bore",
            p -> new thaumcraft.common.entities.construct.ItemTurretPlacer(thaumcraft.common.registry.TCEntities.ARCANE_BORE, p));
    public static final DeferredItem<Item> moduleVision = ITEMS.registerSimpleItem("module_vision");
    public static final DeferredItem<Item> moduleAggression = ITEMS.registerSimpleItem("module_aggression");

    // Stage 8b.
    /** Every seal, in the order of the original registration. */
    public static final Map<String, DeferredItem<thaumcraft.common.golems.seals.ItemSealPlacer>> seals = sealVariants("blank",
            "pickup", "pickup_advanced", "fill", "fill_advanced", "empty", "empty_advanced", "harvest", "butcher", "guard",
            "guard_advanced", "lumber", "breaker", "use", "provider", "stock", "breaker_advanced");

    /** Port of CreativeTabThaumcraft. TODO icon: the original uses the goggles, not ported yet. */
    // Stage 9e-1: thaumium, void and elemental tools, the primal crusher, thaumium and void armor.
    public static final DeferredItem<thaumcraft.common.items.tools.ItemThaumiumAxe> thaumiumAxe = ITEMS.registerItem("thaumium_axe", p -> new thaumcraft.common.items.tools.ItemThaumiumAxe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemThaumiumSword> thaumiumSword = ITEMS.registerItem("thaumium_sword", p -> new thaumcraft.common.items.tools.ItemThaumiumSword(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemThaumiumShovel> thaumiumShovel = ITEMS.registerItem("thaumium_shovel", p -> new thaumcraft.common.items.tools.ItemThaumiumShovel(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemThaumiumPickaxe> thaumiumPick = ITEMS.registerItem("thaumium_pick", p -> new thaumcraft.common.items.tools.ItemThaumiumPickaxe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemThaumiumHoe> thaumiumHoe = ITEMS.registerItem("thaumium_hoe", p -> new thaumcraft.common.items.tools.ItemThaumiumHoe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemVoidAxe> voidAxe = ITEMS.registerItem("void_axe", p -> new thaumcraft.common.items.tools.ItemVoidAxe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemVoidSword> voidSword = ITEMS.registerItem("void_sword", p -> new thaumcraft.common.items.tools.ItemVoidSword(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemVoidShovel> voidShovel = ITEMS.registerItem("void_shovel", p -> new thaumcraft.common.items.tools.ItemVoidShovel(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemVoidPickaxe> voidPick = ITEMS.registerItem("void_pick", p -> new thaumcraft.common.items.tools.ItemVoidPickaxe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemVoidHoe> voidHoe = ITEMS.registerItem("void_hoe", p -> new thaumcraft.common.items.tools.ItemVoidHoe(p));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemElementalAxe> elementalAxe = ITEMS.registerItem("elemental_axe", p -> new thaumcraft.common.items.tools.ItemElementalAxe(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemElementalSword> elementalSword = ITEMS.registerItem("elemental_sword", p -> new thaumcraft.common.items.tools.ItemElementalSword(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemElementalShovel> elementalShovel = ITEMS.registerItem("elemental_shovel", p -> new thaumcraft.common.items.tools.ItemElementalShovel(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemElementalPickaxe> elementalPick = ITEMS.registerItem("elemental_pick", p -> new thaumcraft.common.items.tools.ItemElementalPickaxe(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemElementalHoe> elementalHoe = ITEMS.registerItem("elemental_hoe", p -> new thaumcraft.common.items.tools.ItemElementalHoe(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemPrimalCrusher> primalCrusher = ITEMS.registerItem("primal_crusher", p -> new thaumcraft.common.items.tools.ItemPrimalCrusher(p));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemThaumiumArmor> thaumiumHelm = ITEMS.registerItem("thaumium_helm", p -> new thaumcraft.common.items.armor.ItemThaumiumArmor(
            thaumcraft.common.registry.TCArmorMaterials.THAUMIUM, net.minecraft.world.item.ArmorItem.Type.HELMET, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(thaumcraft.common.registry.TCArmorMaterials.THAUMIUM_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemThaumiumArmor> thaumiumChest = ITEMS.registerItem("thaumium_chest", p -> new thaumcraft.common.items.armor.ItemThaumiumArmor(
            thaumcraft.common.registry.TCArmorMaterials.THAUMIUM, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(thaumcraft.common.registry.TCArmorMaterials.THAUMIUM_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemThaumiumArmor> thaumiumLegs = ITEMS.registerItem("thaumium_legs", p -> new thaumcraft.common.items.armor.ItemThaumiumArmor(
            thaumcraft.common.registry.TCArmorMaterials.THAUMIUM, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(thaumcraft.common.registry.TCArmorMaterials.THAUMIUM_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemThaumiumArmor> thaumiumBoots = ITEMS.registerItem("thaumium_boots", p -> new thaumcraft.common.items.armor.ItemThaumiumArmor(
            thaumcraft.common.registry.TCArmorMaterials.THAUMIUM, net.minecraft.world.item.ArmorItem.Type.BOOTS, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.BOOTS.getDurability(thaumcraft.common.registry.TCArmorMaterials.THAUMIUM_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidArmor> voidHelm = ITEMS.registerItem("void_helm", p -> new thaumcraft.common.items.armor.ItemVoidArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID, net.minecraft.world.item.ArmorItem.Type.HELMET, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidArmor> voidChest = ITEMS.registerItem("void_chest", p -> new thaumcraft.common.items.armor.ItemVoidArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidArmor> voidLegs = ITEMS.registerItem("void_legs", p -> new thaumcraft.common.items.armor.ItemVoidArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidArmor> voidBoots = ITEMS.registerItem("void_boots", p -> new thaumcraft.common.items.armor.ItemVoidArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID, net.minecraft.world.item.ArmorItem.Type.BOOTS, p.rarity(Rarity.UNCOMMON)
                    .durability(net.minecraft.world.item.ArmorItem.Type.BOOTS.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_DURABILITY))));

    // Stage 9e-2: the grappler, the sanity checker, goggles, robes, traveller boots, fortress and void robe armor.
    public static final DeferredItem<thaumcraft.common.items.tools.ItemSanityChecker> sanityChecker = ITEMS.registerItem("sanity_checker", p -> new thaumcraft.common.items.tools.ItemSanityChecker(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<thaumcraft.common.items.tools.ItemGrappleGun> grappleGun = ITEMS.registerItem("grapple_gun", p -> new thaumcraft.common.items.tools.ItemGrappleGun(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> grappleGunTip = ITEMS.registerSimpleItem("grapple_gun_tip");
    public static final DeferredItem<Item> grappleGunSpool = ITEMS.registerSimpleItem("grapple_gun_spool");
    public static final DeferredItem<thaumcraft.common.items.armor.ItemGoggles> goggles = ITEMS.registerItem("goggles", p -> new thaumcraft.common.items.armor.ItemGoggles(
            thaumcraft.common.registry.TCArmorMaterials.SPECIAL, p.durability(350).rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemRobeArmor> clothChest = ITEMS.registerItem("cloth_chest", p -> new thaumcraft.common.items.armor.ItemRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.SPECIAL_ROBE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.rarity(Rarity.UNCOMMON).durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(thaumcraft.common.registry.TCArmorMaterials.SPECIAL_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemRobeArmor> clothLegs = ITEMS.registerItem("cloth_legs", p -> new thaumcraft.common.items.armor.ItemRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.SPECIAL_ROBE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p.rarity(Rarity.UNCOMMON).durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(thaumcraft.common.registry.TCArmorMaterials.SPECIAL_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemRobeArmor> clothBoots = ITEMS.registerItem("cloth_boots", p -> new thaumcraft.common.items.armor.ItemRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.SPECIAL_ROBE, net.minecraft.world.item.ArmorItem.Type.BOOTS, p.rarity(Rarity.UNCOMMON).durability(net.minecraft.world.item.ArmorItem.Type.BOOTS.getDurability(thaumcraft.common.registry.TCArmorMaterials.SPECIAL_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemBootsTraveller> travellerBoots = ITEMS.registerItem("traveller_boots", p -> new thaumcraft.common.items.armor.ItemBootsTraveller(
            thaumcraft.common.registry.TCArmorMaterials.SPECIAL, p.durability(350).rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemFortressArmor> fortressHelm = ITEMS.registerItem("fortress_helm", p -> new thaumcraft.common.items.armor.ItemFortressArmor(
            thaumcraft.common.registry.TCArmorMaterials.FORTRESS, net.minecraft.world.item.ArmorItem.Type.HELMET, p.rarity(Rarity.RARE).durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(thaumcraft.common.registry.TCArmorMaterials.FORTRESS_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemFortressArmor> fortressChest = ITEMS.registerItem("fortress_chest", p -> new thaumcraft.common.items.armor.ItemFortressArmor(
            thaumcraft.common.registry.TCArmorMaterials.FORTRESS, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.rarity(Rarity.RARE).durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(thaumcraft.common.registry.TCArmorMaterials.FORTRESS_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemFortressArmor> fortressLegs = ITEMS.registerItem("fortress_legs", p -> new thaumcraft.common.items.armor.ItemFortressArmor(
            thaumcraft.common.registry.TCArmorMaterials.FORTRESS, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p.rarity(Rarity.RARE).durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(thaumcraft.common.registry.TCArmorMaterials.FORTRESS_DURABILITY))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidRobeArmor> voidRobeHelm = ITEMS.registerItem("void_robe_helm", p -> new thaumcraft.common.items.armor.ItemVoidRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE, net.minecraft.world.item.ArmorItem.Type.HELMET, p.rarity(Rarity.EPIC).durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidRobeArmor> voidRobeChest = ITEMS.registerItem("void_robe_chest", p -> new thaumcraft.common.items.armor.ItemVoidRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, p.rarity(Rarity.EPIC).durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));
    public static final DeferredItem<thaumcraft.common.items.armor.ItemVoidRobeArmor> voidRobeLegs = ITEMS.registerItem("void_robe_legs", p -> new thaumcraft.common.items.armor.ItemVoidRobeArmor(
            thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE, net.minecraft.world.item.ArmorItem.Type.LEGGINGS, p.rarity(Rarity.EPIC).durability(net.minecraft.world.item.ArmorItem.Type.LEGGINGS.getDurability(thaumcraft.common.registry.TCArmorMaterials.VOID_ROBE_DURABILITY))
                    .component(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(thaumcraft.common.items.armor.ItemRobeArmor.DEFAULT_COLOR, false))));

    // Stage 9e-3: baubles, worn in the Curios slots.
    public static final Map<String, DeferredItem<thaumcraft.common.items.baubles.ItemBaubles>> baubles = baubleVariants();
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemAmuletVis> amuletVisFound = ITEMS.registerItem("amulet_vis_found", p -> new thaumcraft.common.items.baubles.ItemAmuletVis(false, p.rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemAmuletVis> amuletVis = ITEMS.registerItem("amulet_vis", p -> new thaumcraft.common.items.baubles.ItemAmuletVis(true, p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemVerdantCharm> verdantCharm = ITEMS.registerItem("verdant_charm", p -> new thaumcraft.common.items.baubles.ItemVerdantCharm(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemVoidseerCharm> voidseerCharm = ITEMS.registerItem("voidseer_charm", p -> new thaumcraft.common.items.baubles.ItemVoidseerCharm(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemCuriosityBand> curiosityBand = ITEMS.registerItem("curiosity_band", p -> new thaumcraft.common.items.baubles.ItemCuriosityBand(p.rarity(Rarity.RARE)));
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemCloudRing> cloudRing = ITEMS.registerItem("cloud_ring", p -> new thaumcraft.common.items.baubles.ItemCloudRing(p.rarity(Rarity.RARE)));
    public static final Map<String, DeferredItem<thaumcraft.common.items.consumables.ItemChunksEdible>> chunks = chunkVariants();
    public static final DeferredItem<thaumcraft.common.items.consumables.ItemTripleMeatTreat> tripleMeatTreat = ITEMS.registerItem("triple_meat_treat", thaumcraft.common.items.consumables.ItemTripleMeatTreat::new);
    public static final DeferredItem<thaumcraft.common.items.baubles.ItemCharmUndying> charmUndying = ITEMS.registerItem("charm_undying", p -> new thaumcraft.common.items.baubles.ItemCharmUndying(p.rarity(Rarity.RARE)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TABTC = CREATIVE_TABS.register("thaumcraft",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.thaumcraft"))
                    .icon(() -> new ItemStack(goggles.get()))
                    .displayItems((params, output) -> {
                        for (DeferredHolder<Item, ? extends Item> item : ITEMS.getEntries()) {
                            if (item.get() instanceof ItemCrystalEssence crystal) {
                                for (Aspect aspect : Aspect.aspects.values()) output.accept(crystal.makeCrystal(aspect, 1));
                            } else if (item.get() instanceof ItemPhial) {
                                // ItemPhial.getSubItems: an empty phial, then a filled one per aspect.
                                output.accept(item.get());
                                for (Aspect aspect : Aspect.aspects.values()) output.accept(ItemPhial.makeFilledPhial(aspect));
                            } else if (item.get() instanceof ItemThaumonomicon book && book.isCheat()) {
                                // getSubItems: the cheat variant only with allowCheatSheet.
                                if (Config.ALLOW_CHEAT_SHEET.getAsBoolean()) output.accept(item.get());
                            } else if (item.get() instanceof thaumcraft.common.golems.ItemGolemPlacer) {
                                output.acceptAll(thaumcraft.common.golems.ItemGolemPlacer.creativeStacks(item.get()));
                            } else if (item.get() instanceof thaumcraft.common.items.ISubItems sub) {
                                sub.fillSubItems(output::accept);
                            } else if (item.get() instanceof thaumcraft.common.items.consumables.ItemCartographicNote) {
                                // Dream branch: a blank cartographic note picks where it leads in the inventory.
                                output.accept(item.get());
                            } else if (item.get() instanceof ItemResearchNote) {
                                // A blank note is useless: notes come from the thaumonomicon.
                            } else {
                                output.accept(item.get());
                            }
                        }
                    })
                    .build());

    private static Map<String, DeferredItem<thaumcraft.common.items.consumables.ItemChunksEdible>> chunkVariants() {
        Map<String, DeferredItem<thaumcraft.common.items.consumables.ItemChunksEdible>> out = new LinkedHashMap<>();
        for (String name : thaumcraft.common.items.consumables.ItemChunksEdible.VARIANTS) {
            out.put(name, ITEMS.registerItem("chunk_" + name, thaumcraft.common.items.consumables.ItemChunksEdible::new));
        }
        return out;
    }

    private static Map<String, DeferredItem<thaumcraft.common.items.baubles.ItemBaubles>> baubleVariants() {
        Map<String, DeferredItem<thaumcraft.common.items.baubles.ItemBaubles>> out = new LinkedHashMap<>();
        String[] names = thaumcraft.common.items.baubles.ItemBaubles.VARIANTS;
        for (int i = 0; i < names.length; ++i) {
            int meta = i;
            out.put(names[i], ITEMS.registerItem(names[i], p -> new thaumcraft.common.items.baubles.ItemBaubles(meta, meta >= 3 ? p.rarity(Rarity.UNCOMMON) : p)));
        }
        return out;
    }

    private static Map<String, DeferredItem<thaumcraft.common.items.curios.ItemCurio>> curioVariants(String... names) {
        Map<String, DeferredItem<thaumcraft.common.items.curios.ItemCurio>> out = new LinkedHashMap<>();
        for (int i = 0; i < names.length; ++i) {
            int meta = i;
            out.put(names[i], ITEMS.registerItem("curio_" + names[i], p -> new thaumcraft.common.items.curios.ItemCurio(meta, p)));
        }
        return out;
    }

    private static DeferredItem<thaumcraft.common.items.armor.ItemCultistPlateArmor> cultistPlate(String name, net.minecraft.world.item.ArmorItem.Type type) {
        return ITEMS.registerItem(name, p -> new thaumcraft.common.items.armor.ItemCultistPlateArmor(
                thaumcraft.common.registry.TCArmorMaterials.CULTIST_PLATE, type, p.rarity(Rarity.UNCOMMON)
                        .durability(type.getDurability(thaumcraft.common.registry.TCArmorMaterials.CULTIST_PLATE_DURABILITY))));
    }

    private static DeferredItem<thaumcraft.common.items.armor.ItemCultistLeaderArmor> cultistLeader(String name, net.minecraft.world.item.ArmorItem.Type type) {
        return ITEMS.registerItem(name, p -> new thaumcraft.common.items.armor.ItemCultistLeaderArmor(
                thaumcraft.common.registry.TCArmorMaterials.CULTIST_LEADER, type, p.rarity(Rarity.RARE)
                        .durability(type.getDurability(thaumcraft.common.registry.TCArmorMaterials.CULTIST_LEADER_DURABILITY))));
    }

    private static DeferredItem<thaumcraft.common.items.armor.ItemCultistRobeArmor> cultistRobe(String name, net.minecraft.world.item.ArmorItem.Type type) {
        return ITEMS.registerItem(name, p -> new thaumcraft.common.items.armor.ItemCultistRobeArmor(
                thaumcraft.common.registry.TCArmorMaterials.CULTIST_ROBE, type, p.rarity(Rarity.UNCOMMON)
                        .durability(type.getDurability(thaumcraft.common.registry.TCArmorMaterials.CULTIST_ROBE_DURABILITY))));
    }

    /** One placer item per seal: seal_blank places nothing, seal_pickup places "thaumcraft:pickup" and so on. */
    private static Map<String, DeferredItem<thaumcraft.common.golems.seals.ItemSealPlacer>> sealVariants(String... names) {
        Map<String, DeferredItem<thaumcraft.common.golems.seals.ItemSealPlacer>> out = new LinkedHashMap<>();
        for (String name : names) {
            String key = name.equals("blank") ? null : Thaumcraft.MODID + ":" + name;
            out.put(name, ITEMS.registerItem("seal_" + name, p -> new thaumcraft.common.golems.seals.ItemSealPlacer(key, p)));
        }
        return out;
    }

    /** The seals, registered in ConfigItems.init in the original, in the same order. */
    public static void registerSeals() {
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealPickup());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealPickupAdvanced());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealFill());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealFillAdvanced());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealEmpty());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealEmptyAdvanced());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealHarvest());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealButcher());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealGuard());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealGuardAdvanced());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealLumber());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealBreaker());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealUse());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealProvide());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealStock());
        thaumcraft.common.golems.seals.SealHandler.registerSeal(new thaumcraft.common.golems.seals.SealBreakerAdvanced());
    }

    private static Map<String, DeferredItem<Item>> variants(String base, String... names) {
        Map<String, DeferredItem<Item>> out = new LinkedHashMap<>();
        for (String name : names) out.put(name, ITEMS.registerSimpleItem(base + "_" + name));
        return out;
    }

    /**
     * The focus elements, registered in ConfigItems.init in the original.
     * TODO (stage 7b): CLOUD, MINE, PLAN, SPELLBAT, RIFT and EXCHANGE.
     */
    public static void registerFocusElements() {
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.api.casters.FocusMediumRoot::new, foci("root"), 10066329);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumTouch::new, foci("touch"), 11371909);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumBolt::new, foci("bolt"), 11377029);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumProjectile::new, foci("projectile"), 11382149);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumCloud::new, foci("cloud"), 10071429);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumMine::new, foci("mine"), 8760709);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumPlan::new, foci("plan"), 8760728);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusMediumSpellBat::new, foci("spellbat"), 8760748);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectFire::new, foci("fire"), 16734721);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectFrost::new, foci("frost"), 14811135);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectAir::new, foci("air"), 16777086);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectEarth::new, foci("earth"), 5685248);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectFlux::new, foci("flux"), 8388736);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectBreak::new, foci("break"), 9063176);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectRift::new, foci("rift"), 3084645);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectExchange::new, foci("exchange"), 5735255);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectCurse::new, foci("curse"), 6946821);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusEffectHeal::new, foci("heal"), 14548997);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusModScatter::new, foci("scatter"), 10066329);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusModSplitTarget::new, foci("split_target"), 10066329);
        thaumcraft.api.casters.FocusEngine.registerElement(thaumcraft.common.items.casters.foci.FocusModSplitTrajectory::new, foci("split_trajectory"), 10066329);
    }

    private static net.minecraft.resources.ResourceLocation foci(String name) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/foci/" + name + ".png");
    }
}
