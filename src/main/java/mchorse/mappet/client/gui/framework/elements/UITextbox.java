package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/**
 * Clean dark single-line text input modeled on BBS UITextbox.
 */
public class UITextbox extends UIElement {
    private String text = "";
    public String placeholder = "";
    public Consumer<String> callback;
    private int cursor = 0;

    public UITextbox(String initial, Consumer<String> callback) {
        this.text = initial == null ? "" : initial;
        this.cursor = this.text.length();
        this.callback = callback;
    }

    public UITextbox placeholder(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
        return this;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
        this.cursor = Math.min(this.cursor, this.text.length());
    }

    private void notifyChanged() {
        if (this.callback != null) {
            this.callback.accept(this.text);
        }
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (this.isEnabled() && button == 0 && this.area.isInside(mx, my)) {
            ctx.setFocused(this);
            this.cursor = this.text.length();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(UIContext ctx, int keyCode, int scanCode, int modifiers) {
        if (ctx.focused != this) return false;
        if (ctx.isCtrlDown() && keyCode == GLFW.GLFW_KEY_V) {
            String clip = ctx.mc.keyboardHandler.getClipboard();
            if (clip != null && !clip.isEmpty()) {
                clip = clip.replace("\r", "").replace("\n", "");
                this.text = this.text.substring(0, this.cursor) + clip + this.text.substring(this.cursor);
                this.cursor += clip.length();
                this.notifyChanged();
            }
            return true;
        }
        if (ctx.isCtrlDown() && keyCode == GLFW.GLFW_KEY_C) {
            ctx.mc.keyboardHandler.setClipboard(this.text);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && this.cursor > 0) {
            this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
            this.cursor--;
            this.notifyChanged();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DELETE && this.cursor < this.text.length()) {
            this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
            this.notifyChanged();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            this.cursor = Math.max(0, this.cursor - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            this.cursor = Math.min(this.text.length(), this.cursor + 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_HOME) {
            this.cursor = 0;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_END) {
            this.cursor = this.text.length();
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(UIContext ctx, char codePoint, int modifiers) {
        if (ctx.focused != this) return false;
        if (codePoint >= 32 && codePoint != 127) {
            this.text = this.text.substring(0, this.cursor) + codePoint + this.text.substring(this.cursor);
            this.cursor++;
            this.notifyChanged();
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        boolean focused = ctx.focused == this;
        ctx.box(this.area, UITheme.BG_INPUT);
        ctx.outline(this.area, focused ? UITheme.BORDER_FOCUS : UITheme.BORDER);

        ctx.graphics.enableScissor(this.area.x + 2, this.area.y + 1, this.area.ex() - 2, this.area.ey() - 1);
        int textY = this.area.y + (this.area.h - ctx.font.lineHeight) / 2 + 1;
        if (this.text.isEmpty() && !focused && !this.placeholder.isEmpty()) {
            ctx.text(this.placeholder, this.area.x + 5, textY, UITheme.TEXT_MUTED);
        } else {
            ctx.text(this.text, this.area.x + 5, textY, UITheme.TEXT);
            if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cx = this.area.x + 5 + ctx.font.width(this.text.substring(0, Math.min(this.cursor, this.text.length())));
                ctx.box(cx, this.area.y + 3, 1, this.area.h - 6, UITheme.ACCENT_BRIGHT);
            }
        }
        ctx.graphics.disableScissor();
    }
}
