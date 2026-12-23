package thaumcraft.common.lib.network.fx;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.TelegraphRenderer;

/**
 * The mark of an attack about to land: pink fibres on the floor that fill up until the blow. A lane starts at the
 * position and runs along the yaw; a circle has its center there and the length as radius; a cone opens from the
 * position along the yaw, up to its width at the far end.
 */
public record PacketFXTelegraph(int owner, Shape shape, double x, double y, double z, float yaw, float length, float width, int ticks)
        implements CustomPacketPayload {
    public enum Shape {
        LANE, CIRCLE, CONE
    }

    /** How wide a cone is where it starts, about a body. */
    private static final float CONE_START = 0.8f;

    /** Half the width of a cone at some distance from its start. */
    public static float coneHalfWidth(float along, float length, float farWidth) {
        return (CONE_START + (farWidth - CONE_START) * along / length) / 2.0f;
    }

    public static final Type<PacketFXTelegraph> TYPE = new Type<>(Thaumcraft.id("fx_telegraph"));

    public static final StreamCodec<FriendlyByteBuf, PacketFXTelegraph> STREAM_CODEC = StreamCodec.of((buf, m) -> {
        buf.writeVarInt(m.owner);
        buf.writeEnum(m.shape);
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
        buf.writeFloat(m.yaw);
        buf.writeFloat(m.length);
        buf.writeFloat(m.width);
        buf.writeVarInt(m.ticks);
    }, buf -> new PacketFXTelegraph(buf.readVarInt(), buf.readEnum(Shape.class), buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketFXTelegraph message, IPayloadContext context) {
        TelegraphRenderer.add(message);
    }
}
