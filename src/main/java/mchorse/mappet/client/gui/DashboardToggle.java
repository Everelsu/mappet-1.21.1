package mchorse.mappet.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Default switch skin from McLib's GuiToggleElement. */
final class DashboardToggle extends Button {
    private boolean checked;
    private final Consumer<Boolean> action;

    DashboardToggle(int x, int y, int width, int height, Component label, boolean checked, Consumer<Boolean> action) {
        super(x, y, width, height, label, button -> {}, DEFAULT_NARRATION);
        this.checked = checked;
        this.action = action;
        this.setTooltip(Tooltip.create(label));
    }

    @Override public void onPress() {
        this.checked = !this.checked;
        this.action.accept(this.checked);
    }

    @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        var font = Minecraft.getInstance().font;
        int x = this.getRight() - 18;
        int y = this.getY() + this.height / 2;
        graphics.drawString(font, font.plainSubstrByWidth(this.getMessage().getString(), this.width - 22),
                this.getX(), y - 4, 0xFFFFFF, false);
        graphics.fill(x, y - 5, x + 16, y + 5, 0xFF000000);
        graphics.fill(x + 1, y - 4, x + 15, y + 4, this.checked
                ? (this.isHoveredOrFocused() ? 0xFF0074D9 : 0xFF0088FF)
                : (this.isHoveredOrFocused() ? 0xFF3A3A3A : 0xFF444444));
        x += this.checked ? 14 : 2;
        graphics.fill(x - 4, y - 8, x + 4, y + 8, 0xFF000000);
        graphics.fill(x - 3, y - 7, x + 3, y + 7, 0xFFFFFFFF);
        graphics.fill(x - 2, y - 6, x + 3, y + 7, 0xFF888888);
        graphics.fill(x - 2, y - 6, x + 2, y + 6, 0xFFBBBBBB);
        if (!this.active) graphics.fill(x - 4, y - 8, x + 4, y + 8, 0x80000000);
    }
}
