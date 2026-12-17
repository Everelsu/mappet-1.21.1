package mchorse.mappet.client.gui.framework;

import java.util.ArrayList;
import java.util.List;

/**
 * Base composable UI element modeled on McHorse's BBS UIElement.
 */
public class UIElement {
    public final Area area = new Area();
    public final List<UIElement> children = new ArrayList<>();
    public boolean visible = true;
    public boolean enabled = true;
    public String tooltip = "";

    public UIElement bounds(int x, int y, int w, int h) {
        this.area.set(x, y, w, h);
        return this;
    }

    public UIElement tooltip(String tooltip) {
        this.tooltip = tooltip == null ? "" : tooltip;
        return this;
    }

    public <T extends UIElement> T add(T child) {
        this.children.add(child);
        return child;
    }

    public void clearChildren() {
        this.children.clear();
    }

    public boolean isVisible() {
        return this.visible;
    }

    public boolean isEnabled() {
        return this.enabled && this.visible;
    }

    public void onFocusLost() {}

    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.isEnabled()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).mouseClicked(ctx, mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseReleased(UIContext ctx, double mx, double my, int button) {
        if (!this.isVisible()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).mouseReleased(ctx, mx, my, button)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseDragged(UIContext ctx, double mx, double my, int button, double dx, double dy) {
        if (!this.isEnabled()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).mouseDragged(ctx, mx, my, button, dx, dy)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(UIContext ctx, double mx, double my, double scrollX, double scrollY) {
        if (!this.isEnabled()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).mouseScrolled(ctx, mx, my, scrollX, scrollY)) {
                return true;
            }
        }
        return false;
    }

    public boolean keyPressed(UIContext ctx, int keyCode, int scanCode, int modifiers) {
        if (!this.isEnabled()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).keyPressed(ctx, keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return false;
    }

    public boolean charTyped(UIContext ctx, char codePoint, int modifiers) {
        if (!this.isEnabled()) return false;
        for (int i = this.children.size() - 1; i >= 0; i--) {
            if (this.children.get(i).charTyped(ctx, codePoint, modifiers)) {
                return true;
            }
        }
        return false;
    }

    public void render(UIContext ctx) {
        if (!this.isVisible()) return;
        this.renderSelf(ctx);
        for (UIElement child : this.children) {
            child.render(ctx);
        }
        if (!this.tooltip.isEmpty() && this.area.isInside(ctx.mouseX, ctx.mouseY)) {
            ctx.pendingTooltip = this.tooltip;
        }
    }

    protected void renderSelf(UIContext ctx) {}
}
