package mchorse.mappet.client.gui;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.network.BlockEditorNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** The centered trigger and emitter controls from the 1.12.2 block screens. */
public final class TriggerEmitterScreen extends MappetScreen {
    private static final String TRIGGER = "mappet.gui.trigger_block.";
    private static final String EMITTER = "mappet.gui.emitter_block.";
    private static final String BOX = TRIGGER + "bounding_box.";
    private final BlockEditorNetwork.Open packet;
    private final Screen parent;
    private final CompoundTag draft;
    private final DashboardContextMenu menu = new DashboardContextMenu();
    private final List<Label> labels = new ArrayList<>();
    private final List<EditBox> numbers = new ArrayList<>();
    private boolean expanded;
    private int boxTop;
    private int frameX;
    private int frameWidth;

    public TriggerEmitterScreen(BlockEditorNetwork.Open packet, Screen parent) {
        super(Component.translatable("block.mappet." + packet.kind()));
        this.packet = packet;
        this.parent = parent;
        this.draft = packet.data().copy();
    }

    @Override protected void init() {
        this.labels.clear();
        this.numbers.clear();
        this.frameWidth = Math.max(130, this.width / 2);
        this.frameX = (this.width - this.frameWidth) / 2;
        if (this.packet.kind().equals("trigger")) this.trigger();
        else this.emitter();
    }

    private void trigger() {
        int x = this.frameX;
        int w = this.frameWidth;
        int y = (this.height - (this.expanded ? 182 : 124)) / 2;
        this.labels.add(new Label(TRIGGER + "left", x, y, w, true));
        this.triggerButton("LeftClick", x, y + 15, w);
        this.labels.add(new Label(TRIGGER + "right", x, y + 47, w, true));
        this.triggerButton("RightClick", x, y + 62, w);
        this.addRenderableWidget(new DashboardToggle(x, y + 89, w, 14,
                Component.translatable(TRIGGER + "collidable"), this.draft.getBoolean("Collidable"),
                value -> this.draft.putBoolean("Collidable", value)));
        this.boxTop = y + 115;
        this.labels.add(new Label(BOX + "title", x + 13, this.boxTop, w - 13, true));
        if (!this.expanded) return;
        this.corner("BoundingBoxPos1", BOX + "pos1", x, this.boxTop + 16, w);
        this.corner("BoundingBoxPos2", BOX + "pos2", x, this.boxTop + 42, w);
    }

    private void triggerButton(String key, int x, int y, int width) {
        Trigger data = new Trigger();
        data.deserializeNBT(this.draft.getCompound(key));
        this.addRenderableWidget(new DashboardButton(x, y, width, 20, Component.translatable("mappet.gui.trigger.edit"),
                () -> this.minecraft.setScreen(new TriggerEditorScreen(this, data, edited ->
                        this.draft.put(key, edited.serializeNBT())))))
                .setTooltip(Tooltip.create(Component.translatable("mappet.gui.trigger.quantity", data.blocks.size())));
    }

    private void corner(String key, String title, int x, int y, int width) {
        this.labels.add(new Label(title, x, y + 5, width / 3, true));
        var values = this.draft.getList(key, Tag.TAG_DOUBLE);
        int start = x + width / 3;
        int each = (x + width - start) / 3;
        for (int i = 0; i < 3; i++) {
            int index = i;
            this.number(start + each * i, y, each - 2, Component.literal("XYZ".substring(i, i + 1)),
                    values.getDouble(i), 0, 1, value -> values.set(index, DoubleTag.valueOf(value)));
        }
    }

    private void emitter() {
        int x = this.frameX;
        int w = this.frameWidth;
        int y = (this.height - 98) / 2;
        this.labels.add(new Label(EMITTER + "condition", x, y, w, false));
        Checker checker = new Checker();
        boolean supported = checker.read(this.draft.get("Checker"));
        if (checker.mode == Checker.Mode.EXPRESSION) {
            var input = new DashboardEditBox(this.font, x, y + 15, w - 20, 20, Component.translatable("mappet.gui.checker.expression"));
            input.setMaxLength(10000);
            input.setValue(checker.expression);
            input.setResponder(value -> {
                checker.expression = value;
                this.draft.put("Checker", checker.serializeNBT());
            });
            this.addRenderableWidget(input);
        } else {
            this.addRenderableWidget(new DashboardButton(x, y + 15, w - 20, 20, Component.translatable("mappet.gui.checker.edit"),
                    () -> this.minecraft.setScreen(new EventConditionScreen(this, checker, updated ->
                            this.draft.put("Checker", updated.serializeNBT()))))).active = supported;
        }
        this.addRenderableWidget(new DashboardIcon(x + w - 20, y + 15, DashboardIcon.ATLAS, 240, 0,
                Component.translatable("mappet.gui.checker.toggle"), false, button -> {
                    if (!this.valid()) return;
                    checker.mode = checker.mode == Checker.Mode.CONDITION ? Checker.Mode.EXPRESSION : Checker.Mode.CONDITION;
                    this.draft.put("Checker", checker.serializeNBT());
                    this.rebuildWidgets();
                })).active = supported;
        int half = (w - 5) / 2;
        this.labels.add(new Label(EMITTER + "radius", x, y + 47, half, false));
        this.labels.add(new Label(EMITTER + "update", x + half + 5, y + 47, half, false));
        this.number(x, y + 62, half, Component.translatable(EMITTER + "radius"), this.draft.getFloat("Radius"),
                0, Float.MAX_VALUE, value -> this.draft.putFloat("Radius", (float) value));
        this.number(x + half + 5, y + 62, half, Component.translatable(EMITTER + "update"), this.draft.getInt("Update"),
                1, Integer.MAX_VALUE, value -> this.draft.putInt("Update", Math.max(1, (int) value)));
        this.addRenderableWidget(new DashboardToggle(x, y + 86, w, 14,
                Component.translatable(EMITTER + "disable"), this.draft.getBoolean("Disable"),
                value -> this.draft.putBoolean("Disable", value)))
                .setTooltip(Tooltip.create(Component.translatable(EMITTER + "disable_tootlip")));
    }

    private void number(int x, int y, int width, Component label, double initial, double min, double max, DoubleConsumer change) {
        EditBox field = this.addRenderableWidget(new DashboardEditBox(this.font, x, y, width, 20, label));
        field.setMaxLength(28);
        field.setValue(initial == Math.rint(initial) && initial <= Integer.MAX_VALUE ? Integer.toString((int) initial)
                : Double.toString(initial));
        this.numbers.add(field);
        field.setResponder(raw -> {
            try {
                double value = Double.parseDouble(raw);
                if (!Double.isFinite(value) || value < min || value > max) throw new NumberFormatException();
                change.accept(value);
                field.setTextColor(0xFFFFFF);
                field.setTooltip(null);
            } catch (NumberFormatException exception) {
                field.setTextColor(0xFF7777);
                field.setTooltip(Tooltip.create(Component.translatable("mappet.editor.invalid", label)));
            }
        });
    }

    private boolean valid() { return this.numbers.stream().noneMatch(input -> input.getTooltip() != null); }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (this.menu.click(x, y, button)) return true;
        if (this.packet.kind().equals("trigger") && x >= this.frameX && x < this.frameX + this.frameWidth
                && y >= this.boxTop - 2 && y < this.boxTop + 13) {
            if (!this.draft.contains("BoundingBoxPos1", Tag.TAG_LIST) || !this.draft.contains("BoundingBoxPos2", Tag.TAG_LIST)) {
                return true;
            }
            if (button == 1) {
                this.menu.open(this.font, (int) x, (int) y, this.width, this.height, List.of(
                        new DashboardContextMenu.Action(96, 32, BOX + "center", () -> this.changeBox(false)),
                        new DashboardContextMenu.Action(128, 32, BOX + "reset", () -> this.changeBox(true))));
                return true;
            }
            if (button == 0 && this.valid()) {
                this.expanded = !this.expanded;
                this.rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private void changeBox(boolean reset) {
        var from = this.draft.getList("BoundingBoxPos1", Tag.TAG_DOUBLE);
        var to = this.draft.getList("BoundingBoxPos2", Tag.TAG_DOUBLE);
        for (int i = 0; i < 3; i++) {
            double radius = reset ? 0.5 : (to.getDouble(i) - from.getDouble(i)) / 2;
            from.set(i, DoubleTag.valueOf(0.5 - radius));
            to.set(i, DoubleTag.valueOf(0.5 + radius));
        }
        this.rebuildWidgets();
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && this.menu.isOpen()) {
            this.menu.close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
        for (Label label : this.labels) {
            if (label.background) graphics.fill(label.x, label.y - 2, label.x + label.width, label.y + 10, 0x80000000);
            graphics.drawString(this.font, Component.translatable(label.key), label.x + 2, label.y, 0xFFFFFF);
        }
        if (this.packet.kind().equals("trigger")) {
            int top = this.boxTop;
            graphics.fill(this.frameX, top - 2, this.frameX + 13, top + 10, 0x80000000);
            graphics.blit(DashboardIcon.ATLAS, this.frameX + 3, top, this.expanded ? 144 : 152,
                    this.expanded ? 8 : 19, 7, 7);
        }
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float tick) {
        super.render(graphics, x, y, tick);
        this.menu.render(graphics, this.font, x, y);
    }

    @Override public void onClose() {
        if (!this.valid()) return;
        BlockEditorScreen.sendChanges(this.packet, this.draft);
        this.minecraft.setScreen(this.parent);
    }

    @Override public boolean isPauseScreen() { return false; }

    private record Label(String key, int x, int y, int width, boolean background) {}
}
