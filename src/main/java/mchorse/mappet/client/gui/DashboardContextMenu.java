package mchorse.mappet.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** McLib's dashboard context-menu rows, rendered in the current screen coordinates. */
final class DashboardContextMenu {
    private static final int ROW = 20;
    private int x, y, width;
    private List<Action> actions = List.of();

    void open(Font font, int x, int y, int width, int height, List<Action> actions) {
        this.actions = List.copyOf(actions);
        this.width = Math.min(width - 10, Math.max(100,
                actions.stream().mapToInt(action -> font.width(action.label) + 28).max().orElse(100)));
        this.x = Math.clamp(x, 5, Math.max(5, width - this.width - 5));
        this.y = Math.clamp(y, 5, Math.max(5, height - actions.size() * ROW - 5));
    }

    boolean isOpen() { return !this.actions.isEmpty(); }

    void close() { this.actions = List.of(); }

    boolean click(double mouseX, double mouseY, int button) {
        if (!this.isOpen()) return false;
        int index = (int) Math.floor((mouseY - this.y) / ROW);
        Action action = mouseX >= this.x && mouseX < this.x + this.width && index >= 0
                && index < this.actions.size() ? this.actions.get(index) : null;
        this.close();
        if (button == 0 && action != null) action.run.run();
        return button == 0;
    }

    void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        if (!this.isOpen()) return;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        graphics.fill(this.x, this.y, this.x + this.width, this.y + this.actions.size() * ROW, 0xEE000000);
        for (int i = 0; i < this.actions.size(); i++) {
            Action action = this.actions.get(i);
            int y = this.y + i * ROW;
            if (mouseX >= this.x && mouseX < this.x + this.width && mouseY >= y && mouseY < y + ROW) {
                graphics.fill(this.x, y, this.x + this.width, y + ROW, 0x800088FF);
            }
            if (action.color != 0) graphics.fill(this.x, y, this.x + 2, y + ROW, 0xFF000000 | action.color);
            graphics.blit(DashboardIcon.ATLAS, this.x + 2, y + 2, action.u, action.v, 16, 16);
            graphics.drawString(font, font.plainSubstrByWidth(action.label.getString(), this.width - 26),
                    this.x + 22, y + 6, 0xFFFFFF, false);
        }
        graphics.pose().popPose();
    }

    record Action(int u, int v, Component label, int color, Runnable run) {
        Action(int u, int v, String key, Runnable run) { this(u, v, Component.translatable(key), 0, run); }
    }
}
