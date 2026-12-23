package thaumcraft.common.lib.network.misc;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.TaintAmbience;

/** The tier of the infestation where the player stands, 0 for none, sent when it changes. For the ambience. */
public record PacketTaintZone(int tier) implements CustomPacketPayload {
    public static final Type<PacketTaintZone> TYPE = new Type<>(Thaumcraft.id("taint_zone"));

    public static final StreamCodec<FriendlyByteBuf, PacketTaintZone> STREAM_CODEC =
            StreamCodec.of((buf, m) -> buf.writeByte(m.tier), buf -> new PacketTaintZone(buf.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketTaintZone message, IPayloadContext context) {
        TaintAmbience.setTier(message.tier);
    }
}
