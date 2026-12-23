package thaumcraft.common.lib.network.misc;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerInfusionGuide;

/** The confirm seal of the infusion guide: put the ingredients of this recipe on the pedestals. Not in Thaumcraft. */
public record PacketInfusionGuideToServer(int containerId, ResourceLocation recipe) implements CustomPacketPayload {
    public static final Type<PacketInfusionGuideToServer> TYPE = new Type<>(Thaumcraft.id("infusion_guide_confirm"));
    public static final StreamCodec<ByteBuf, PacketInfusionGuideToServer> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketInfusionGuideToServer::containerId,
            ResourceLocation.STREAM_CODEC, PacketInfusionGuideToServer::recipe,
            PacketInfusionGuideToServer::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketInfusionGuideToServer msg, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof ContainerInfusionGuide menu
                && menu.containerId == msg.containerId && menu.stillValid(player)) {
            menu.confirm(player, msg.recipe);
        }
    }
}
