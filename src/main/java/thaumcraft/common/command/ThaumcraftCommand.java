package thaumcraft.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ResearchStage;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.taint.TaintColony;
import thaumcraft.common.taint.TaintStructure;
import thaumcraft.common.taint.TaintTerrain;
import thaumcraft.common.lib.network.playerdata.PacketSyncKnowledge;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.research.ResearchNoteManager;
import thaumcraft.common.world.voidrealm.VoidDim;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import java.util.Map;
import java.util.function.Supplier;
import thaumcraft.common.config.ConfigBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.PlayerWarp.EnumWarpType;
import thaumcraft.common.registry.TCAttachments;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.api.capabilities.PlayerAspects;
import thaumcraft.common.lib.network.playerdata.PacketAspectPool;

/**
 * Debug commands:
 * <ul>
 * <li>/thaumcraft aspects: aspects of the held item, and reduced to primals.</li>
 * <li>/thaumcraft aura: vis, flux and base of the current chunk.</li>
 * <li>/thaumcraft aura add|drain vis|flux &lt;amount&gt;</li>
 * <li>/thaumcraft warp get [player]</li>
 * <li>/thaumcraft warp add &lt;player&gt; &lt;permanent|normal|temporary&gt; &lt;amount&gt;</li>
 * <li>/thaumcraft findore &lt;amber|cinnabar|quartz&gt; [radius in chunks]: teleports to the nearest one.</li>
 * <li>/thaumcraft research list | &lt;player&gt; &lt;list|all|reset|&lt;research&gt;&gt; | &lt;player&gt; revoke &lt;research&gt; (original)</li>
 * <li>/thaumcraft locate barrow: the nearest known barrow, with a link to teleport there (not in the original)</li>
 * <li>/thaumcraft taint info: the infestation of the nearest taint seed (not in the original)</li>
 * <li>/thaumcraft taint tier &lt;1-3&gt;: brings it to that tier at once, structures included; plants a seed if there is none near</li>
 * <li>/thaumcraft taint grow &lt;structure&gt;: grows one structure around it at once</li>
 * <li>/thaumcraft reset [player]: everything Thaumcraft remembers about the player, as if new (not in the original)</li>
 * <li>/thaumcraft reload: re-reads the research files (original)</li>
 * <li>/thaumcraft maze export: the maze cells as structure templates (not in the original)</li>
 * <li>/thaumcraft aspects &lt;player&gt; research &lt;aspect|all&gt; | add|set &lt;aspect|all&gt; &lt;amount&gt;: the aspect pool (Reborn's /oldresearch)</li>
 * </ul>
 */
public final class ThaumcraftCommand {
    private ThaumcraftCommand() {
    }

    /** Dream branch: every kind of maze cell, saved as a structure template to rework with structure blocks. */
    private static int exportMaze(CommandSourceStack source) {
        List<String> saved = thaumcraft.common.world.dim.MazeExport.exportAll(source.getLevel());
        source.sendSuccess(() -> Component.literal("Saved " + saved.size() + " maze structures to generated/thaumcraft/structures/maze: "
                + String.join(", ", saved)), true);
        return saved.size();
    }

    /** The nearest barrow recorded by MoundLocations, as vanilla /locate shows it. */
    private static int locateBarrow(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        thaumcraft.common.world.objects.MoundLocations data = thaumcraft.common.world.objects.MoundLocations.get(level);
        BlockPos from = BlockPos.containing(source.getPosition());
        BlockPos b = data.nearest(from);
        if (b == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.barrow.none"));
            return 0;
        }
        int dist = net.minecraft.util.Mth.floor(Math.sqrt(from.distSqr(new BlockPos(b.getX(), from.getY(), b.getZ()))));
        Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(
                Component.translatable("chat.coordinates", b.getX(), b.getY(), b.getZ())).withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                        "/tp @s " + b.getX() + " " + b.getY() + " " + b.getZ()))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.barrow.found", coords, dist, data.count()), false);
        return dist;
    }

    private static final double TAINT_RANGE = 64.0;

    /** Tier, infected blocks, flux, mobs and structures of the nearest infestation. */
    private static int taintInfo(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        TaintColony colony = TaintColony.nearest(level, BlockPos.containing(source.getPosition()), TAINT_RANGE);
        if (colony == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.taint.none"));
            return 0;
        }
        BlockPos pos = colony.getSeed().blockPosition();
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.taint.info", colony.getTier(), pos.getX(), pos.getY(), pos.getZ(),
                colony.getInfected(), Math.round(colony.getFlux() * 100.0f), colony.countMobs(level)), false);
        colony.getStructures().forEach((p, kind) -> source.sendSuccess(() -> Component.literal("- ").append(kind.block().getName())
                .append(" (" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ")"), false));
        return colony.getTier();
    }

    /** Simulates an infestation of the tier around the nearest seed, or a new one in front of whoever asks. */
    private static int taintTier(CommandSourceStack source, int tier) {
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());
        TaintColony colony = TaintColony.nearest(level, from, TAINT_RANGE);
        if (colony == null) {
            net.minecraft.world.phys.Vec3 look = net.minecraft.world.phys.Vec3.directionFromRotation(0.0f, source.getRotation().y);
            BlockPos ground = TaintTerrain.surface(level, from.offset(net.minecraft.util.Mth.floor(look.x * 12.0), 0, net.minecraft.util.Mth.floor(look.z * 12.0)), 16);
            EntityTaintSeed seed = new EntityTaintSeed(level);
            if (ground != null) seed.moveTo(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, 0.0f, 0.0f);
            if (ground == null || !level.addFreshEntity(seed)) {
                source.sendFailure(Component.translatable("commands.thaumcraft.taint.no_room"));
                return 0;
            }
            colony = seed.getColony();
        }
        int grown = colony.growTo(level, tier);
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.taint.tier", tier, grown), true);
        return tier;
    }

    private static int taintGrow(CommandSourceStack source, String id) {
        ServerLevel level = source.getLevel();
        TaintStructure kind = Arrays.stream(TaintStructure.values()).filter(k -> k.id().equals(id)).findFirst().orElse(null);
        TaintColony colony = TaintColony.nearest(level, BlockPos.containing(source.getPosition()), TAINT_RANGE);
        if (kind == null || colony == null || !colony.growNow(level, kind)) {
            source.sendFailure(Component.translatable(colony == null ? "commands.thaumcraft.taint.none" : "commands.thaumcraft.taint.no_room"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.taint.grown", kind.block().getName()), true);
        return 1;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("thaumcraft")
                .then(Commands.literal("reset")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> resetAll(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> resetAll(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("maze")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("export").executes(ctx -> exportMaze(ctx.getSource()))))
                .then(Commands.literal("locate")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("barrow").executes(ctx -> locateBarrow(ctx.getSource()))))
                .then(Commands.literal("taint")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("info").executes(ctx -> taintInfo(ctx.getSource())))
                        .then(Commands.literal("tier").then(Commands.argument("tier", IntegerArgumentType.integer(1, TaintColony.MAX_TIER))
                                .executes(ctx -> taintTier(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier")))))
                        .then(Commands.literal("grow").then(Commands.argument("structure", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(TaintStructure.values()).map(TaintStructure::id), builder))
                                .executes(ctx -> taintGrow(ctx.getSource(), StringArgumentType.getString(ctx, "structure"))))))
                .then(Commands.literal("findore")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("ore", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ORES.keySet(), builder))
                                .executes(ctx -> findOre(ctx.getSource(), StringArgumentType.getString(ctx, "ore"), 8))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 32))
                                        .executes(ctx -> findOre(ctx.getSource(), StringArgumentType.getString(ctx, "ore"),
                                                IntegerArgumentType.getInteger(ctx, "radius"))))))
                .then(Commands.literal("aspects")
                        .executes(ctx -> showHeldAspects(ctx.getSource())))
                .then(Commands.literal("aura")
                        .executes(ctx -> showAura(ctx.getSource()))
                        .then(Commands.literal("add")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("vis").then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> changeAura(ctx.getSource(), true, true, FloatArgumentType.getFloat(ctx, "amount")))))
                                .then(Commands.literal("flux").then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> changeAura(ctx.getSource(), false, true, FloatArgumentType.getFloat(ctx, "amount"))))))
                        .then(Commands.literal("drain")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("vis").then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> changeAura(ctx.getSource(), true, false, FloatArgumentType.getFloat(ctx, "amount")))))
                                .then(Commands.literal("flux").then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                        .executes(ctx -> changeAura(ctx.getSource(), false, false, FloatArgumentType.getFloat(ctx, "amount")))))))
                .then(Commands.literal("warp")
                        .then(Commands.literal("get")
                                .executes(ctx -> showWarp(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> showWarp(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("add")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("type", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        java.util.Arrays.stream(EnumWarpType.values()).map(EnumWarpType::getSerializedName), builder))
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(ctx -> addWarp(ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                StringArgumentType.getString(ctx, "type"),
                                                                IntegerArgumentType.getInteger(ctx, "amount"))))))))
                .then(Commands.literal("reload")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> reloadResearch(ctx.getSource())))
                .then(Commands.literal("research")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("list")
                                .executes(ctx -> listResearch(ctx.getSource())))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.literal("list")
                                        .executes(ctx -> listAllResearch(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                                .then(Commands.literal("all")
                                        .executes(ctx -> giveAllResearch(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> resetResearch(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                                .then(Commands.literal("revoke")
                                        .then(Commands.argument("research", StringArgumentType.greedyString())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(researchKeys(), builder))
                                                .executes(ctx -> revokeResearch(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "research")))))
                                .then(Commands.argument("research", StringArgumentType.greedyString())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(researchKeys(), builder))
                                        .executes(ctx -> giveResearch(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "research"))))))
                // Reborn's /oldresearch researchaspect|addaspect|setaspect, as /thaumcraft aspects <player> research|add|set.
                // Same literal as the held-item aspects above (Brigadier merges them), so the permission goes on the player node.
                .then(Commands.literal("aspects")
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("research")
                                        .then(Commands.argument("aspect", StringArgumentType.word())
                                                .suggests(ThaumcraftCommand::suggestAspects)
                                                .executes(ctx -> researchAspect(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "aspect")))))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("aspect", StringArgumentType.word())
                                                .suggests(ThaumcraftCommand::suggestAspects)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(ctx -> addAspect(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                                StringArgumentType.getString(ctx, "aspect"), IntegerArgumentType.getInteger(ctx, "amount"), false)))))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("aspect", StringArgumentType.word())
                                                .suggests(ThaumcraftCommand::suggestAspects)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                        .executes(ctx -> addAspect(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                                StringArgumentType.getString(ctx, "aspect"), IntegerArgumentType.getInteger(ctx, "amount"), true))))))));
    }

    private static List<String> researchKeys() {
        List<String> out = new ArrayList<>();
        for (ResearchCategory cat : ResearchCategories.researchCategories.values()) out.addAll(cat.research.keySet());
        return out;
    }

    private static int reloadResearch(CommandSourceStack source) {
        for (ResearchCategory rc : ResearchCategories.researchCategories.values()) rc.research.clear();
        ResearchManager.parseAllResearch();
        ResearchNoteManager.patchResearch();
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        return 1;
    }

    private static int listResearch(CommandSourceStack source) {
        for (String key : researchKeys()) source.sendSystemMessage(Component.literal("\u00a75" + key));
        return 1;
    }

    private static int giveResearch(CommandSourceStack source, ServerPlayer player, String research) {
        if (ResearchCategories.getResearch(research) == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.research.unknown"));
            return 0;
        }
        giveRecursiveResearch(player, research);
        PacketSyncKnowledge.sync(player);
        player.sendSystemMessage(Component.translatable("commands.thaumcraft.research.given", source.getTextName(), research));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        return 1;
    }

    public static void giveRecursiveResearch(Player player, String research) {
        if (research.contains("@")) research = research.substring(0, research.indexOf("@"));
        ResearchEntry res = ResearchCategories.getResearch(research);
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge.isResearchComplete(research)) return;
        if (res != null && res.getParents() != null) {
            for (String rsi : res.getParentsStripped()) giveRecursiveResearch(player, rsi);
        }
        if (res != null && res.getStages() != null) {
            for (ResearchStage page : res.getStages()) {
                if (page.getResearch() != null) {
                    for (String gr : page.getResearch()) ResearchManager.completeResearch(player, gr);
                }
            }
        }
        ResearchManager.completeResearch(player, research);
        for (ResearchCategory rc : ResearchCategories.researchCategories.values()) {
            for (ResearchEntry ri : rc.research.values()) {
                if (ri.getStages() == null) continue;
                for (ResearchStage stage : ri.getStages()) {
                    if (stage.getResearch() != null && Arrays.asList(stage.getResearch()).contains(research)) {
                        knowledge.setResearchFlag(ri.getKey(), PlayerKnowledge.EnumResearchFlag.PAGE);
                        break;
                    }
                }
            }
        }
        if (res != null && res.getSiblings() != null) {
            for (String rsi : res.getSiblings()) giveRecursiveResearch(player, rsi);
        }
    }

    private static int revokeResearch(CommandSourceStack source, ServerPlayer player, String research) {
        if (ResearchCategories.getResearch(research) == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.research.unknown"));
            return 0;
        }
        revokeRecursiveResearch(player, research);
        PacketSyncKnowledge.sync(player);
        player.sendSystemMessage(Component.translatable("commands.thaumcraft.research.removed", source.getTextName(), research));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        return 1;
    }

    public static void revokeRecursiveResearch(Player player, String research) {
        if (research.contains("@")) research = research.substring(0, research.indexOf("@"));
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (!knowledge.isResearchComplete(research)) return;
        for (ResearchCategory rc : ResearchCategories.researchCategories.values()) {
            for (ResearchEntry ri : List.copyOf(rc.research.values())) {
                if (ri.getParents() != null && knowledge.isResearchComplete(ri.getKey())) {
                    for (String rsi : ri.getParentsStripped()) {
                        if (rsi.equals(research)) revokeRecursiveResearch(player, ri.getKey());
                    }
                }
            }
        }
        knowledge.removeResearch(research);
    }

    private static int listAllResearch(CommandSourceStack source, ServerPlayer player) {
        String ss = String.join(", ", ThaumcraftCapabilities.getKnowledge(player).getResearchList());
        source.sendSystemMessage(Component.translatable("commands.thaumcraft.research.list", player.getName().getString()));
        source.sendSystemMessage(Component.literal("\u00a75" + ss));
        return 1;
    }

    private static int giveAllResearch(CommandSourceStack source, ServerPlayer player) {
        for (String key : researchKeys()) giveRecursiveResearch(player, key);
        markAllScanned(player);
        player.sendSystemMessage(Component.translatable("commands.thaumcraft.research.all_given", source.getTextName()));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        PacketSyncKnowledge.sync(player);
        return 1;
    }

    /**
     * Every item and entity type as if scanned: the keys of the scans that match each, and the "!" key of every
     * item, since crystals and other items keep their aspects on the stack and have none when empty.
     */
    private static void markAllScanned(ServerPlayer player) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        for (Item item : BuiltInRegistries.ITEM) {
            ScanningManager.markScanned(player, new ItemStack(item));
            knowledge.addResearch("!" + BuiltInRegistries.ITEM.getKey(item));
        }
        for (ThaumcraftApi.EntityTags et : ThaumcraftApi.scanEntities) {
            knowledge.addResearch("!" + BuiltInRegistries.ENTITY_TYPE.getKey(et.entityType));
        }
    }

    /** Research, knowledge points and scans, back to the research every player starts with. */
    private static void clearResearch(ServerPlayer player) {
        ThaumcraftCapabilities.getKnowledge(player).clear();
        for (ResearchCategory cat : ResearchCategories.researchCategories.values()) {
            for (ResearchEntry ri : cat.research.values()) {
                if (ri.hasMeta(ResearchEntry.EnumResearchMeta.AUTOUNLOCK)) ResearchManager.completeResearch(player, ri.getKey(), false);
            }
        }
    }

    /** Research, aspect pool, warp, and the maps, exchange times and void encounters of the player. Items stay. */
    public static void resetPlayer(ServerPlayer player) {
        clearResearch(player);
        PlayerAspects pool = ThaumcraftCapabilities.getAspects(player);
        pool.clear();
        ResearchNoteManager.topUpPrimals(pool);
        player.getData(TCAttachments.WARP).clear();
        CompoundTag dream = player.getData(TCAttachments.DREAM);
        // Inside the void it holds the way home.
        boolean inVoid = VoidDim.is(player.level());
        dream.getAllKeys().removeIf(key -> !(inVoid && key.equals("Void")));
        PacketSyncKnowledge.sync(player);
        player.syncData(TCAttachments.ASPECTS);
        player.syncData(TCAttachments.WARP);
    }

    private static int resetAll(CommandSourceStack source, ServerPlayer player) {
        resetPlayer(player);
        player.sendSystemMessage(Component.translatable("commands.thaumcraft.reset", source.getTextName()));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        return 1;
    }

    private static int resetResearch(CommandSourceStack source, ServerPlayer player) {
        clearResearch(player);
        player.sendSystemMessage(Component.translatable("commands.thaumcraft.research.reset", source.getTextName()));
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.success"), true);
        PacketSyncKnowledge.sync(player);
        return 1;
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestAspects(
            com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        List<String> list = new ArrayList<>(Aspect.aspects.keySet());
        list.add("all");
        return SharedSuggestionProvider.suggest(list, builder);
    }

    /** "all", or one aspect; null (with a failure message) for an unknown name. */
    private static List<Aspect> parseAspects(CommandSourceStack source, String name) {
        if (name.equals("all")) return new ArrayList<>(Aspect.aspects.values());
        Aspect aspect = Aspect.getAspect(name);
        if (aspect == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.aspects.invalid"));
            return null;
        }
        return List.of(aspect);
    }

    private static int researchAspect(CommandSourceStack source, ServerPlayer player, String name) {
        List<Aspect> aspects = parseAspects(source, name);
        if (aspects == null) return 0;
        PlayerAspects pool = ThaumcraftCapabilities.getAspects(player);
        int n = 0;
        for (Aspect aspect : aspects) {
            if (pool.researchAspect(aspect)) n++;
        }
        player.syncData(TCAttachments.ASPECTS);
        int count = n;
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.aspects.researched", count).withStyle(ChatFormatting.GREEN), true);
        return n;
    }

    /** addaspect (shown to the player as a gain) or setaspect. */
    private static int addAspect(CommandSourceStack source, ServerPlayer player, String name, int amount, boolean set) {
        List<Aspect> aspects = parseAspects(source, name);
        if (aspects == null) return 0;
        PlayerAspects pool = ThaumcraftCapabilities.getAspects(player);
        for (Aspect aspect : aspects) {
            if (set) {
                pool.setAspectCount(aspect, amount);
            } else {
                pool.addToAspectPool(aspect, amount);
                PacketDistributor.sendToPlayer(player, new PacketAspectPool(aspect.getTag(), amount, pool.aspectCount(aspect)));
            }
        }
        if (set) player.syncData(TCAttachments.ASPECTS);
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.aspects.done").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static final Map<String, Supplier<Block>> ORES = Map.of(
            "amber", ConfigBlocks.oreAmber,
            "cinnabar", ConfigBlocks.oreCinnabar,
            "quartz", ConfigBlocks.oreQuartz);

    /** Scans the chunks around the player (generating them if needed) and teleports next to the closest ore. */
    private static int findOre(CommandSourceStack source, String name, int radius) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Supplier<Block> ore = ORES.get(name);
        if (ore == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.findore.unknown", name));
            return 0;
        }
        Block block = ore.get();
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        ChunkPos center = new ChunkPos(origin);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        int found = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(block))) continue;
                    int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        if (!section.getBlockState(x, y, z).is(block)) continue;
                        found++;
                        pos.set(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z);
                        double d = pos.distSqr(origin);
                        if (d < bestDist) {
                            bestDist = d;
                            best = pos.immutable();
                        }
                    }
                }
            }
        }
        if (best == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.findore.none", block.getName(), radius));
            return 0;
        }
        BlockPos target = findStandingSpot(level, best);
        player.teleportTo(level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, player.getYRot(), player.getXRot());
        BlockPos orePos = best;
        int total = found;
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.findore.found", block.getName(),
                orePos.getX(), orePos.getY(), orePos.getZ(), total), false);
        return total;
    }

    /** A 2-block-high air space near the ore, so the player does not suffocate. Falls back to the ore itself. */
    private static BlockPos findStandingSpot(ServerLevel level, BlockPos ore) {
        for (int r = 1; r <= 4; r++) {
            for (BlockPos p : BlockPos.betweenClosed(ore.offset(-r, -r, -r), ore.offset(r, r, r))) {
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                        && !level.getBlockState(p.below()).isAir()) {
                    return p.immutable();
                }
            }
        }
        return ore;
    }

    private static int showHeldAspects(CommandSourceStack source) throws CommandSyntaxException {
        ItemStack stack = source.getPlayerOrException().getMainHandItem();
        AspectList aspects = AspectHelper.getObjectAspects(stack);
        if (aspects.isEmpty()) {
            source.sendFailure(Component.translatable("commands.thaumcraft.aspects.none", stack.getHoverName()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.aspects.header", stack.getHoverName()).append(" ").append(format(aspects)), false);
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.aspects.primals").append(" ").append(format(AspectHelper.reduceToPrimals(aspects))), false);
        return aspects.size();
    }

    private static MutableComponent format(AspectList list) {
        MutableComponent out = Component.empty();
        boolean first = true;
        for (Aspect aspect : list.getAspectsSortedByAmount()) {
            if (!first) out.append(", ");
            out.append(aspect.getDisplayName()).append(" " + list.getAmount(aspect));
            first = false;
        }
        return out;
    }

    private static int showAura(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        String vis = String.format("%.1f", AuraHelper.getVis(level, pos));
        String flux = String.format("%.1f", AuraHelper.getFlux(level, pos));
        int base = AuraHelper.getAuraBase(level, pos);
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.aura.get", pos.getX() >> 4, pos.getZ() >> 4, vis, flux, base), false);
        return (int) AuraHelper.getVis(level, pos);
    }

    private static int changeAura(CommandSourceStack source, boolean vis, boolean add, float amount) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        if (vis && add) AuraHelper.addVis(level, pos, amount);
        else if (vis) AuraHelper.drainVis(level, pos, amount, false);
        else if (add) AuraHelper.polluteAura(level, pos, amount, false);
        else AuraHelper.drainFlux(level, pos, amount, false);
        return showAura(source);
    }

    private static int showWarp(CommandSourceStack source, ServerPlayer player) {
        PlayerWarp warp = player.getData(TCAttachments.WARP);
        source.sendSuccess(() -> Component.translatable("commands.thaumcraft.warp.get", player.getDisplayName(),
                warp.get(EnumWarpType.PERMANENT), warp.get(EnumWarpType.NORMAL), warp.get(EnumWarpType.TEMPORARY), warp.getTotal()), false);
        return warp.getTotal();
    }

    private static int addWarp(CommandSourceStack source, ServerPlayer player, String typeName, int amount) {
        EnumWarpType type = null;
        for (EnumWarpType t : EnumWarpType.values()) if (t.getSerializedName().equals(typeName)) type = t;
        if (type == null) {
            source.sendFailure(Component.translatable("commands.thaumcraft.warp.bad_type", typeName));
            return 0;
        }
        PlayerWarp warp = player.getData(TCAttachments.WARP);
        warp.add(type, amount);
        player.syncData(TCAttachments.WARP);
        return showWarp(source, player);
    }
}
