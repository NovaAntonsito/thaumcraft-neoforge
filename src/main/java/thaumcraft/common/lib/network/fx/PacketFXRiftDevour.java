package thaumcraft.common.lib.network.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.EntityFluxRift;

/** The giant rift has eaten a block: the client shows it flying into the tear. */
public record PacketFXRiftDevour(int rift, BlockPos pos, BlockState state) implements CustomPacketPayload {
    public static final Type<PacketFXRiftDevour> TYPE = new Type<>(Thaumcraft.id("fx_rift_devour"));

    public static final StreamCodec<FriendlyByteBuf, PacketFXRiftDevour> STREAM_CODEC = StreamCodec.of((buf, m) -> {
        buf.writeVarInt(m.rift);
        buf.writeBlockPos(m.pos);
        buf.writeVarInt(Block.getId(m.state));
    }, buf -> new PacketFXRiftDevour(buf.readVarInt(), buf.readBlockPos(), Block.stateById(buf.readVarInt())));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketFXRiftDevour message, IPayloadContext context) {
        if (context.player().level().getEntity(message.rift) instanceof EntityFluxRift rift && rift.isTear()) {
            rift.tearState().swallow(message.pos, message.state, rift.level().random);
        }
    }
}
