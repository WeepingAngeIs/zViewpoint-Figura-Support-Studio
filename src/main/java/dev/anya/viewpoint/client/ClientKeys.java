package dev.anya.viewpoint.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class ClientKeys {
    private static KeyMapping key(String name) {
        // Existing pack/controller bindings stay intact; custom actions are opt-in.
        return new KeyMapping("key.viewpointstudio." + name, InputConstants.UNKNOWN.getValue(), "key.categories.viewpointstudio");
    }
    public static final KeyMapping ZOOM_IN = key("zoom_in");
    public static final KeyMapping ZOOM_OUT = key("zoom_out");
    public static final KeyMapping SWAP_SHOULDER = key("swap_shoulder");
    public static final KeyMapping SETTINGS = key("settings");
    public static final KeyMapping ZOOM_SCROLL = key("zoom_scroll");
    private ClientKeys() { }
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(ZOOM_IN); event.register(ZOOM_OUT); event.register(SWAP_SHOULDER);
        event.register(SETTINGS); event.register(ZOOM_SCROLL);
    }
}
