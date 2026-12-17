package mchorse.mappet.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Default blue text button from McLib's GuiButtonElement. */
class DashboardButton extends Button {
    DashboardButton(int x, int y, int width, int height, Component label, Runnable action) {
        this(x, y, width, height, label, button -> action.run());
    }

    private DashboardButton(int x, int y, int width, int height, Component label, OnPress action) {
        super(x, y, width, height, label, action, DEFAULT_NARRATION);
    }

    static Bounds create(Component label, OnPress action) {
        return (x, y, width, height) -> new DashboardButton(x, y, width, height, label, action);
    }

    interface Bounds {
        DashboardButton bounds(int x, int y, int width, int height);
    }

    @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        var font = Minecraft.getInstance().font;
        boolean hover = this.isHoveredOrFocused();
        graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(),
                this.active ? (hover ? 0xFF0074D9 : 0xFF0088FF) : 0xFF004477);
        graphics.drawCenteredString(font, font.plainSubstrByWidth(this.getMessage().getString(), this.width - 6),
                this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, hover ? 0xE6E6E6 : 0xFFFFFF);
    }
}
