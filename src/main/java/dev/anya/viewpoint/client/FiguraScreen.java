package dev.anya.viewpoint.client;

import dev.anya.viewpoint.integration.FiguraSupport;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

public final class FiguraScreen extends WorldVisibleScreen {
    private final Screen parent;
    private int firstRow;
    private String query = "";
    public FiguraScreen(Screen parent) { super(Component.literal("Figura first-person visibility")); this.parent = parent; }
    @Override protected void init() {
        int panelWidth = contentWidth(), left = (width - panelWidth) / 2;
        boolean filtering = ClientRuntime.config().figuraFiltering;
        addRenderableWidget(Button.builder(Component.literal("Local filter: " + (filtering ? "On" : "Off")), b -> {
            ClientRuntime.config().figuraFiltering = !filtering; ClientRuntime.save(); rebuildWidgets();
        }).bounds(left, 52, panelWidth / 2 - 3, 20).build());
        boolean head = FiguraSupport.isHideHead();
        Button hideHead = addRenderableWidget(Button.builder(Component.literal("Head parts: " + (head ? "Hidden" : "Avatar default")), b -> {
            FiguraSupport.setHideHead(!head); rebuildWidgets();
        }).bounds(left + panelWidth / 2 + 3, 52, panelWidth / 2 - 3, 20).build());
        hideHead.active = !FiguraSupport.currentAvatarKey().isEmpty();
        EditBox search = new EditBox(font, left, 78, panelWidth, 18, Component.literal("Search avatar parts"));
        search.setMaxLength(128); search.setValue(query); search.setHint(Component.literal("Search parts by name or parent type"));
        addRenderableWidget(search);
        // Cursor/focus initialization also emits EditBox value callbacks on this Minecraft
        // version. Install the responder afterwards, and ignore unchanged values so native
        // cursor movement cannot recursively rebuild the screen.
        setInitialFocus(search);
        search.moveCursorToEnd(false);
        search.setResponder(value -> {
            if (value.equals(query)) return;
            query = value; firstRow = 0; rebuildWidgets();
        });
        List<FiguraSupport.PartChoice> choices = FiguraSupport.listCurrentParts().stream()
                .filter(part -> (part.path() + " " + part.parentType()).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
        int count = Math.max(1, (height - 153) / 22);
        firstRow = Math.max(0, Math.min(firstRow, Math.max(0, choices.size() - count)));
        for (int i = 0; i < count && firstRow + i < choices.size(); i++) {
            var part = choices.get(firstRow + i);
            boolean explicitlyHidden = FiguraSupport.isExplicitlyHidden(part.path());
            boolean inherited = part.hidden() && !explicitlyHidden;
            String label = (explicitlyHidden ? "[Hidden] " : inherited ? "[Head/parent] " : "[Avatar] ") + part.path();
            Button row = addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(label, panelWidth - 12)), b -> {
                FiguraSupport.setHidden(part.path(), !explicitlyHidden); rebuildWidgets();
            }).bounds(left, 102 + i * 22, panelWidth, 20).build());
            row.active = !inherited;
            row.setTooltip(Tooltip.create(Component.literal(part.path() + " · " + part.parentType() + (inherited
                    ? "\nHidden by its head or parent rule. Unhide the parent or disable Head parts above."
                    : "\nApplies to this branch and its children in your own first-person view only."))));
        }
        Button previous = addRenderableWidget(Button.builder(Component.literal("↑"), b -> { firstRow -= count; rebuildWidgets(); }).bounds(left, height - 28, 30, 20).build());
        previous.active = firstRow > 0;
        Button next = addRenderableWidget(Button.builder(Component.literal("↓"), b -> { firstRow += count; rebuildWidgets(); }).bounds(left + 34, height - 28, 30, 20).build());
        next.active = firstRow + count < choices.size();
        Button reset = addRenderableWidget(Button.builder(Component.literal("Reset avatar filter"), b -> { FiguraSupport.clearCurrentAvatar(); rebuildWidgets(); })
                .bounds(left + 70, height - 28, Math.max(90, panelWidth - 162), 20).build());
        reset.active = !FiguraSupport.currentAvatarKey().isEmpty();
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(left + panelWidth - 85, height - 28, 85, 20).build());
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) { firstRow += dy < 0 ? 1 : -1; rebuildWidgets(); return true; }
        return super.mouseScrolled(x, y, dx, dy);
    }
    @Override public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        super.render(graphics, x, y, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 10, 0xECDFFF);
        graphics.drawCenteredString(font, font.plainSubstrByWidth(FiguraSupport.status(), contentWidth() - 8), width / 2, 25, 0xB5C8EF);
        graphics.drawCenteredString(font, font.plainSubstrByWidth("Avatar scripts keep control; third person stays unchanged.", contentWidth() - 8), width / 2, 39, 0xBAB6C6);
    }
    @Override public void onClose() { ClientRuntime.save(); minecraft.setScreen(parent); }
}
