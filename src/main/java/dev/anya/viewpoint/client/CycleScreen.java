package dev.anya.viewpoint.client;

import dev.anya.viewpoint.core.CameraMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CycleScreen extends WorldVisibleScreen {
    private final Screen parent;
    public CycleScreen(Screen parent) { super(Component.literal("Perspective cycle")); this.parent = parent; }
    @Override protected void init() {
        int panelWidth = contentWidth(), left = (width - panelWidth) / 2;
        List<CameraMode> ordered = new ArrayList<>(ClientRuntime.config().cycle);
        for (CameraMode mode : CameraMode.values()) if (!ordered.contains(mode)) ordered.add(mode);
        int rowHeight = Math.min(28, Math.max(21, (height - 115) / 4));
        for (int i = 0; i < ordered.size(); i++) {
            CameraMode mode = ordered.get(i);
            int y = 58 + rowHeight * i;
            boolean included = ClientRuntime.config().cycle.contains(mode);
            Button toggle = addRenderableWidget(Button.builder(Component.literal(mode.label() + (included ? " · On" : " · Off")), b -> {
                if (included) ClientRuntime.config().cycle.remove(mode); else ClientRuntime.config().cycle.add(mode);
                ClientRuntime.save(); rebuildWidgets();
            }).bounds(left, y, panelWidth - 84, 20).build());
            toggle.active = mode != CameraMode.FIRST_PERSON;
            Button earlier = addRenderableWidget(Button.builder(Component.literal("↑"), b -> move(mode, -1)).bounds(left + panelWidth - 80, y, 38, 20).build());
            earlier.active = included && ClientRuntime.config().cycle.indexOf(mode) > 0;
            Button later = addRenderableWidget(Button.builder(Component.literal("↓"), b -> move(mode, 1)).bounds(left + panelWidth - 38, y, 38, 20).build());
            later.active = included && ClientRuntime.config().cycle.indexOf(mode) < ClientRuntime.config().cycle.size() - 1;
        }
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 50, height - 28, 100, 20).build());
    }
    private void move(CameraMode mode, int delta) {
        List<CameraMode> modes = ClientRuntime.config().cycle;
        int i = modes.indexOf(mode), next = i + delta;
        if (i >= 0 && next >= 0 && next < modes.size()) Collections.swap(modes, i, next);
        ClientRuntime.save(); rebuildWidgets();
    }
    @Override public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        super.render(graphics, x, y, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 15, 0xECDFFF);
        var lines = font.split(Component.literal("Choose views and order. First person always remains available."), contentWidth() - 8);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            graphics.drawCenteredString(font, lines.get(i), width / 2, 31 + i * 10, 0xB5C8EF);
    }
    @Override public void onClose() { ClientRuntime.save(); minecraft.setScreen(parent); }
}
