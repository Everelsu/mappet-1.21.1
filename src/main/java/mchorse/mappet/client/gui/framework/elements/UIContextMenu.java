package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;

import java.util.ArrayList;
import java.util.List;

/**
 * Floating right-click context menu modeled after BBS UIContextMenu.
 */
public class UIContextMenu extends UIElement {
    private static final int ITEM_H = 18;
    private final List<Action> actions = new ArrayList<>();

    public UIContextMenu action(String label, int color, Runnable run) {
        this.actions.add(new Action(label, color, run));
        return this;
    }

    public UIContextMenu action(String label, Runnable run) {
        return this.action(label, UITheme.TEXT, run);
    }

    public void positionAt(int x, int y, int screenW, int screenH) {
        int w = 120;
        int h = Math.max(ITEM_H, this.actions.size() * ITEM_H + 4);
        int px = Math.min(x, screenW - w - 4);
        int py = Math.min(y, screenH - h - 4);
        this.area.set(Math.max(2, px), Math.max(2, py), w, h);
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.area.isInside(mx, my)) return false;
        int idx = (int) ((my - this.area.y - 2) / ITEM_H);
        if (idx >= 0 && idx < this.actions.size()) {
            this.actions.get(idx).run.run();
            return true;
        }
        return true;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        ctx.box(this.area, UITheme.BG_HEADER);
        ctx.outline(this.area, UITheme.ACCENT);
        for (int i = 0; i < this.actions.size(); i++) {
            int y = this.area.y + 2 + i * ITEM_H;
            boolean hover = this.area.isInside(ctx.mouseX, ctx.mouseY) && ctx.mouseY >= y && ctx.mouseY < y + ITEM_H;
            if (hover) {
                ctx.box(this.area.x + 1, y, this.area.w - 2, ITEM_H, UITheme.BG_BUTTON_HOVER);
            }
            Action a = this.actions.get(i);
            ctx.text(a.label, this.area.x + 8, y + 5, a.color);
        }
    }

    private record Action(String label, int color, Runnable run) {}
}
