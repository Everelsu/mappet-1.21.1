package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Scrollable BBS-style string list with selection highlight and optional right-click callback.
 */
public class UIStringList extends UIElement {
    private final List<String> items = new ArrayList<>();
    private String selected = "";
    private int scroll = 0;
    private static final int ROW_H = 18;

    public Consumer<String> onSelect;
    public BiConsumer<String, UIContext> onRightClick;

    public UIStringList(Consumer<String> onSelect) {
        this.onSelect = onSelect;
    }

    public void setItems(List<String> list) {
        this.items.clear();
        this.items.addAll(list);
        this.scroll = 0;
    }

    public void setSelected(String id) {
        this.selected = id == null ? "" : id;
    }

    public String getSelected() {
        return this.selected;
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.isEnabled() || !this.area.isInside(mx, my)) return false;
        int idx = (int) ((my - this.area.y + this.scroll) / ROW_H);
        if (idx >= 0 && idx < this.items.size()) {
            this.selected = this.items.get(idx);
            if (button == 0 && this.onSelect != null) {
                this.onSelect.accept(this.selected);
            } else if (button == 1 && this.onRightClick != null) {
                this.onRightClick.accept(this.selected, ctx);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(UIContext ctx, double mx, double my, double scrollX, double scrollY) {
        if (!this.isEnabled() || !this.area.isInside(mx, my)) return false;
        int maxScroll = Math.max(0, this.items.size() * ROW_H - this.area.h);
        this.scroll = Math.max(0, Math.min(maxScroll, this.scroll - (int) (scrollY * ROW_H)));
        return true;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        ctx.box(this.area, UITheme.BG_SIDEBAR);
        ctx.outline(this.area, UITheme.BORDER);

        ctx.graphics.enableScissor(this.area.x + 1, this.area.y + 1, this.area.ex() - 1, this.area.ey() - 1);
        for (int i = 0; i < this.items.size(); i++) {
            int rowY = this.area.y + i * ROW_H - this.scroll;
            if (rowY + ROW_H < this.area.y || rowY > this.area.ey()) continue;

            String item = this.items.get(i);
            boolean sel = item.equals(this.selected);
            boolean hover = this.area.isInside(ctx.mouseX, ctx.mouseY)
                    && ctx.mouseY >= rowY && ctx.mouseY < rowY + ROW_H;

            if (sel) {
                ctx.box(this.area.x + 1, rowY, this.area.w - 2, ROW_H, UITheme.BG_BUTTON_ACTIVE);
            } else if (hover) {
                ctx.box(this.area.x + 1, rowY, this.area.w - 2, ROW_H, UITheme.BG_BUTTON_HOVER);
            }
            ctx.text(item, this.area.x + 6, rowY + 5, sel ? UITheme.TEXT : UITheme.TEXT_MUTED);
        }
        ctx.graphics.disableScissor();
    }
}
