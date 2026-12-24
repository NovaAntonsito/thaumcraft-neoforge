package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.construct.EntityArcaneBore;

/** Port of PacketFXBoreDig: an arcane bore starts on a block, which takes it delay ticks. */
public record PacketFXBoreDig(BlockPos pos, int bore, int delay) implements CustomPacketPayload {
    public static final Type<PacketFXBoreDig> TYPE = new Type<>(Thaumcraft.id("fx_bore_dig"));

    public static final StreamCodec<ByteBuf, PacketFXBoreDig> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, PacketFXBoreDig::pos,
            ByteBufCodecs.VAR_INT, PacketFXBoreDig::bore, ByteBufCodecs.VAR_INT, PacketFXBoreDig::delay, PacketFXBoreDig::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketFXBoreDig msg, IPayloadContext context) {
        if (context.player().level().getEntity(msg.bore) instanceof EntityArcaneBore bore) {
            bore.startDigFx(msg.pos, msg.delay);
        }
    }
}
