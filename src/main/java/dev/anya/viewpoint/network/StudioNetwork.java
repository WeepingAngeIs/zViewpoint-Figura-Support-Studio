package dev.anya.viewpoint.network;

import dev.anya.viewpoint.ViewpointStudio;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.function.BiConsumer;

public final class StudioNetwork {
    private StudioNetwork() { }
    // Installed by the client-only entry point. No client class is resolved on a dedicated server.
    public static BiConsumer<Connection, ZoomCap> clientPolicy = (connection, payload) -> { };
    public record ZoomCap(boolean enabled, double maximum) implements CustomPacketPayload {
        public static final Type<ZoomCap> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ViewpointStudio.ID, "zoom_cap"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ZoomCap> CODEC = StreamCodec.of(
                (buffer, value) -> { buffer.writeBoolean(value.enabled); buffer.writeDouble(value.maximum); },
                buffer -> new ZoomCap(buffer.readBoolean(), buffer.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(ZoomCap.TYPE, ZoomCap.CODEC, (payload, context) -> {
            Connection connection = context.connection();
            context.enqueueWork(() -> clientPolicy.accept(connection, payload));
        });
    }
    public static void publish(ServerPlayer player, ZoomCap policy) {
        if (player.connection != null && player.connection.hasChannel(ZoomCap.TYPE))
            PacketDistributor.sendToPlayer(player, policy);
    }
}
