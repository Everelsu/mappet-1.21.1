package mchorse.mappet.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class DashboardEditBox extends EditBox {
    DashboardEditBox(Font font, int x, int y, int width, int height, Component label) {
        super(font, x, y, width, height, label);
    }

    // Hide the sprite while retaining the vanilla text inset, cursor placement, and selection.
    @Override public boolean isBordered() { return false; }
    @Override public int getInnerWidth() { return Math.max(0, this.getWidth() - 8); }

    @Override public void renderWidget(GuiGraphics graphics, int x, int y, float tick) {
        drawField(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.isFocused());
        super.renderWidget(graphics, x, y, tick);
    }

    static void drawField(GuiGraphics graphics, int x, int y, int width, int height, boolean focused) {
        graphics.fill(x, y, x + width, y + height, 0xE6000000);
        graphics.fill(x, y + height - 1, x + width, y + height, focused ? 0xFF0088FF : 0xFF333333);
    }
}
