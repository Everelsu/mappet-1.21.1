package mchorse.mappet.client.gui.framework.elements;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Signature McHorse/BBS draggable numeric trackpad:
 * - Click & drag horizontally to scrub value smoothly
 * - Click left/right arrows to step by increment
 * - Click center to type an exact number
 */
public class UITrackpad extends UIElement {
    private double value;
    public double min = -Double.MAX_VALUE;
    public double max = Double.MAX_VALUE;
    public double increment = 0.1;
    public boolean integer = false;
    public Consumer<Double> callback;

    private boolean dragging = false;
    private boolean movedWhileDragging = false;
    private double dragStartX;
    private double dragStartValue;

    private boolean typing = false;
    private String buffer = "";

    public UITrackpad(double value, Consumer<Double> callback) {
        this.value = value;
        this.callback = callback;
    }

    public UITrackpad limit(double min, double max) {
        this.min = min;
        this.max = max;
        return this;
    }

    public UITrackpad increment(double inc) {
        this.increment = inc;
        return this;
    }

    public UITrackpad integer(boolean integer) {
        this.integer = integer;
        if (integer && this.increment < 1.0) this.increment = 1.0;
        return this;
    }

    public double getValue() {
        return this.value;
    }

    public void setValue(double v) {
        if (!Double.isFinite(v)) return;
        double clamped = Math.max(this.min, Math.min(this.max, v));
        if (this.integer) clamped = Math.round(clamped);
        this.value = clamped;
    }

    private void updateAndNotify(double v) {
        this.setValue(v);
        if (this.callback != null) {
            this.callback.accept(this.value);
        }
    }

    private String formatValue() {
        if (this.integer) return String.valueOf((long) Math.round(this.value));
        return String.format(Locale.ROOT, "%.2f", this.value);
    }

    @Override
    public void onFocusLost() {
        if (this.typing) {
            this.commitBuffer();
        }
    }

    private void commitBuffer() {
        this.typing = false;
        try {
            this.updateAndNotify(Double.parseDouble(this.buffer.trim()));
        } catch (NumberFormatException ignored) {}
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.isEnabled()) return false;
        if (button == 1 && this.dragging) {
            this.dragging = false;
            this.typing = false;
            this.updateAndNotify(this.dragStartValue);
            return true;
        }
        if (!this.area.isInside(mx, my)) return false;
        if (button == 2) {
            this.typing = false;
            this.updateAndNotify(-this.value);
            return true;
        }
        if (button != 0) return false;
        if (mx < this.area.x + 14) {
            this.typing = false;
            this.updateAndNotify(this.value - this.increment);
            return true;
        }
        if (mx > this.area.ex() - 14) {
            this.typing = false;
            this.updateAndNotify(this.value + this.increment);
            return true;
        }
        this.dragging = true;
        this.movedWhileDragging = false;
        this.dragStartX = mx;
        this.dragStartValue = this.value;
        ctx.setFocused(this);
        return true;
    }

    @Override
    public boolean mouseDragged(UIContext ctx, double mx, double my, int button, double dx, double dy) {
        if (this.dragging && button == 0) {
            double delta = mx - this.dragStartX;
            if (Math.abs(delta) > 2.0) {
                this.movedWhileDragging = true;
                this.typing = false;
                double step = this.valueModifier(ctx);
                this.updateAndNotify(this.dragStartValue + Math.round(delta / 4.0) * step);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(UIContext ctx, double mx, double my, int button) {
        if (this.dragging && button == 0) {
            this.dragging = false;
            if (!this.movedWhileDragging) {
                this.typing = true;
                this.buffer = this.formatValue();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(UIContext ctx, int keyCode, int scanCode, int modifiers) {
        if (ctx.focused == this && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN)) {
            if (this.typing) this.commitBuffer();
            double step = this.valueModifier(ctx);
            if (this.integer) step = Math.max(1, Math.round(step));
            this.updateAndNotify(this.value + (keyCode == GLFW.GLFW_KEY_UP ? step : -step));
            return true;
        }
        if (!this.typing) return false;
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            this.commitBuffer();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.typing = false;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !this.buffer.isEmpty()) {
            this.buffer = this.buffer.substring(0, this.buffer.length() - 1);
            return true;
        }
        return true;
    }

    private double valueModifier(UIContext ctx) {
        // McHorse BBS 1.21.1 UITrackpad: Shift is coarse, Alt is fine and Ctrl uses the arrow increment.
        return ctx.isShiftDown() ? this.increment * 5 : Screen.hasAltDown() ? this.increment / 5 : this.increment;
    }

    @Override
    public boolean charTyped(UIContext ctx, char codePoint, int modifiers) {
        if (!this.typing) return false;
        if (Character.isDigit(codePoint) || codePoint == '.' || codePoint == '-') {
            this.buffer += codePoint;
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        boolean hover = this.area.isInside(ctx.mouseX, ctx.mouseY);
        ctx.box(this.area, UITheme.BG_INPUT);
        ctx.outline(this.area, (this.typing || this.dragging) ? UITheme.BORDER_FOCUS : (hover ? UITheme.ACCENT : UITheme.BORDER));

        // Left / right stepper buttons
        ctx.box(this.area.x + 1, this.area.y + 1, 13, this.area.h - 2, UITheme.BG_BUTTON);
        ctx.box(this.area.ex() - 14, this.area.y + 1, 13, this.area.h - 2, UITheme.BG_BUTTON);
        ctx.textCentered("<", this.area.x + 7, this.area.my() + 1, UITheme.TEXT_MUTED);
        ctx.textCentered(">", this.area.ex() - 7, this.area.my() + 1, UITheme.TEXT_MUTED);

        String display = this.typing ? (this.buffer + "_") : this.formatValue();
        ctx.textCentered(display, this.area.mx(), this.area.my() + 1, this.typing ? UITheme.ACCENT_BRIGHT : UITheme.TEXT);
    }
}
