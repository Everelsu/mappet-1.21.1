package mchorse.mappet.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

final class DashboardTextArea extends MultiLineEditBox {
    private final Font font;
    private int characterLimit = Integer.MAX_VALUE;

    DashboardTextArea(Font font, int x, int y, int width, int height, Component hint, Component label) {
        super(font, x, y, width, height, hint, label);
        this.font = font;
    }

    @Override public void setCharacterLimit(int limit) {
        super.setCharacterLimit(limit);
        this.characterLimit = limit;
    }

    @Override protected void renderBorder(GuiGraphics graphics, int x, int y, int width, int height) {
        DashboardEditBox.drawField(graphics, x, y, width, height, this.isFocused());
    }

    @Override protected void renderDecorations(GuiGraphics graphics) {
        if (this.characterLimit != Integer.MAX_VALUE) {
            Component count = Component.translatable("gui.multiLineEditBox.character_limit", this.getValue().length(), this.characterLimit);
            graphics.drawString(this.font, count, this.getRight() - this.font.width(count), this.getBottom() + 3, 0xBBBBBB);
        }
        if (!this.scrollbarVisible()) return;
        int height = this.getHeight();
        int maxScroll = this.getMaxScrollAmount();
        if (height <= 0 || maxScroll <= 0) return;
        int thumb = Math.clamp((int) (height * (double) height / (height + maxScroll)), Math.min(32, height), height);
        int top = this.getY() + (int) (this.scrollAmount() / maxScroll * (height - thumb));
        int x = this.getRight();
        graphics.fill(x, this.getY(), x + this.scrollbarWidth(), this.getBottom(), 0xAA000000);
        graphics.fill(x + 2, top, x + this.scrollbarWidth() - 2, top + thumb, 0xFF0088FF);
    }
}
