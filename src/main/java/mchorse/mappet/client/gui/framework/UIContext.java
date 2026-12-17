package mchorse.mappet.client.gui.framework;

import mchorse.mappet.client.gui.MappetScreen;
import mchorse.mappet.client.gui.framework.elements.UIContextMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Shared render & input context passed through the BBS/Mappet UI tree.
 */
public class UIContext {
    public final Minecraft mc;
    public final Font font;
    public GuiGraphics graphics;
    public int mouseX;
    public int mouseY;
    public float partialTick;

    public UIElement focused;
    public UIContextMenu contextMenu;
    public String pendingTooltip;

    public UIContext() {
        this.mc = Minecraft.getInstance();
        this.font = this.mc.font;
    }

    public boolean isShiftDown() {
        return Screen.hasShiftDown();
    }

    public boolean isCtrlDown() {
        return Screen.hasControlDown();
    }

    public void setFocused(UIElement element) {
        if (this.focused != null && this.focused != element) {
            this.focused.onFocusLost();
        }
        this.focused = element;
    }

    public void openContextMenu(UIContextMenu menu, int x, int y) {
        this.contextMenu = menu;
        if (menu != null) {
            menu.positionAt(x, y, this.mc.getWindow().getGuiScaledWidth(), this.mc.getWindow().getGuiScaledHeight());
        }
    }

    public void closeContextMenu() {
        this.contextMenu = null;
    }

    /* Drawing helpers */

    public void box(int x, int y, int w, int h, int color) {
        this.graphics.fill(x, y, x + w, y + h, color);
    }

    public void box(Area a, int color) {
        this.graphics.fill(a.x, a.y, a.ex(), a.ey(), color);
    }

    public void outline(int x, int y, int w, int h, int color) {
        this.graphics.fill(x, y, x + w, y + 1, color);
        this.graphics.fill(x, y + h - 1, x + w, y + h, color);
        this.graphics.fill(x, y, x + 1, y + h, color);
        this.graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    public void outline(Area a, int color) {
        this.outline(a.x, a.y, a.w, a.h, color);
    }

    public void text(String text, int x, int y, int color) {
        this.graphics.drawString(this.font, text, x, y, color, true);
    }

    public void textCentered(String text, int cx, int cy, int color) {
        int tw = this.font.width(text);
        this.graphics.drawString(this.font, text, cx - tw / 2, cy - this.font.lineHeight / 2, color, true);
    }

    public void renderTooltip() {
        if (this.pendingTooltip != null && !this.pendingTooltip.isEmpty() && this.mc.screen instanceof MappetScreen screen) {
            screen.setTooltipForNextRenderPass(Component.literal(this.pendingTooltip));
        }
    }
}
