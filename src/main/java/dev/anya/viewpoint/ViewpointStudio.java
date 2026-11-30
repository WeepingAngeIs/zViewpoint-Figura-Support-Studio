package dev.anya.viewpoint;

import dev.anya.viewpoint.network.StudioNetwork;
import dev.anya.viewpoint.server.ServerPolicy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ViewpointStudio.ID)
public final class ViewpointStudio {
    public static final String ID = "viewpointstudio";
    public static final Logger LOG = LoggerFactory.getLogger("Viewpoint Figura Support Studio");

    public ViewpointStudio(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ServerPolicy.SPEC, "viewpointstudio-server.toml");
        bus.addListener(StudioNetwork::register);
        NeoForge.EVENT_BUS.addListener(ServerPolicy::login);
        NeoForge.EVENT_BUS.addListener(ServerPolicy::tick);
        NeoForge.EVENT_BUS.addListener(ServerPolicy::stopped);
    }
}
