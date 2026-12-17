package mchorse.mappet.client.gui;

import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.triggers.blocks.AbstractTriggerBlock;
import mchorse.mappet.api.triggers.blocks.CommandTriggerBlock;
import mchorse.mappet.api.triggers.blocks.DialogueTriggerBlock;
import mchorse.mappet.api.triggers.blocks.EventTriggerBlock;
import mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock;
import mchorse.mappet.api.triggers.blocks.SoundTriggerBlock;
import mchorse.mappet.api.triggers.blocks.StateTriggerBlock;
import mchorse.mappet.api.utils.TargetMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

final class TriggerEditorScreen extends MappetScreen {
    private static final String TRIGGER_KEY = "mappet.gui.triggers.";
    private final Screen parent;
    private final Trigger trigger;
    private final Consumer<Trigger> onSave;
    private final List<Label> labels = new ArrayList<>();
    private String addType = "command";
    private int selected;
    private int scroll;

    TriggerEditorScreen(Screen parent, Trigger trigger, Consumer<Trigger> onSave) {
        super(Component.translatable(TRIGGER_KEY + "title"));
        this.parent = parent;
        this.trigger = trigger;
        this.onSave = onSave;
    }

    private static Component typeLabel(String type) {
        return Component.translatable("mappet.gui.trigger_types." + type);
    }

    @Override
    protected void init() {
        this.labels.clear();
        int left = this.width >= 400 ? 140 : 112;
        int editorWidth = this.width - left - 36;
        this.addRenderableWidget(DashboardCycle.builder(TriggerEditorScreen::typeLabel).withValues(Trigger.FACTORY.getKeys())
                .withInitialValue(this.addType).displayOnlyValue()
                .create(12, 27, left - 34, 20, Component.translatable(TRIGGER_KEY + "context.add"), (b, type) -> this.addType = type));
        this.icon(left - 20, 27, 64, 0, TRIGGER_KEY + "context.add", () -> {
            this.trigger.blocks.add(Trigger.FACTORY.create(this.addType));
            this.selected = this.trigger.blocks.size() - 1;
            this.scroll = Math.max(0, this.selected - this.rows() + 1);
            this.rebuild();
        });

        int size = this.trigger.blocks.size();
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, size - this.rows()));
        for (int i = this.scroll; i < Math.min(size, this.scroll + this.rows()); i++) {
            int index = i;
            AbstractTriggerBlock block = this.trigger.blocks.get(i);
            Button button = DashboardButton.create(typeLabel(Trigger.FACTORY.getType(block)), clicked -> {
                this.selected = index;
                this.rebuild();
            }).bounds(12, 52 + (i - this.scroll) * 19, left - 12, 18);
            button.active = i != this.selected;
            this.addRenderableWidget(button);
        }

        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> {
            this.onClose();
            this.onSave.accept(this.trigger);
        }).bounds(this.width / 2 - 103, this.height - 28, 100, 20));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                .bounds(this.width / 2 + 3, this.height - 28, 100, 20));

        if (size == 0) return;
        this.icon(this.width - 30, 27, 96, 0, TRIGGER_KEY + "context.remove", () -> {
            this.trigger.blocks.remove(this.selected);
            this.selected = Math.max(0, Math.min(this.selected, this.trigger.blocks.size() - 1));
            this.rebuild();
        });
        if (this.selected > 0) this.moveButton(this.width - 74, "▲", -1);
        if (this.selected < size - 1) this.moveButton(this.width - 52, "▼", 1);

        AbstractTriggerBlock block = this.trigger.blocks.get(this.selected);
        int x = left + 14;
        int y = 52;
        this.number(x, y, editorWidth, Component.translatable(TRIGGER_KEY + "frequency"),
                block.frequency, number -> block.frequency = (int) Math.clamp(number, 1, Integer.MAX_VALUE));
        y += 34;
        Component type = typeLabel(Trigger.FACTORY.getType(block));
        switch (block) {
            case CommandTriggerBlock command -> this.field(x, y, editorWidth, type, command.command, value -> command.command = value);
            case DialogueTriggerBlock dialogue -> this.field(x, y, editorWidth, type, dialogue.dialogue, value -> dialogue.dialogue = value);
            case EventTriggerBlock event -> this.field(x, y, editorWidth, type, event.event, value -> event.event = value);
            case SoundTriggerBlock sound -> {
                this.field(x, y, editorWidth, type, sound.sound, value -> sound.sound = value);
                int half = (editorWidth - 6) / 2;
                this.number(x, y + 34, half, Component.translatable("mappet.dashboard.sound_volume"),
                        sound.volume, value -> sound.volume = (float) Math.clamp(value, 0, Float.MAX_VALUE));
                this.number(x + half + 6, y + 34, half, Component.translatable("mappet.dashboard.sound_pitch"),
                        sound.pitch, value -> sound.pitch = (float) Math.clamp(value, 0, Float.MAX_VALUE));
            }
            case ScriptTriggerBlock script -> {
                int half = (editorWidth - 6) / 2;
                this.field(x, y, half, Component.translatable(TRIGGER_KEY + "function"), script.function, value -> script.function = value);
                this.addRenderableWidget(new DashboardToggle(x + half + 6, y + 11, half, 18,
                        Component.translatable(TRIGGER_KEY + "script.inline"), script.inline, value -> {
                            script.inline = value;
                            this.rebuild();
                        }));
                if (script.inline) {
                    MultiLineEditBox editor = new DashboardTextArea(this.font, x, y + 35, editorWidth,
                            Math.max(20, this.height - y - 70), Component.empty(), type);
                    editor.setValue(script.code);
                    editor.setValueListener(value -> script.code = value);
                    this.addRenderableWidget(editor);
                } else {
                    this.field(x, y + 34, editorWidth, type, script.script, value -> script.script = value);
                }
            }
            case StateTriggerBlock state -> {
                this.field(x, y, editorWidth, Component.translatable("mappet.dashboard.state_name"), state.id, value -> state.id = value);
                this.field(x, y + 34, editorWidth, Component.translatable("mappet.dashboard.state_value"), state.value, value -> state.value = value);
                int half = (editorWidth - 6) / 2;
                this.addRenderableWidget(DashboardCycle.builder((StateTriggerBlock.Mode mode) -> Component.literal(mode.name()))
                        .withValues(StateTriggerBlock.Mode.values()).withInitialValue(state.mode).displayOnlyValue()
                        .create(x, y + 68, half, 18, Component.translatable("mappet.dashboard.state_mode"),
                                (button, mode) -> state.mode = mode));
                this.addRenderableWidget(DashboardCycle.builder((TargetMode mode) -> Component.literal(mode.name()))
                        .withValues(TargetMode.values()).withInitialValue(state.target.target).displayOnlyValue()
                        .create(x + half + 6, y + 68, half, 18, Component.translatable("mappet.dashboard.state_target"),
                                (button, mode) -> {
                                    state.target.target = mode;
                                    this.rebuild();
                                }));
                if (state.target.target == TargetMode.SELECTOR) {
                    this.field(x, y + 90, editorWidth, Component.translatable("mappet.dashboard.selector"),
                            state.target.selector, value -> state.target.selector = value);
                }
            }
            default -> { }
        }
    }

    private int rows() {
        return Math.max(1, (this.height - 84) / 19);
    }

    private void icon(int x, int y, int u, int v, String key, Runnable callback) {
        this.addRenderableWidget(new DashboardIcon(x, y, DashboardIcon.ATLAS, u, v, Component.translatable(key),
                false, button -> callback.run()));
    }

    private void moveButton(int x, String symbol, int offset) {
        this.addRenderableWidget(DashboardButton.create(Component.literal(symbol), button -> {
            Collections.swap(this.trigger.blocks, this.selected, this.selected + offset);
            this.selected += offset;
            this.scroll = Math.clamp(this.scroll, Math.max(0, this.selected - this.rows() + 1), this.selected);
            this.rebuild();
        }).bounds(x, 27, 20, 20));
    }

    private EditBox field(int x, int y, int width, Component label, String initial, Consumer<String> callback) {
        this.labels.add(new Label(x, y, width, label));
        EditBox input = new DashboardEditBox(this.font, x, y + 11, width, 18, label);
        input.setMaxLength(12000);
        input.setValue(initial);
        input.setResponder(callback);
        this.addRenderableWidget(input);
        return input;
    }

    private void number(int x, int y, int width, Component label, double initial, DoubleConsumer callback) {
        EditBox input = this.field(x, y, width, label, Double.toString(initial), value -> {
            try {
                double number = Double.parseDouble(value);
                if (Double.isFinite(number)) callback.accept(number);
            } catch (NumberFormatException ignored) {
                // Keep the last valid value while the number is still being typed.
            }
        });
        input.setFilter(value -> value.matches("[-+0-9.eE]*"));
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x < (this.width >= 400 ? 140 : 112) && y >= 52 && y < this.height - 32 && vertical != 0) {
            this.scroll += vertical > 0 ? -1 : 1;
            this.rebuild();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.fill(6, 6, this.width - 6, this.height - 6, 0xCC111111);
        graphics.drawString(this.font, this.title, 12, 12, 0xFFFFFF);
        for (Label label : this.labels) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(label.title.getString(), label.width),
                    label.x, label.y, 0xDDDDDD);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Label(int x, int y, int width, Component title) { }
}
