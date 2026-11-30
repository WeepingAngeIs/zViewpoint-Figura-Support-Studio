package dev.anya.viewpoint.server;

import dev.anya.viewpoint.core.CameraRules;
import dev.anya.viewpoint.network.StudioNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ServerPolicy {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue PUBLISH;
    public static final ModConfigSpec.DoubleValue MAXIMUM;
    private static StudioNetwork.ZoomCap previous;
    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Optional cooperative policy for Viewpoint Figura Support Studio clients only.",
                "Does not constrain other clients; this is not an anti-cheat.").push("companion");
        PUBLISH = builder.comment("Publish on a dedicated server. Ordinary camera use does not require this companion.")
                .define("publishZoomCap", false);
        MAXIMUM = builder.comment("Maximum eye-to-camera distance in blocks, including shoulder offsets.",
                "Walls may shorten this further. Local close zoom remains available.")
                .defineInRange("maxThirdPersonDistance", 8.0, CameraRules.CLOSE_DISTANCE, CameraRules.MAX_DISTANCE);
        builder.pop();
        SPEC = builder.build();
    }
    private ServerPolicy() { }
    public static StudioNetwork.ZoomCap snapshot() {
        return new StudioNetwork.ZoomCap(PUBLISH.get(), CameraRules.receivedCap(MAXIMUM.get()));
    }
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.server.isDedicatedServer())
            StudioNetwork.publish(player, snapshot());
    }
    public static void tick(ServerTickEvent.Post event) {
        if (!event.getServer().isDedicatedServer() || event.getServer().getTickCount() % 20 != 0) return;
        StudioNetwork.ZoomCap now = snapshot();
        if (!now.equals(previous)) {
            previous = now;
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) StudioNetwork.publish(player, now);
        }
    }
    public static void stopped(ServerStoppedEvent event) { previous = null; }
}
