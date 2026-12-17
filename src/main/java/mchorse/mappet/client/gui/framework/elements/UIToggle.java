package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;

import java.util.function.Consumer;

/**
 * BBS-style toggle switch with label and colored pill indicator.
 */
public class UIToggle extends UIElement {
    public String label;
    private boolean value;
    public Consumer<Boolean> callback;

    public UIToggle(String label, boolean value, Consumer<Boolean> callback) {
        this.label = label;
        this.value = value;
        this.callback = callback;
    }

    public boolean getValue() {
        return this.value;
    }

    public void setValue(boolean value) {
        this.value = value;
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (this.isEnabled() && button == 0 && this.area.isInside(mx, my)) {
            this.value = !this.value;
            if (this.callback != null) {
                this.callback.accept(this.value);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        boolean hover = this.area.isInside(ctx.mouseX, ctx.mouseY);
        int boxY = this.area.y + (this.area.h - 12) / 2;
        int pillW = 22;
        int pillH = 12;

        ctx.box(this.area.x, boxY, pillW, pillH, this.value ? UITheme.ACCENT : UITheme.BG_INPUT);
        ctx.outline(this.area.x, boxY, pillW, pillH, hover ? UITheme.ACCENT_BRIGHT : UITheme.BORDER);

        int knobX = this.value ? (this.area.x + pillW - 10) : (this.area.x + 2);
        ctx.box(knobX, boxY + 2, 8, 8, UITheme.TEXT);

        String visible = ctx.font.plainSubstrByWidth(this.label, Math.max(0, this.area.w - pillW - 8));
        ctx.text(visible, this.area.x + pillW + 6, this.area.y + (this.area.h - ctx.font.lineHeight) / 2 + 1,
                this.enabled ? UITheme.TEXT : UITheme.TEXT_DISABLED);
        if (hover && !visible.equals(this.label)) ctx.pendingTooltip = this.label;
    }
}
