package dev.anya.viewpoint.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import org.lwjgl.glfw.GLFWNativeX11;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Real XTEST keyboard and mouse events in the disposable hosted window. */
final class PhysicalInput {
    static void focus() { command("windowfocus", windowId()); }
    static void key(String key) { command("key", "--clearmodifiers", key); }
    // --clearmodifiers also releases held mouse buttons. Combat transitions
    // must preserve the player's real held attack while pressing another key.
    static void keyPreservingHeldButtons(String key) { command("key", key); }
    static void text(String value) { command("type", "--clearmodifiers", "--delay", "25", value); }
    static void down(String key) { command("keydown", key); }
    static void up(String key) { command("keyup", key); }
    static void mouseDown() { command("mousedown", "1"); }
    static void mouseUp() { command("mouseup", "1"); }
    static void rightDown() { command("mousedown", "3"); }
    static void rightUp() { command("mouseup", "3"); }
    static void moveAway() { command("mousemove", "--window", windowId(), "8", "8"); }
    static void scroll(boolean down) { command("click", down ? "5" : "4"); }
    static void resize(int width, int height) { command("windowsize", windowId(), Integer.toString(width), Integer.toString(height)); }
    static void click(AbstractWidget widget) {
        var mc = Minecraft.getInstance();
        if (mc.screen == null || !widget.visible || !widget.active) throw new IllegalStateException("Fixture tried to click an inactive native widget");
        double scale = mc.getWindow().getGuiScale();
        command("mousemove", "--window", windowId(),
                Integer.toString((int) ((widget.getX() + widget.getWidth() / 2.0) * scale)),
                Integer.toString((int) ((widget.getY() + widget.getHeight() / 2.0) * scale)));
        command("click", "1");
    }
    private static String windowId() {
        long id = GLFWNativeX11.glfwGetX11Window(Minecraft.getInstance().getWindow().getWindow());
        if (id == 0) throw new IllegalStateException("No hosted X11 Minecraft window");
        return Long.toUnsignedString(id);
    }
    private static void command(String... arguments) {
        PackagedArtifact.hostedOnly();
        if (System.getenv("DISPLAY") == null) throw new IllegalStateException("No hosted display");
        List<String> command = new ArrayList<>(List.of("xdotool")); command.addAll(List.of(arguments));
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(5, TimeUnit.SECONDS)) { process.destroyForcibly(); throw new IllegalStateException("XTEST input timed out"); }
            if (process.exitValue() != 0) throw new IllegalStateException("XTEST input failed: " + new String(process.getInputStream().readNBytes(2048)));
        } catch (InterruptedException error) { Thread.currentThread().interrupt(); throw new IllegalStateException(error); }
        catch (java.io.IOException error) { throw new IllegalStateException(error); }
    }
}
