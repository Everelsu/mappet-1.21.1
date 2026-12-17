package mchorse.mappet.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** McLib's circulate button, including reverse cycling on right-click. */
final class DashboardCycle<T> extends DashboardButton {
    private final List<T> values;
    private final Function<T, Component> label;
    private final BiConsumer<DashboardCycle<T>, T> changed;
    private int index;

    private DashboardCycle(int x, int y, int width, int height, Component title,
                           Builder<T> builder, BiConsumer<DashboardCycle<T>, T> changed) {
        super(x, y, width, height, Component.empty(), () -> {});
        this.values = builder.values;
        this.index = builder.initial == null ? 0 : Math.max(0, this.values.indexOf(builder.initial));
        this.label = builder.valueOnly ? builder.label
                : value -> Component.translatable("options.generic_value", title, builder.label.apply(value));
        this.changed = changed;
        this.setMessage(this.label.apply(this.getValue()));
        this.setTooltip(Tooltip.create(title));
    }

    static <T> Builder<T> builder(Function<T, Component> label) { return new Builder<>(label); }

    static Builder<Boolean> booleanBuilder(Component yes, Component no) {
        return DashboardCycle.<Boolean>builder(value -> value ? yes : no).withValues(false, true);
    }

    T getValue() { return this.values.get(this.index); }

    @Override public void onPress() { this.cycle(Screen.hasShiftDown() ? -1 : 1); }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 1 && this.active && this.visible && this.isMouseOver(x, y)) {
            this.playDownSound(Minecraft.getInstance().getSoundManager());
            this.cycle(-1);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!this.active || !this.visible || vertical == 0 || !this.isMouseOver(x, y)) return false;
        this.cycle(vertical > 0 ? -1 : 1);
        return true;
    }

    private void cycle(int direction) {
        this.index = Math.floorMod(this.index + direction, this.values.size());
        T value = this.getValue();
        this.setMessage(this.label.apply(value));
        this.changed.accept(this, value);
    }

    static final class Builder<T> {
        private final Function<T, Component> label;
        private List<T> values = List.of();
        private T initial;
        private boolean valueOnly;

        private Builder(Function<T, Component> label) { this.label = label; }

        @SafeVarargs final Builder<T> withValues(T... values) { return this.withValues(Arrays.asList(values)); }
        Builder<T> withValues(Collection<? extends T> values) { this.values = List.copyOf(values); return this; }
        Builder<T> withInitialValue(T value) { this.initial = value; return this; }
        Builder<T> displayOnlyValue() { this.valueOnly = true; return this; }

        DashboardCycle<T> create(int x, int y, int width, int height, Component title, BiConsumer<DashboardCycle<T>, T> action) {
            if (this.values.isEmpty()) throw new IllegalStateException("Missing cycle values");
            return new DashboardCycle<>(x, y, width, height, title, this, action);
        }
    }
}
