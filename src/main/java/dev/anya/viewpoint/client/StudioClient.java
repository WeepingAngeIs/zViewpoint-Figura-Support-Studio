package dev.anya.viewpoint.client;

import dev.anya.viewpoint.ViewpointStudio;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = ViewpointStudio.ID, dist = Dist.CLIENT)
public final class StudioClient {
    public StudioClient(IEventBus bus, ModContainer container) {
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ClientRuntime::initialize));
        bus.addListener(ClientKeys::register);
        container.registerExtensionPoint(IConfigScreenFactory.class, (ignored, parent) -> new StudioScreen(parent));
        NeoForge.EVENT_BUS.addListener(ClientRuntime::tick);
        NeoForge.EVENT_BUS.addListener(ClientRuntime::login);
        NeoForge.EVENT_BUS.addListener(ClientRuntime::logout);
        NeoForge.EVENT_BUS.addListener(ClientRuntime::scroll);
        NeoForge.EVENT_BUS.addListener(FirstPersonBody::render);
        NeoForge.EVENT_BUS.addListener(ShoulderAim::beginFrame);
        NeoForge.EVENT_BUS.addListener(ShoulderAim::capture);
    }
}
