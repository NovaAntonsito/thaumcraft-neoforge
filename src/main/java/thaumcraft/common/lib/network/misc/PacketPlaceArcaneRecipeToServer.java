package thaumcraft.common.lib.network.misc;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.common.container.ContainerArcaneWorkbench;

/** A click on a recipe in the Thaumcraft page of the arcane workbench. */
public record PacketPlaceArcaneRecipeToServer(int containerId, ResourceLocation recipe, boolean all) implements CustomPacketPayload {
    public static final Type<PacketPlaceArcaneRecipeToServer> TYPE = new Type<>(Thaumcraft.id("place_arcane_recipe"));
    public static final StreamCodec<ByteBuf, PacketPlaceArcaneRecipeToServer> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketPlaceArcaneRecipeToServer::containerId,
            ResourceLocation.STREAM_CODEC, PacketPlaceArcaneRecipeToServer::recipe,
            ByteBufCodecs.BOOL, PacketPlaceArcaneRecipeToServer::all,
            PacketPlaceArcaneRecipeToServer::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PacketPlaceArcaneRecipeToServer msg, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
        if (!(player.containerMenu instanceof ContainerArcaneWorkbench menu) || menu.containerId != msg.containerId || !menu.stillValid(player)) return;
        player.server.getRecipeManager().byKey(msg.recipe).ifPresent(holder -> {
            if (holder.value() instanceof IArcaneRecipe recipe) menu.placeArcaneRecipe(recipe, msg.all);
        });
    }
}
