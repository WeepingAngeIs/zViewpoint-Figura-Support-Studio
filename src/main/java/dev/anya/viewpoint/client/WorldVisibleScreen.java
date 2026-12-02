package dev.anya.viewpoint.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A local readable panel which leaves the in-game world outside it untouched. */
abstract class WorldVisibleScreen extends Screen {
    protected WorldVisibleScreen(Component title) { super(title); }

    protected final int contentWidth() {
        return Math.min(420, Math.min(width - 32, Math.max(270, width * 3 / 4)));
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft == null || minecraft.level == null) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
            return;
        }
        // Do not call the vanilla in-world background: it blurs/dims the whole
        // framebuffer. Only Studio's own bounded panel receives this backing.
        int left = (width - contentWidth()) / 2 - 8;
        int right = left + contentWidth() + 16;
        graphics.fill(left, 4, right, height - 4, 0xB0181B27);
        graphics.fill(left, 4, right, 5, 0xB080729C);
        graphics.fill(left, height - 5, right, height - 4, 0xB080729C);
    }
}
