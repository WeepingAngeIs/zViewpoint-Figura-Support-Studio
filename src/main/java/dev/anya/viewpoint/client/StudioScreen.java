package dev.anya.viewpoint.client;

import dev.anya.viewpoint.core.CameraRules;
import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public final class StudioScreen extends WorldVisibleScreen {
    private final Screen parent;
    private final List<Consumer<Integer>> rows = new ArrayList<>();
    private int firstRow, visibleRows, left, panelWidth;
    public StudioScreen(Screen parent) { super(Component.literal("Viewpoint Figura Support Studio")); this.parent = parent; }

    @Override protected void init() {
        panelWidth = contentWidth(); left = (width - panelWidth) / 2;
        visibleRows = Math.max(2, (height - 114) / 24);
        var c = ClientRuntime.config(); rows.clear();
        rows.add(y -> toggle(y, "Studio camera", c.enabled, value -> { c.enabled = value; CameraController.reset(); }, "Use Studio's configurable perspective cycle and camera controls."));
        rows.add(y -> toggle(y, "Visible first-person body", c.visibleBody, value -> c.visibleBody = value,
                "Optional local body pass. Your normal hands and Better Combat animation stay in charge. Avatar scripts may hide their own body."));
        rows.add(y -> slider(y, "Third-person distance", c.requestedDistance, CameraRules.CLOSE_DISTANCE, CameraRules.MAX_DISTANCE,
                value -> c.requestedDistance = value, "Walls and a connected server cap can shorten this distance."));
        rows.add(y -> slider(y, "Shoulder offset", c.shoulderOffset, 0, 2, value -> c.shoulderOffset = value, "Horizontal distance from the center. Swap sides below or with your assigned key."));
        rows.add(y -> slider(y, "Shoulder height", c.verticalOffset, -1.5, 1.5, value -> c.verticalOffset = value, "Vertical offset in blocks. Ceiling collision remains active."));
        rows.add(y -> slider(y, "Zoom smoothing", c.transitionSeconds, 0, 0.8, value -> c.transitionSeconds = value, "0 is immediate; larger values smooth zoom and camera return. Walls always tuck in immediately."));
        rows.add(y -> button(y, "Shoulder: " + (c.rightShoulder ? "Right" : "Left"), () -> { c.rightShoulder = !c.rightShoulder; ClientRuntime.save(); rebuildWidgets(); }));
        rows.add(y -> toggle(y, "Project shoulder crosshair", c.alignShoulderCrosshair, value -> c.alignShoulderCrosshair = value,
                "Place your existing crosshair over the native picked point while keeping camera direction steady. Off keeps it centered. Target selection and reach stay unchanged."));
        rows.add(y -> button(y, "Configure perspective cycle", () -> minecraft.setScreen(new CycleScreen(this))));
        rows.add(y -> button(y, "Figura: choose hidden parts", () -> minecraft.setScreen(new FiguraScreen(this))));
        rows.add(y -> button(y, "Assign Studio controls", () -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options))));
        rows.add(y -> button(y, "Vanilla reset", () -> { ClientRuntime.vanillaReset(); rebuildWidgets(); }));
        firstRow = Math.max(0, Math.min(firstRow, Math.max(0, rows.size() - visibleRows)));
        for (int i = 0; i < visibleRows && firstRow + i < rows.size(); i++) rows.get(firstRow + i).accept(68 + 24 * i);
        int footer = height - 28;
        Button up = addRenderableWidget(Button.builder(Component.literal("Previous"), b -> page(-visibleRows)).bounds(left, footer, 85, 20).build());
        up.active = firstRow > 0;
        Button down = addRenderableWidget(Button.builder(Component.literal("Next"), b -> page(visibleRows)).bounds(left + 90, footer, 85, 20).build());
        down.active = firstRow + visibleRows < rows.size();
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(left + panelWidth - 85, footer, 85, 20).build());
    }
    private void page(int amount) { firstRow += amount; rebuildWidgets(); }
    private void button(int y, String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(left, y, panelWidth, 20).build());
    }
    private void toggle(int y, String label, boolean state, Consumer<Boolean> setter, String help) {
        var button = addRenderableWidget(Button.builder(Component.literal(label + ": " + (state ? "On" : "Off")), b -> {
            setter.accept(!state); ClientRuntime.save(); rebuildWidgets();
        }).bounds(left, y, panelWidth, 20).build());
        button.setTooltip(Tooltip.create(Component.literal(help)));
    }
    private void slider(int y, String name, double value, double min, double max, DoubleConsumer setter, String help) {
        var slider = addRenderableWidget(new SettingSlider(left, y, panelWidth, name, value, min, max, setter));
        slider.setTooltip(Tooltip.create(Component.literal(help)));
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) { page(dy < 0 ? 1 : -1); return true; }
        return super.mouseScrolled(x, y, dx, dy);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xECDFFF);
        String cap = ClientRuntime.serverCap().isPresent() ? String.format(Locale.ROOT, "Server maximum: %.2f blocks", ClientRuntime.effectiveCap()) : "Local camera · no server cap";
        graphics.drawCenteredString(font, cap + " · " + ClientRuntime.mode().label(), width / 2, 29, 0xB5C8EF);
        String warning = ClientRuntime.warning();
        String line = warning.isEmpty() ? "F5 uses your existing binding. Assign extra keys under Controls." : warning;
        var lines = font.split(Component.literal(line), panelWidth - 8);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            graphics.drawCenteredString(font, lines.get(i), width / 2, 44 + i * 10, warning.isEmpty() ? 0xBAB6C6 : 0xFFCD89);
    }
    @Override public void onClose() { ClientRuntime.save(); minecraft.setScreen(parent); }

    private static final class SettingSlider extends AbstractSliderButton {
        private final String name;
        private final double min, max;
        private final DoubleConsumer setter;
        SettingSlider(int x, int y, int width, String name, double current, double min, double max, DoubleConsumer setter) {
            super(x, y, width, 20, Component.empty(), (current - min) / (max - min));
            this.name = name; this.min = min; this.max = max; this.setter = setter; updateMessage();
        }
        @Override protected void updateMessage() { setMessage(Component.literal(String.format(Locale.ROOT, "%s: %.2f", name, min + value * (max - min)))); }
        @Override protected void applyValue() { setter.accept(min + value * (max - min)); }
    }
}
