package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;

import java.util.function.Consumer;

public class UIButton extends UIElement {
    public String label;
    public Consumer<UIButton> callback;
    public int customColor = 0;
    public boolean active = false;

    public UIButton(String label, Consumer<UIButton> callback) {
        this.label = label;
        this.callback = callback;
    }

    public UIButton color(int argb) {
        this.customColor = argb;
        return this;
    }

    public UIButton active(boolean active) {
        this.active = active;
        return this;
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (this.isEnabled() && button == 0 && this.area.isInside(mx, my)) {
            if (this.callback != null) {
                this.callback.accept(this);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        boolean hover = this.enabled && this.area.isInside(ctx.mouseX, ctx.mouseY);
        int bg = this.active ? UITheme.BG_BUTTON_ACTIVE
                : (this.customColor != 0 ? this.customColor : (hover ? UITheme.BG_BUTTON_HOVER : UITheme.BG_BUTTON));
        ctx.box(this.area, bg);
        if (hover || this.active) {
            ctx.outline(this.area, this.active ? UITheme.ACCENT_BRIGHT : UITheme.BORDER);
        }
        int textColor = this.enabled ? UITheme.TEXT : UITheme.TEXT_DISABLED;
        String visible = ctx.font.plainSubstrByWidth(this.label, Math.max(0, this.area.w - 6));
        ctx.textCentered(visible, this.area.mx(), this.area.my() + 1, textColor);
        if (hover && !visible.equals(this.label)) ctx.pendingTooltip = this.label;
    }
}
