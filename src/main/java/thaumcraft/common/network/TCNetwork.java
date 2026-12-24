package thaumcraft.common.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import thaumcraft.common.aspects.ObjectAspects;
import thaumcraft.common.aspects.SyncObjectAspectsPayload;
import thaumcraft.common.lib.network.fx.PacketFXBlockArc;
import thaumcraft.common.lib.network.fx.PacketFXBlockMist;
import thaumcraft.common.lib.network.fx.PacketFXEssentiaSource;
import thaumcraft.common.lib.network.fx.PacketFXInfusionSource;
import thaumcraft.common.lib.network.fx.PacketFXScanSource;
import thaumcraft.common.lib.network.playerdata.PacketAspectPool;
import thaumcraft.common.lib.network.playerdata.PacketAspectDiscovery;
import thaumcraft.common.lib.network.playerdata.PacketAspectDiscoveryError;
import thaumcraft.common.lib.network.misc.PacketAuraToClient;
import thaumcraft.common.lib.network.playerdata.PacketGivePlayerNoteToServer;
import thaumcraft.common.lib.network.misc.PacketAspectPlaceToServer;
import thaumcraft.common.lib.network.misc.PacketAspectCombinationToServer;
import thaumcraft.common.lib.network.misc.PacketCopyPlayerNoteToServer;
import thaumcraft.common.lib.network.playerdata.PacketSyncKnowledge;
import thaumcraft.common.lib.network.playerdata.PacketSyncProgressToServer;
import thaumcraft.common.lib.network.playerdata.PacketSyncResearchFlagsToServer;
import thaumcraft.common.lib.network.misc.PacketPlaceArcaneRecipeToServer;
import thaumcraft.common.lib.network.misc.PacketSelectThaumotoriumRecipeToServer;

/** Packet registration. Replaces the SimpleNetworkWrapper in PacketHandler. */
public final class TCNetwork {
    private TCNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(SyncObjectAspectsPayload.TYPE, SyncObjectAspectsPayload.STREAM_CODEC, SyncObjectAspectsPayload::handle)
                .playToClient(PacketFXEssentiaSource.TYPE, PacketFXEssentiaSource.STREAM_CODEC, PacketFXEssentiaSource::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXBlockBamf.TYPE, thaumcraft.common.lib.network.fx.PacketFXBlockBamf.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXBlockBamf::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXRiftDevour.TYPE, thaumcraft.common.lib.network.fx.PacketFXRiftDevour.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXRiftDevour::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXPollute.TYPE, thaumcraft.common.lib.network.fx.PacketFXPollute.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXPollute::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXShield.TYPE, thaumcraft.common.lib.network.fx.PacketFXShield.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXShield::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXSlash.TYPE, thaumcraft.common.lib.network.fx.PacketFXSlash.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXSlash::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXTelegraph.TYPE, thaumcraft.common.lib.network.fx.PacketFXTelegraph.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXTelegraph::handle)
                .playToClient(thaumcraft.common.lib.network.misc.PacketTaintZone.TYPE, thaumcraft.common.lib.network.misc.PacketTaintZone.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketTaintZone::handle)
                .playToClient(PacketFXInfusionSource.TYPE, PacketFXInfusionSource.STREAM_CODEC, PacketFXInfusionSource::handle)
                .playToClient(PacketFXBlockArc.TYPE, PacketFXBlockArc.STREAM_CODEC, PacketFXBlockArc::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXBlockSparkle.TYPE, thaumcraft.common.lib.network.fx.PacketFXBlockSparkle.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXBlockSparkle::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXBlockZap.TYPE, thaumcraft.common.lib.network.fx.PacketFXBlockZap.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXBlockZap::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXBoreDig.TYPE, thaumcraft.common.lib.network.fx.PacketFXBoreDig.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXBoreDig::handle)
                .playToClient(PacketFXBlockMist.TYPE, PacketFXBlockMist.STREAM_CODEC, PacketFXBlockMist::handle)
                .playToClient(PacketFXScanSource.TYPE, PacketFXScanSource.STREAM_CODEC, PacketFXScanSource::handle)
                .playToClient(PacketSyncKnowledge.TYPE, PacketSyncKnowledge.STREAM_CODEC, PacketSyncKnowledge::handle)
                .playToServer(PacketSyncProgressToServer.TYPE, PacketSyncProgressToServer.STREAM_CODEC, PacketSyncProgressToServer::handle)
                .playToClient(PacketAspectPool.TYPE, PacketAspectPool.STREAM_CODEC, PacketAspectPool::handle)
                .playToClient(PacketAspectDiscovery.TYPE, PacketAspectDiscovery.STREAM_CODEC, PacketAspectDiscovery::handle)
                .playToClient(PacketAspectDiscoveryError.TYPE, PacketAspectDiscoveryError.STREAM_CODEC, PacketAspectDiscoveryError::handle)
                .playToClient(PacketAuraToClient.TYPE, PacketAuraToClient.STREAM_CODEC, PacketAuraToClient::handle)
                .playToClient(thaumcraft.common.lib.network.misc.PacketAuraAtlasToClient.TYPE, thaumcraft.common.lib.network.misc.PacketAuraAtlasToClient.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketAuraAtlasToClient::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketPointExchangeToServer.TYPE, thaumcraft.common.lib.network.misc.PacketPointExchangeToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketPointExchangeToServer::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketAuraAtlasRequestToServer.TYPE, thaumcraft.common.lib.network.misc.PacketAuraAtlasRequestToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketAuraAtlasRequestToServer::handle)
                .playToClient(thaumcraft.common.anomaly.PacketAnomalySync.TYPE, thaumcraft.common.anomaly.PacketAnomalySync.STREAM_CODEC,
                        thaumcraft.common.anomaly.PacketAnomalySync::handle)
                .playToClient(thaumcraft.common.anomaly.PacketAnomalyChoice.TYPE, thaumcraft.common.anomaly.PacketAnomalyChoice.STREAM_CODEC,
                        thaumcraft.common.anomaly.PacketAnomalyChoice::handle)
                .playToServer(thaumcraft.common.anomaly.PacketAnomalyChoose.TYPE, thaumcraft.common.anomaly.PacketAnomalyChoose.STREAM_CODEC,
                        thaumcraft.common.anomaly.PacketAnomalyChoose::handle)
                .playToServer(PacketGivePlayerNoteToServer.TYPE, PacketGivePlayerNoteToServer.STREAM_CODEC, PacketGivePlayerNoteToServer::handle)
                .playToServer(PacketAspectPlaceToServer.TYPE, PacketAspectPlaceToServer.STREAM_CODEC, PacketAspectPlaceToServer::handle)
                .playToServer(PacketAspectCombinationToServer.TYPE, PacketAspectCombinationToServer.STREAM_CODEC, PacketAspectCombinationToServer::handle)
                .playToServer(PacketCopyPlayerNoteToServer.TYPE, PacketCopyPlayerNoteToServer.STREAM_CODEC, PacketCopyPlayerNoteToServer::handle)
                .playToServer(PacketSyncResearchFlagsToServer.TYPE, PacketSyncResearchFlagsToServer.STREAM_CODEC, PacketSyncResearchFlagsToServer::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketGolemBuilderToServer.TYPE, thaumcraft.common.lib.network.misc.PacketGolemBuilderToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketGolemBuilderToServer::handle)
                .playToClient(thaumcraft.common.lib.network.misc.PacketGolemBuilderStuffToClient.TYPE, thaumcraft.common.lib.network.misc.PacketGolemBuilderStuffToClient.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketGolemBuilderStuffToClient::handle)
                .playToClient(thaumcraft.common.lib.network.misc.PacketSealToClient.TYPE, thaumcraft.common.lib.network.misc.PacketSealToClient.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketSealToClient::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketLogisticsRequestToServer.TYPE, thaumcraft.common.lib.network.misc.PacketLogisticsRequestToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketLogisticsRequestToServer::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketMiscStringToServer.TYPE, thaumcraft.common.lib.network.misc.PacketMiscStringToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketMiscStringToServer::handle)
                .playToServer(PacketPlaceArcaneRecipeToServer.TYPE, PacketPlaceArcaneRecipeToServer.STREAM_CODEC,
                        PacketPlaceArcaneRecipeToServer::handle)
                .playToServer(PacketSelectThaumotoriumRecipeToServer.TYPE, PacketSelectThaumotoriumRecipeToServer.STREAM_CODEC,
                        PacketSelectThaumotoriumRecipeToServer::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketInfusionGuideToServer.TYPE, thaumcraft.common.lib.network.misc.PacketInfusionGuideToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketInfusionGuideToServer::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXFocusEffect.TYPE, thaumcraft.common.lib.network.fx.PacketFXFocusEffect.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXFocusEffect::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXFocusPartImpact.TYPE, thaumcraft.common.lib.network.fx.PacketFXFocusPartImpact.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXFocusPartImpact::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXFocusPartImpactBurst.TYPE, thaumcraft.common.lib.network.fx.PacketFXFocusPartImpactBurst.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXFocusPartImpactBurst::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXZap.TYPE, thaumcraft.common.lib.network.fx.PacketFXZap.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXZap::handle)
                .playToClient(thaumcraft.common.lib.network.fx.PacketFXSonic.TYPE, thaumcraft.common.lib.network.fx.PacketFXSonic.STREAM_CODEC,
                        thaumcraft.common.lib.network.fx.PacketFXSonic::handle)
                .playToClient(thaumcraft.common.lib.network.misc.PacketMiscEvent.TYPE, thaumcraft.common.lib.network.misc.PacketMiscEvent.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketMiscEvent::handle)
                .playToClient(thaumcraft.common.lib.network.playerdata.PacketWarpMessage.TYPE, thaumcraft.common.lib.network.playerdata.PacketWarpMessage.STREAM_CODEC,
                        thaumcraft.common.lib.network.playerdata.PacketWarpMessage::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketItemKeyToServer.TYPE, thaumcraft.common.lib.network.misc.PacketItemKeyToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketItemKeyToServer::handle)
                .playToServer(thaumcraft.common.lib.network.misc.PacketFocusChangeToServer.TYPE, thaumcraft.common.lib.network.misc.PacketFocusChangeToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.misc.PacketFocusChangeToServer::handle)
                .playToServer(thaumcraft.common.lib.network.playerdata.PacketFocusNodesToServer.TYPE, thaumcraft.common.lib.network.playerdata.PacketFocusNodesToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.playerdata.PacketFocusNodesToServer::handle)
                .playToServer(thaumcraft.common.lib.network.playerdata.PacketFocusNameToServer.TYPE, thaumcraft.common.lib.network.playerdata.PacketFocusNameToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.playerdata.PacketFocusNameToServer::handle)
                .playToServer(thaumcraft.common.lib.network.playerdata.PacketPlayerFlagToServer.TYPE, thaumcraft.common.lib.network.playerdata.PacketPlayerFlagToServer.STREAM_CODEC,
                        thaumcraft.common.lib.network.playerdata.PacketPlayerFlagToServer::handle);
    }

    /** Sends a packet to every player within range of a point. Replaces sendToAllAround with a TargetPoint. */
    public static void sendToAllAround(net.minecraft.world.level.Level world, double x, double y, double z, double range,
                                       net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        if (world instanceof net.minecraft.server.level.ServerLevel sl) {
            PacketDistributor.sendToPlayersNear(sl, null, x, y, z, range, payload);
        }
    }

    public static void syncObjectAspects(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncObjectAspectsPayload(ObjectAspects.getEntries()));
    }
}
