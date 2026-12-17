package mchorse.mappet.client.gui;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.conditions.Condition;
import mchorse.mappet.api.conditions.blocks.AbstractConditionBlock;
import mchorse.mappet.api.conditions.blocks.ExpressionConditionBlock;
import mchorse.mappet.api.conditions.blocks.FactionConditionBlock;
import mchorse.mappet.api.conditions.blocks.QuestConditionBlock;
import mchorse.mappet.api.conditions.blocks.StateConditionBlock;
import mchorse.mappet.api.conditions.blocks.WorldTimeConditionBlock;
import mchorse.mappet.api.factions.FactionAttitude;
import mchorse.mappet.api.utils.Comparison;
import mchorse.mappet.api.utils.ComparisonMode;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

final class EventConditionScreen extends MappetScreen {
    private static final String KEY = "mappet.event_graph.";
    private static final String CONDITIONS = "mappet.gui.conditions.";
    private final Screen parent;
    private final Checker checker = new Checker();
    private final Consumer<Checker> save;
    private final List<Label> labels = new ArrayList<>();
    private String newType = "expression";
    private int selected;
    private int firstVisible;
    private int left;
    private int y;

    EventConditionScreen(Screen parent, Checker condition, Consumer<Checker> save) {
        super(Component.translatable(CONDITIONS + "title"));
        this.parent = parent;
        this.checker.deserializeNBT(condition.serializeNBT());
        this.save = save;
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.left = Math.clamp(this.width * 2 / 5, 120, 200);
        this.y = 58;
        this.addRenderableWidget(DashboardCycle.builder((Checker.Mode mode) -> Component.translatable(
                        mode == Checker.Mode.EXPRESSION ? CONDITIONS + "expression" : KEY + "condition_blocks"))
                .withValues(Checker.Mode.values()).withInitialValue(this.checker.mode).displayOnlyValue()
                .create(12, 31, 108, 18, Component.translatable("mappet.gui.checker.toggle"), (button, mode) -> {
                    this.checker.mode = mode;
                    this.rebuild();
                }));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> {
            this.onClose();
            this.save.accept(this.checker);
        }).bounds(this.width / 2 - 103, this.height - 27, 100, 20));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                .bounds(this.width / 2 + 3, this.height - 27, 100, 20));

        if (this.checker.mode == Checker.Mode.EXPRESSION) {
            this.left = 12;
            this.field(CONDITIONS + "expression", this.checker.expression, value -> this.checker.expression = value);
            return;
        }

        this.addRenderableWidget(DashboardCycle.builder(EventConditionScreen::type).withValues(Condition.FACTORY.getKeys())
                .withInitialValue(this.newType).displayOnlyValue()
                .create(12, 53, this.left - 34, 18, Component.translatable(KEY + "add"), (button, value) -> this.newType = value));
        this.addRenderableWidget(DashboardButton.create(Component.literal("+"), button -> {
            this.checker.condition.blocks.add(Condition.FACTORY.create(this.newType));
            this.selected = this.checker.condition.blocks.size() - 1;
            this.firstVisible = Math.max(0, this.selected - this.rows() + 1);
            this.rebuild();
        }).bounds(this.left - 20, 53, 18, 18));

        List<AbstractConditionBlock> blocks = this.checker.condition.blocks;
        this.firstVisible = Math.clamp(this.firstVisible, 0, Math.max(0, blocks.size() - this.rows()));
        for (int i = this.firstVisible; i < Math.min(blocks.size(), this.firstVisible + this.rows()); i++) {
            int index = i;
            AbstractConditionBlock block = blocks.get(i);
            String name = this.font.plainSubstrByWidth(type(Condition.FACTORY.getType(block)).getString(), this.left - 22);
            this.addRenderableWidget(DashboardIcon.row(12, 75 + (i - this.firstVisible) * 18, this.left - 14,
                    Component.literal(name), i == this.selected, button -> {
                        this.selected = index;
                        this.rebuild();
                    }));
        }
        if (blocks.isEmpty()) return;
        AbstractConditionBlock block = blocks.get(this.selected);
        this.tool(this.width - 81, "↑", () -> this.move(-1));
        this.tool(this.width - 59, "↓", () -> this.move(1));
        this.tool(this.width - 37, "×", () -> {
            blocks.remove(this.selected);
            this.selected = Math.max(0, Math.min(this.selected, blocks.size() - 1));
            this.rebuild();
        });
        int half = (this.width - this.left - 14) / 2;
        this.addRenderableWidget(new DashboardToggle(this.left, this.y, half, 18, Component.literal("NOT"),
                block.not, value -> block.not = value));
        this.addRenderableWidget(DashboardCycle.booleanBuilder(Component.literal("OR"), Component.literal("AND"))
                .withInitialValue(block.or).displayOnlyValue()
                .create(this.left + half + 4, this.y, half, 18, Component.translatable(KEY + "condition_blocks"),
                        (button, value) -> block.or = value));
        this.y += 21;

        switch (block) {
            case ExpressionConditionBlock expression -> this.field(CONDITIONS + "expression", expression.expression,
                    value -> expression.expression = value);
            case StateConditionBlock state -> {
                this.field("mappet.dashboard.state_name", state.id, value -> state.id = value);
                this.target(state.target);
                this.comparison(state.comparison);
            }
            case QuestConditionBlock quest -> {
                this.field(CONDITIONS + "quest.id", quest.id, value -> quest.id = value);
                this.target(quest.target);
                this.cycle(CONDITIONS + "quest.check", QuestConditionBlock.Check.values(), quest.check, value -> quest.check = value);
            }
            case FactionConditionBlock faction -> {
                this.field("mappet.gui.panels.factions", faction.id, value -> faction.id = value);
                this.target(faction.target);
                this.cycle(KEY + "check", FactionConditionBlock.Check.values(), faction.check, value -> faction.check = value);
                if (faction.check == FactionConditionBlock.Check.ATTITUDE) {
                    this.cycle(KEY + "attitude", FactionAttitude.values(), faction.attitude, value -> faction.attitude = value);
                } else {
                    this.comparison(faction.comparison);
                }
            }
            case WorldTimeConditionBlock time -> {
                this.cycle(KEY + "check", WorldTimeConditionBlock.Check.values(), time.check, value -> time.check = value);
                if (time.check == WorldTimeConditionBlock.Check.RANGE) {
                    this.number(KEY + "min", time.min, value -> time.min = (int) value);
                    this.number(KEY + "max", time.max, value -> time.max = (int) value);
                }
            }
            default -> { }
        }
    }

    private void comparison(Comparison comparison) {
        this.cycle(CONDITIONS + "comparison", ComparisonMode.values(), comparison.comparison, value -> comparison.comparison = value);
        this.number(CONDITIONS + "value", comparison.value, value -> comparison.value = value);
        this.field(CONDITIONS + "expression", comparison.expression, value -> comparison.expression = value);
    }

    private void target(Target target) {
        this.cycle(CONDITIONS + "target", TargetMode.values(), target.target, mode -> target.target = mode);
        if (target.target == TargetMode.SELECTOR) {
            this.field(CONDITIONS + "selector", target.selector, value -> target.selector = value);
        }
    }

    private void number(String key, double initial, DoubleConsumer change) {
        this.field(key, Double.toString(initial), raw -> {
            try {
                double number = Double.parseDouble(raw);
                if (Double.isFinite(number)) change.accept(number);
            } catch (NumberFormatException ignored) {
                // Keep the last complete value while editing.
            }
        });
    }

    private void field(String key, String initial, Consumer<String> change) {
        int x = this.fieldX();
        Component label = Component.translatable(key);
        this.labels.add(new Label(label, this.y + 5));
        EditBox input = new DashboardEditBox(this.font, x, this.y, this.width - x - 11, 18, label);
        input.setMaxLength(12000);
        input.setValue(initial);
        input.setResponder(change);
        this.addRenderableWidget(input);
        this.y += 20;
    }

    private <T extends Enum<T>> void cycle(String key, T[] choices, T selected, Consumer<T> change) {
        int x = this.fieldX();
        Component label = Component.translatable(key);
        this.labels.add(new Label(label, this.y + 5));
        this.addRenderableWidget(DashboardCycle.<T>builder(value -> Component.literal(value.name().toLowerCase(Locale.ROOT)))
                .withValues(choices).withInitialValue(selected).displayOnlyValue()
                .create(x, this.y, this.width - x - 11, 18, label, (button, value) -> {
                    change.accept(value);
                    this.rebuild();
                }));
        this.y += 20;
    }

    private int fieldX() {
        return this.left + (this.width - this.left) / 3;
    }

    private void tool(int x, String symbol, Runnable action) {
        this.addRenderableWidget(DashboardButton.create(Component.literal(symbol), b -> action.run())
                .bounds(x, 32, 19, 18));
    }

    private void move(int offset) {
        int next = this.selected + offset;
        if (next < 0 || next >= this.checker.condition.blocks.size()) return;
        Collections.swap(this.checker.condition.blocks, this.selected, next);
        this.selected = next;
        this.firstVisible = Math.clamp(this.firstVisible, Math.max(0, next - this.rows() + 1), next);
        this.rebuild();
    }

    private int rows() { return Math.max(1, (this.height - 107) / 18); }

    private static Component type(String type) { return Component.translatable("mappet.gui.condition_types." + type); }

    private void rebuild() {
        this.setFocused(null);
        this.clearWidgets();
        this.init();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (this.checker.mode == Checker.Mode.CONDITION && x < this.left && y >= 75 && vertical != 0) {
            this.firstVisible += vertical > 0 ? -1 : 1;
            this.rebuild();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xEE111319);
        graphics.drawString(this.font, this.title, 12, 12, 0xFFFFFF);
        for (Label label : this.labels) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(label.title.getString(), this.fieldX() - this.left - 4),
                    this.left, label.y, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() { this.minecraft.setScreen(this.parent); }

    @Override
    public boolean isPauseScreen() { return false; }

    private record Label(Component title, int y) {}
}
