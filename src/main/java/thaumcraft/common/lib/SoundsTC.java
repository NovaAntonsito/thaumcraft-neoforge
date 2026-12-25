package thaumcraft.common.lib;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;

/** Port of SoundsTC. Only the sounds used so far; the rest come with their features. */
public final class SoundsTC {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Thaumcraft.MODID);

    public static final Supplier<SoundEvent> BUBBLE = register("bubble");
    public static final Supplier<SoundEvent> SPILL = register("spill");
    public static final Supplier<SoundEvent> DUST = register("dust");
    public static final Supplier<SoundEvent> JAR = register("jar");
    public static final Supplier<SoundEvent> PAGE = register("page");
    public static final Supplier<SoundEvent> PAGETURN = register("pageturn");
    public static final Supplier<SoundEvent> KEY = register("key");
    public static final Supplier<SoundEvent> WRITE = register("write");
    public static final Supplier<SoundEvent> CLACK = register("clack");
    public static final Supplier<SoundEvent> POOF = register("poof");
    public static final Supplier<SoundEvent> CRAFTSTART = register("craftstart");
    public static final Supplier<SoundEvent> CRAFTFAIL = register("craftfail");
    public static final Supplier<SoundEvent> INFUSER = register("infuser");
    public static final Supplier<SoundEvent> INFUSERSTART = register("infuserstart");
    public static final Supplier<SoundEvent> WAND = register("wand");
    public static final Supplier<SoundEvent> WANDFAIL = register("wandfail");
    public static final Supplier<SoundEvent> ZAP = register("zap");
    public static final Supplier<SoundEvent> RUMBLE = register("rumble");
    public static final Supplier<SoundEvent> WIND = register("wind");
    public static final Supplier<SoundEvent> HHON = register("hhon");
    public static final Supplier<SoundEvent> HHOFF = register("hhoff");
    public static final Supplier<SoundEvent> ERASE = register("erase");
    public static final Supplier<SoundEvent> LEARN = register("learn");
    public static final Supplier<SoundEvent> SCAN = register("scan");
    public static final Supplier<SoundEvent> TICKS = register("ticks");
    public static final Supplier<SoundEvent> CREAK = register("creak");
    public static final Supplier<SoundEvent> COINS = register("coins");
    public static final Supplier<SoundEvent> SQUEEK = register("squeek");
    public static final Supplier<SoundEvent> TOOL = register("tool");
    public static final Supplier<SoundEvent> PUMP = register("pump");
    public static final Supplier<SoundEvent> EVILPORTAL = register("evilportal");
    public static final Supplier<SoundEvent> BRAIN = register("brain");
    public static final Supplier<SoundEvent> CRYSTAL = register("crystal");
    public static final Supplier<SoundEvent> GORE = register("gore");
    public static final Supplier<SoundEvent> WISPLIVE = register("wisplive");
    public static final Supplier<SoundEvent> WISPDEAD = register("wispdead");
    public static final Supplier<SoundEvent> PECH_IDLE = register("pech_idle");
    public static final Supplier<SoundEvent> PECH_TRADE = register("pech_trade");
    public static final Supplier<SoundEvent> PECH_DICE = register("pech_dice");
    public static final Supplier<SoundEvent> ICE = register("ice");
    public static final Supplier<SoundEvent> PECH_HIT = register("pech_hit");
    public static final Supplier<SoundEvent> PECH_DEATH = register("pech_death");
    public static final Supplier<SoundEvent> PECH_CHARGE = register("pech_charge");
    public static final Supplier<SoundEvent> TENTACLE = register("tentacle");
    public static final Supplier<SoundEvent> SWARM = register("swarm");
    public static final Supplier<SoundEvent> SWARMATTACK = register("swarmattack");
    public static final Supplier<SoundEvent> FLY = register("fly");
    public static final Supplier<SoundEvent> SHOCK = register("shock");
    public static final Supplier<SoundEvent> MONOLITH = register("monolith");
    public static final Supplier<SoundEvent> EGATTACK = register("egattack");
    public static final Supplier<SoundEvent> CHANT = register("chant");
    public static final Supplier<SoundEvent> CRABCLAW = register("crabclaw");
    public static final Supplier<SoundEvent> CRABDEATH = register("crabdeath");
    public static final Supplier<SoundEvent> CRABTALK = register("crabtalk");
    public static final Supplier<SoundEvent> EGIDLE = register("egidle");
    public static final Supplier<SoundEvent> EGDEATH = register("egdeath");
    public static final Supplier<SoundEvent> EGSCREECH = register("egscreech");
    public static final Supplier<SoundEvent> HEARTBEAT = register("heartbeat");
    public static final Supplier<SoundEvent> URNBREAK = register("urnbreak");
    public static final Supplier<SoundEvent> JACOBS = register("jacobs");
    public static final Supplier<SoundEvent> WHISPERS = register("whispers");
    public static final Supplier<SoundEvent> RUNICSHIELDCHARGE = register("runicshieldcharge");

    // Not in the original: made for this port by tools/gen_dungeon_sounds.py.
    public static final Supplier<SoundEvent> ELDRITCH_LOCK_GRIND = register("eldritch_lock_grind");
    public static final Supplier<SoundEvent> ELDRITCH_LOCK_CUBE = register("eldritch_lock_cube");
    public static final Supplier<SoundEvent> ELDRITCH_LOCK_RING = register("eldritch_lock_ring");
    public static final Supplier<SoundEvent> ELDRITCH_LOCK_OPEN = register("eldritch_lock_open");
    public static final Supplier<SoundEvent> ELDRITCH_TRAP = register("eldritch_trap");

    // The tainted hosts, made by tools/gen_taint_mob_sounds.py. The warnings last as long as the WARN phase of each mob.
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_IDLE = register("tainted_zombie_idle");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_HURT = register("tainted_zombie_hurt");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_DEATH = register("tainted_zombie_death");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_WARN = register("tainted_zombie_warn");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_CHARGE = register("tainted_zombie_charge");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_CHEW = register("tainted_zombie_chew");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_SPIT = register("tainted_zombie_spit");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_IDLE = register("tainted_silverfish_idle");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_HURT = register("tainted_silverfish_hurt");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_DEATH = register("tainted_silverfish_death");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_DIG = register("tainted_silverfish_dig");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_TUNNEL = register("tainted_silverfish_tunnel");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_WARN = register("tainted_silverfish_warn");
    public static final Supplier<SoundEvent> TAINTED_SILVERFISH_BURST = register("tainted_silverfish_burst");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_IDLE = register("tainted_spider_idle");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_HURT = register("tainted_spider_hurt");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_DEATH = register("tainted_spider_death");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_WARN = register("tainted_spider_warn");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_LEAP = register("tainted_spider_leap");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_LAND = register("tainted_spider_land");
    public static final Supplier<SoundEvent> TAINTED_SPIDER_BEAT = register("tainted_spider_beat");
    public static final Supplier<SoundEvent> TAINTED_HUSK_IDLE = register("tainted_husk_idle");
    public static final Supplier<SoundEvent> TAINTED_HUSK_HURT = register("tainted_husk_hurt");
    public static final Supplier<SoundEvent> TAINTED_HUSK_DEATH = register("tainted_husk_death");
    public static final Supplier<SoundEvent> TAINTED_HUSK_WARN = register("tainted_husk_warn");
    public static final Supplier<SoundEvent> TAINTED_HUSK_BREATH = register("tainted_husk_breath");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_IDLE = register("tainted_skeleton_idle");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_HURT = register("tainted_skeleton_hurt");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_DEATH = register("tainted_skeleton_death");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_WARN = register("tainted_skeleton_warn");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_LEAP = register("tainted_skeleton_leap");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_BITE = register("tainted_skeleton_bite");
    public static final Supplier<SoundEvent> TAINTED_SKELETON_RETURN = register("tainted_skeleton_return");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_IDLE = register("tainted_endermite_idle");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_HURT = register("tainted_endermite_hurt");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_DEATH = register("tainted_endermite_death");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_WARN = register("tainted_endermite_warn");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_BURST = register("tainted_endermite_burst");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_BITE = register("tainted_endermite_bite");
    public static final Supplier<SoundEvent> TAINTED_ENDERMITE_GATHER = register("tainted_endermite_gather");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_VILLAGER_IDLE = register("tainted_zombie_villager_idle");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_VILLAGER_HURT = register("tainted_zombie_villager_hurt");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_VILLAGER_DEATH = register("tainted_zombie_villager_death");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_VILLAGER_WARN = register("tainted_zombie_villager_warn");
    public static final Supplier<SoundEvent> TAINTED_ZOMBIE_VILLAGER_SCREAM = register("tainted_zombie_villager_scream");
    public static final Supplier<SoundEvent> TAINTED_SLIME_IDLE = register("tainted_slime_idle");
    public static final Supplier<SoundEvent> TAINTED_SLIME_HURT = register("tainted_slime_hurt");
    public static final Supplier<SoundEvent> TAINTED_SLIME_DEATH = register("tainted_slime_death");
    public static final Supplier<SoundEvent> TAINTED_SLIME_HOP = register("tainted_slime_hop");
    public static final Supplier<SoundEvent> TAINTED_SLIME_WARN = register("tainted_slime_warn");
    public static final Supplier<SoundEvent> TAINTED_SLIME_LEAP = register("tainted_slime_leap");
    public static final Supplier<SoundEvent> TAINTED_SLIME_SWALLOW = register("tainted_slime_swallow");
    public static final Supplier<SoundEvent> TAINTED_SLIME_DIGEST = register("tainted_slime_digest");
    public static final Supplier<SoundEvent> TAINTED_SLIME_SPIT = register("tainted_slime_spit");
    public static final Supplier<SoundEvent> TAINTED_CREEPER_HURT = register("tainted_creeper_hurt");
    public static final Supplier<SoundEvent> TAINTED_CREEPER_DEATH = register("tainted_creeper_death");
    public static final Supplier<SoundEvent> TAINTED_CREEPER_WARN = register("tainted_creeper_warn");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_IDLE = register("tainted_phantom_idle");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_HURT = register("tainted_phantom_hurt");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_DEATH = register("tainted_phantom_death");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_WARN = register("tainted_phantom_warn");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_DIVE = register("tainted_phantom_dive");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_SHUT = register("tainted_phantom_shut");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_CRUSH = register("tainted_phantom_crush");
    public static final Supplier<SoundEvent> TAINTED_PHANTOM_DROP = register("tainted_phantom_drop");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_IDLE = register("tainted_pillager_idle");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_HURT = register("tainted_pillager_hurt");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_DEATH = register("tainted_pillager_death");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_WARN = register("tainted_pillager_warn");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_SHOOT = register("tainted_pillager_shoot");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_HIT = register("tainted_pillager_hit");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_GRIND = register("tainted_pillager_grind");
    public static final Supplier<SoundEvent> TAINTED_PILLAGER_RETURN = register("tainted_pillager_return");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_IDLE = register("tainted_brainy_zombie_idle");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_HURT = register("tainted_brainy_zombie_hurt");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_DEATH = register("tainted_brainy_zombie_death");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_WARN = register("tainted_brainy_zombie_warn");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_LASH = register("tainted_brainy_zombie_lash");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_JERK = register("tainted_brainy_zombie_jerk");
    public static final Supplier<SoundEvent> TAINTED_BRAINY_ZOMBIE_SLAM = register("tainted_brainy_zombie_slam");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_IDLE = register("tainted_inhabited_zombie_idle");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_HURT = register("tainted_inhabited_zombie_hurt");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_DEATH = register("tainted_inhabited_zombie_death");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_WARN = register("tainted_inhabited_zombie_warn");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_THROW = register("tainted_inhabited_zombie_throw");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_BITE = register("tainted_inhabited_zombie_bite");
    public static final Supplier<SoundEvent> TAINTED_INHABITED_ZOMBIE_RETURN = register("tainted_inhabited_zombie_return");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_IDLE = register("tainted_enderman_idle");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_HURT = register("tainted_enderman_hurt");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_DEATH = register("tainted_enderman_death");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_WARN = register("tainted_enderman_warn");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_STRIKE = register("tainted_enderman_strike");
    public static final Supplier<SoundEvent> TAINTED_ENDERMAN_CLOSE = register("tainted_enderman_close");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_IDLE = register("tainted_evoker_idle");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_HURT = register("tainted_evoker_hurt");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_DEATH = register("tainted_evoker_death");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_WARN = register("tainted_evoker_warn");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_OPEN = register("tainted_evoker_open");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_BITE = register("tainted_evoker_bite");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_SPIT = register("tainted_evoker_spit");
    public static final Supplier<SoundEvent> TAINTED_EVOKER_SUMMON = register("tainted_evoker_summon");
    public static final Supplier<SoundEvent> TAINTED_VEX_IDLE = register("tainted_vex_idle");
    public static final Supplier<SoundEvent> TAINTED_VEX_HURT = register("tainted_vex_hurt");
    public static final Supplier<SoundEvent> TAINTED_VEX_DEATH = register("tainted_vex_death");
    public static final Supplier<SoundEvent> TAINTED_VEX_WARN = register("tainted_vex_warn");
    public static final Supplier<SoundEvent> TAINTED_VEX_DRILL = register("tainted_vex_drill");
    public static final Supplier<SoundEvent> TAINTED_VEX_HIT = register("tainted_vex_hit");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_IDLE = register("tainted_vindicator_idle");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_HURT = register("tainted_vindicator_hurt");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_DEATH = register("tainted_vindicator_death");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_WARN = register("tainted_vindicator_warn");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_SPIN = register("tainted_vindicator_spin");
    public static final Supplier<SoundEvent> TAINTED_VINDICATOR_CUT = register("tainted_vindicator_cut");
    public static final Supplier<SoundEvent> TAINTED_CULTIST_IDLE = register("tainted_cultist_idle");
    public static final Supplier<SoundEvent> TAINTED_CULTIST_HURT = register("tainted_cultist_hurt");
    public static final Supplier<SoundEvent> TAINTED_CULTIST_DEATH = register("tainted_cultist_death");
    public static final Supplier<SoundEvent> TAINTED_CULTIST_WARN = register("tainted_cultist_warn");
    public static final Supplier<SoundEvent> TAINTED_CULTIST_BEAM = register("tainted_cultist_beam");
    public static final Supplier<SoundEvent> TAINTED_ELDRITCH_CRAB_IDLE = register("tainted_eldritch_crab_idle");
    public static final Supplier<SoundEvent> TAINTED_ELDRITCH_CRAB_HURT = register("tainted_eldritch_crab_hurt");
    public static final Supplier<SoundEvent> TAINTED_ELDRITCH_CRAB_DEATH = register("tainted_eldritch_crab_death");
    public static final Supplier<SoundEvent> TAINTED_ELDRITCH_CRAB_WARN = register("tainted_eldritch_crab_warn");
    public static final Supplier<SoundEvent> TAINTED_ELDRITCH_CRAB_SHOOT = register("tainted_eldritch_crab_shoot");

    // The taint structures, the mother heart and the infested land, made by tools/gen_taint_zone_sounds.py.
    public static final Supplier<SoundEvent> TAINT_MORTAR_SWELL = register("taint_mortar_swell");
    public static final Supplier<SoundEvent> TAINT_MORTAR_FIRE = register("taint_mortar_fire");
    public static final Supplier<SoundEvent> TAINT_SPORE_BURST = register("taint_spore_burst");
    public static final Supplier<SoundEvent> TAINT_SIPHON_DRINK = register("taint_siphon_drink");
    public static final Supplier<SoundEvent> TAINT_SIPHON_BITE = register("taint_siphon_bite");
    public static final Supplier<SoundEvent> TAINT_WOMB_KICK = register("taint_womb_kick");
    public static final Supplier<SoundEvent> TAINT_WOMB_OPEN = register("taint_womb_open");
    public static final Supplier<SoundEvent> TAINT_WATCHER_SPOT = register("taint_watcher_spot");
    public static final Supplier<SoundEvent> TAINT_WATCHER_MARK = register("taint_watcher_mark");
    public static final Supplier<SoundEvent> TAINT_WATCHER_STRIKE = register("taint_watcher_strike");
    public static final Supplier<SoundEvent> TAINT_BELLOWS_IN = register("taint_bellows_in");
    public static final Supplier<SoundEvent> TAINT_BELLOWS_OUT = register("taint_bellows_out");
    public static final Supplier<SoundEvent> TAINT_RIBCAGE_CLOSE = register("taint_ribcage_close");
    public static final Supplier<SoundEvent> TAINT_RIBCAGE_OPEN = register("taint_ribcage_open");
    public static final Supplier<SoundEvent> TAINT_SHELL = register("taint_shell");
    public static final Supplier<SoundEvent> TAINT_GROW = register("taint_grow");
    public static final Supplier<SoundEvent> TAINT_COLLAPSE = register("taint_collapse");
    public static final Supplier<SoundEvent> TAINT_HEART_BEAT = register("taint_heart_beat");
    public static final Supplier<SoundEvent> TAINT_HEART_OPEN = register("taint_heart_open");
    public static final Supplier<SoundEvent> TAINT_HEART_CLOSE = register("taint_heart_close");
    public static final Supplier<SoundEvent> TAINT_HEART_HURT = register("taint_heart_hurt");
    public static final Supplier<SoundEvent> TAINT_HEART_DEATH = register("taint_heart_death");
    public static final Supplier<SoundEvent> TAINT_TIER_UP = register("taint_tier_up");
    public static final Supplier<SoundEvent> TAINT_ZONE_ENTER = register("taint_zone_enter");
    public static final Supplier<SoundEvent> TAINT_ZONE_DRIP = register("taint_zone_drip");
    public static final Supplier<SoundEvent> TAINT_ZONE_MOAN = register("taint_zone_moan");
    public static final Supplier<SoundEvent> TAINT_ZONE1 = register("taint_zone1");
    public static final Supplier<SoundEvent> TAINT_ZONE2 = register("taint_zone2");
    public static final Supplier<SoundEvent> TAINT_ZONE3 = register("taint_zone3");

    /** SoundsTC.JAR of the original: the block sound type of jars. */
    public static final SoundType SOUND_TYPE_JAR = new DeferredSoundType(0.5f, 1.0f, JAR, JAR, JAR, JAR, JAR);
    /** SoundsTC.CRYSTAL of the original: the block sound type of crystal clusters. */
    public static final SoundType SOUND_TYPE_CRYSTAL = new DeferredSoundType(0.5f, 1.0f, CRYSTAL, CRYSTAL, CRYSTAL, CRYSTAL, CRYSTAL);

    /** SoundsTC.URN of the original: the block sound type of the loot urns. */
    public static final SoundType SOUND_TYPE_URN = new DeferredSoundType(0.5f, 1.5f, URNBREAK, URNBREAK, URNBREAK, URNBREAK, URNBREAK);

    /** SoundsTC.GORE of the original: the block sound type of taint. */
    public static final SoundType SOUND_TYPE_GORE = new DeferredSoundType(0.5f, 1.0f, GORE, GORE, GORE, GORE, GORE);

    private SoundsTC() {
    }

    private static Supplier<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Thaumcraft.MODID, name)));
    }
}
