package dev.anya.viewpoint.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.anya.viewpoint.ViewpointStudio;
import dev.anya.viewpoint.core.CameraMode;
import dev.anya.viewpoint.core.CameraRules;
import dev.anya.viewpoint.core.ClientConfig;
import dev.anya.viewpoint.core.ConnectionPolicy;
import dev.anya.viewpoint.integration.FiguraSupport;
import dev.anya.viewpoint.network.StudioNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

public final class ClientRuntime {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ClientConfig config = new ClientConfig();
    private static final ConnectionPolicy POLICY = new ConnectionPolicy();
    private static CameraMode mode = CameraMode.FIRST_PERSON;
    private static String collisionOwner = "";
    private static String configWarning = "";
    private static long lastZoomChange;
    private static boolean dirty;
    private static boolean configWritable = true;
    private static Diagnostics diagnostics = new Diagnostics(CameraMode.FIRST_PERSON, 4, 0, 1, 1, "");
    public record Diagnostics(CameraMode mode, double desiredDistance, double actualDistance,
                              double collisionFraction, int shoulderSign, String fallback) { }
    private ClientRuntime() { }
    public static void initialize() {
        reload();
        List<String> owners = new ArrayList<>();
        for (String id : List.of("shouldersurfing", "zume", "firstperson", "realcamera", "betterthirdperson"))
            if (ModList.get().isLoaded(id)) owners.add(id);
        collisionOwner = String.join(", ", owners);
        FiguraSupport.initialize(() -> isActive() && config.figuraFiltering);
        FiguraSupport.setExtraBodyPass(FirstPersonBody::isRendering);
        StudioNetwork.clientPolicy = ClientRuntime::acceptPolicy;
    }
    public static ClientConfig config() { return config; }
    public static Path configPath() { return FMLPaths.CONFIGDIR.get().resolve("viewpointstudio-client.json"); }
    public static void reload() {
        Path path = configPath();
        configWarning = "";
        configWritable = true;
        if (Files.exists(path)) {
            try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                ClientConfig parsed = GSON.fromJson(reader, ClientConfig.class);
                if (parsed == null) throw new IOException("Empty settings");
                parsed.normalize(); config = parsed;
            } catch (IOException | RuntimeException ex) {
                // Preserve the malformed file for recovery; no destructive automatic overwrite.
                config = ClientConfig.vanilla();
                configWritable = false;
                configWarning = "Unreadable settings preserved. Changes are session-only; Vanilla reset makes a backup.";
                ViewpointStudio.LOG.warn("Could not read Studio settings; using vanilla fallback", ex);
            }
        } else { config = new ClientConfig(); config.normalize(); }
        CameraController.reset();
    }
    public static void save() {
        config.normalize();
        if (!configWritable) { dirty = false; return; }
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temporary, GSON.toJson(config) + "\n", StandardCharsets.UTF_8);
            try { Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING); }
            configWarning = ""; dirty = false;
        } catch (IOException ex) {
            dirty = false; // Do not retry and log twenty times per second; the next explicit save may retry.
            configWarning = "Could not save settings. Changes apply for this session.";
            ViewpointStudio.LOG.warn("Could not save Studio settings", ex);
        }
    }
    public static boolean isActive() { return config.enabled && collisionOwner.isEmpty(); }
    public static String warning() {
        if (!configWarning.isEmpty()) return configWarning;
        if (!collisionOwner.isEmpty()) return "Another camera owns the view: " + collisionOwner + ". Studio camera controls are paused.";
        if (FiguraSupport.hasScriptedCamera()) return "Studio defers to Figura camera control or an unsupported camera API.";
        return "";
    }
    public static CameraMode mode() {
        CameraType type = Minecraft.getInstance().options.getCameraType();
        if (type == CameraType.FIRST_PERSON) mode = CameraMode.FIRST_PERSON;
        else if (type == CameraType.THIRD_PERSON_FRONT) mode = CameraMode.FRONT;
        else if (mode != CameraMode.SHOULDER) mode = CameraMode.REAR;
        return mode;
    }
    public static CameraType cycle(CameraType current) {
        if (!isActive()) return current.cycle();
        mode();
        mode = CameraRules.next(mode, config.cycle);
        CameraController.reset();
        return switch (mode) {
            case FIRST_PERSON -> CameraType.FIRST_PERSON;
            case FRONT -> CameraType.THIRD_PERSON_FRONT;
            case REAR, SHOULDER -> CameraType.THIRD_PERSON_BACK;
        };
    }
    public static void vanillaReset() {
        if (!configWritable) {
            try {
                Path source = configPath();
                Path backup = source.resolveSibling(source.getFileName() + ".invalid-" + System.currentTimeMillis() + ".bak");
                Files.copy(source, backup);
                configWritable = true;
            } catch (IOException ex) {
                ViewpointStudio.LOG.warn("Could not preserve invalid Studio settings; reset remains session-only", ex);
            }
        }
        config = ClientConfig.vanilla(); mode = CameraMode.FIRST_PERSON;
        Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        CameraController.reset(); save();
    }
    public static OptionalDouble serverCap() { return POLICY.cap(); }
    public static double effectiveCap() { return POLICY.maximum(); }
    public static void clearConnectionPolicy() { POLICY.clear(); CameraController.reset(); FiguraSupport.clearConnection(); }
    private static void acceptPolicy(Connection connection, StudioNetwork.ZoomCap payload) {
        var clientConnection = Minecraft.getInstance().getConnection();
        if (clientConnection == null || clientConnection.getConnection() != connection) return;
        POLICY.accept(connection, payload.enabled(), payload.maximum());
        // The render path clamps immediately; it never eases out past a newly lowered cap.
    }
    public static void login(ClientPlayerNetworkEvent.LoggingIn event) {
        POLICY.begin(event.getConnection()); CameraController.reset();
    }
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (dirty) save();
        clearConnectionPolicy(); mode = CameraMode.FIRST_PERSON;
    }
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.screen == null) {
            while (ClientKeys.SETTINGS.consumeClick()) mc.setScreen(new StudioScreen(null));
            while (ClientKeys.SWAP_SHOULDER.consumeClick()) {
                if (isActive()) { config.rightShoulder = !config.rightShoulder; save(); }
            }
            if (isActive() && mode() != CameraMode.FIRST_PERSON) {
                double direction = (ClientKeys.ZOOM_OUT.isDown() ? 1 : 0) - (ClientKeys.ZOOM_IN.isDown() ? 1 : 0);
                if (direction != 0) zoom(direction * config.zoomSpeed / 20.0);
            }
        }
        if (dirty && System.nanoTime() - lastZoomChange > 500_000_000L) save();
    }
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (isActive() && mc.screen == null && mode() != CameraMode.FIRST_PERSON && ClientKeys.ZOOM_SCROLL.isDown()) {
            zoom(-event.getScrollDeltaY() * 0.5); event.setCanceled(true);
        }
    }
    private static void zoom(double change) {
        config.requestedDistance = CameraRules.bounded(Math.min(config.requestedDistance, effectiveCap()) + change,
                CameraRules.CLOSE_DISTANCE, effectiveCap(), 4);
        lastZoomChange = System.nanoTime(); dirty = true;
    }
    public static Diagnostics diagnostics() { return diagnostics; }
    static void diagnostic(double actual, double fraction, String fallback) {
        diagnostics = new Diagnostics(mode(), config.requestedDistance, actual, fraction, config.rightShoulder ? 1 : -1, fallback);
    }
}
