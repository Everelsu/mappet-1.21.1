package mchorse.mappet.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class DashboardConfirm extends MappetScreen {
    private final Consumer<Boolean> callback;
    private final Component item;

    DashboardConfirm(Consumer<Boolean> callback, Component title, Component item) {
        super(title);
        this.callback = callback;
        this.item = item;
    }

    @Override protected void init() {
        int x = this.width / 2;
        int y = this.height / 2 + 17;
        this.addRenderableWidget(new DashboardButton(x - 100, y, 97, 20, Component.translatable("gui.yes"),
                () -> this.callback.accept(true)));
        this.addRenderableWidget(new DashboardButton(x + 3, y, 97, 20, Component.translatable("gui.cancel"),
                this::onClose));
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        int x = this.width / 2;
        int y = this.height / 2;
        graphics.fill(x - 110, y - 45, x + 110, y + 46, 0xEE000000);
        graphics.fill(x - 110, y - 45, x + 110, y - 43, 0xFF0088FF);
        var lines = this.font.split(this.title, 194);
        int lineY = y - 30;
        for (var line : lines) {
            graphics.drawCenteredString(this.font, line, x, lineY, 0xFFFFFF);
            lineY += 10;
        }
        graphics.drawCenteredString(this.font, this.font.plainSubstrByWidth(this.item.getString(), 194),
                x, Math.max(lineY + 2, y + 1), 0xBBBBBB);
    }

    @Override public void onClose() { this.callback.accept(false); }
    @Override public boolean isPauseScreen() { return false; }
}
