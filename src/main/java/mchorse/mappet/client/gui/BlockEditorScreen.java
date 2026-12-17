package mchorse.mappet.client.gui;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.regions.RegionShape;
import mchorse.mappet.network.BlockEditorNetwork;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class BlockEditorScreen extends MappetScreen {
    private final BlockEditorNetwork.Open packet;
    private final Screen parent;
    private final CompoundTag draft;
    private final List<Field> fields = new ArrayList<>();
    private Component error = Component.empty();
    private int left;
    private int panelWidth;
    private int nextY;

    public BlockEditorScreen(BlockEditorNetwork.Open packet, Screen parent) {
        super(Component.translatable("block.mappet." + packet.kind()));
        this.packet = packet;
        this.parent = parent;
        this.draft = packet.data().copy();
    }

    @Override
    protected void init() {
        this.panelWidth = Math.min(350, this.width - 32);
        this.left = (this.width - this.panelWidth) / 2;
        this.nextY = 35;
        this.fields.clear();

        switch (this.packet.kind()) {
            case "region" -> {
                this.number("RadiusX", "mappet.editor.radius_x");
                this.number("RadiusY", "mappet.editor.radius_y");
                this.number("RadiusZ", "mappet.editor.radius_z");
                this.number("Update", "mappet.gui.region.update");
                this.trigger("OnEnter", "mappet.gui.region.on_enter");
                this.trigger("OnExit", "mappet.gui.region.on_exit");
                this.editButton("mappet.editor.region_behavior", () -> this.minecraft.setScreen(new RegionBehavior()));
            }
            case "condition_model" -> {
                this.toggle("Global", "mappet.editor.global");
                this.number("frequency", "mappet.gui.region.update");
                this.editButton("mappet.editor.model_variants", () -> this.minecraft.setScreen(new ModelVariants()));
                if (this.draft.getList("list", Tag.TAG_COMPOUND).isEmpty()) {
                    this.checker("Checker", "mappet.gui.emitter_block.condition");
                    this.editButton("mappet.editor.entity", () -> this.editEntity(this, this.draft, "Morph"));
                    this.tag("Morph", "mappet.editor.morph");
                }
            }
        }

        int half = (this.panelWidth - 8) / 2;
        int buttonY = this.height - 30;
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> this.save())
                .bounds(this.left, buttonY, half, 20));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                .bounds(this.left + half + 8, buttonY, half, 20));
    }

    private void number(String key, String translation) {
        Component label = Component.translatable(translation);
        EditBox input = new DashboardEditBox(this.font, this.left + this.panelWidth - 78, this.nextY, 78, 18, label);
        input.setMaxLength(30);
        Tag tag = this.draft.get(key);
        input.setValue(tag.getAsString());
        this.fields.add(new Field(key, label, input));
        this.addRenderableWidget(input);
        this.nextY += 22;
    }

    private void toggle(String key, String translation) {
        this.addRenderableWidget(new DashboardToggle(this.left, this.nextY, this.panelWidth, 20,
                Component.translatable(translation), this.draft.getBoolean(key), value -> this.draft.putBoolean(key, value)));
        this.nextY += 22;
    }

    private void trigger(String key, String translation) {
        this.editButton(translation, () -> {
            Trigger data = new Trigger();
            data.deserializeNBT(this.draft.getCompound(key));
            this.minecraft.setScreen(new TriggerEditorScreen(this, data, edited ->
                    this.draft.put(key, edited.serializeNBT())));
        });
    }

    private void checker(String key, String translation) {
        this.editButton(translation, () -> this.editChecker(this, this.draft, key));
    }

    private void editChecker(Screen parent, CompoundTag owner, String key) {
        Checker checker = new Checker();
        if (!checker.read(owner.get(key))) {
            this.minecraft.player.displayClientMessage(Component.translatable("mappet.event_graph.raw_preserved"), false);
            return;
        }
        CompoundTag before = checker.serializeNBT();
        this.minecraft.setScreen(new EventConditionScreen(parent, checker, updated -> {
            CompoundTag next = updated.serializeNBT();
            if (!next.equals(before)) owner.put(key, next);
        }));
    }

    private void editEntity(Screen parent, CompoundTag owner, String key) {
        CompoundTag morphTag = owner.getCompound(key);
        MorphData current = new MorphData();
        current.deserializeNBT(morphTag);
        String initial = current.type == MorphData.MorphType.ENTITY ? current.entityId : morphTag.getString("Name");
        this.minecraft.setScreen(new EntityPickerScreen(parent, initial, false, false, input -> {
            CompoundTag morph = morphTag.copy();
            morph.putString("Type", "ENTITY");
            if (!input.equals(morph.getString("EntityId"))) morph.remove("EntityNbt");
            morph.putString("EntityId", input);
            owner.put(key, morph);
        }));
    }

    private void tag(String key, String translation) {
        this.editButton(translation, () ->
                this.minecraft.setScreen(new CompoundEditor(this, Component.translatable(translation),
                        this.draft.getCompound(key), value -> this.draft.put(key, value))));
    }

    private void editButton(String translation, Runnable open) {
        this.addRenderableWidget(DashboardButton.create(Component.translatable(translation), b -> {
            if (this.storeNumbers()) open.run();
        }).bounds(this.left, this.nextY, this.panelWidth, 20));
        this.nextY += 22;
    }

    private boolean storeNumbers() {
        for (Field field : this.fields) {
            String text = field.input.getValue();
            try {
                double number = Double.parseDouble(text);
                boolean interval = field.key.equals("Update") || field.key.equals("frequency");
                if (!Double.isFinite(number) || number < (interval ? 1 : 0)
                        || field.key.equals("frequency") && number > 1200) throw new NumberFormatException();
                switch (this.draft.get(field.key).getId()) {
                    case Tag.TAG_INT -> this.draft.putInt(field.key, Integer.parseInt(text));
                    case Tag.TAG_FLOAT -> {
                        if (number > Float.MAX_VALUE) throw new NumberFormatException();
                        this.draft.putFloat(field.key, (float) number);
                    }
                    default -> this.draft.putDouble(field.key, number);
                }
            } catch (NumberFormatException exception) {
                this.error = Component.translatable("mappet.editor.invalid", field.label);
                return false;
            }
        }
        this.error = Component.empty();
        return true;
    }

    private void save() {
        if (!this.storeNumbers()) return;
        sendChanges(this.packet, this.draft);
        this.onClose();
    }

    static void sendChanges(BlockEditorNetwork.Open packet, CompoundTag draft) {
        CompoundTag changes = new CompoundTag();
        for (String key : draft.getAllKeys()) {
            Tag value = draft.get(key);
            if (!value.equals(packet.data().get(key))) changes.put(key, value);
        }
        if (!changes.isEmpty()) {
            PacketDistributor.sendToServer(new BlockEditorNetwork.Save(
                    packet.pos(), packet.kind(), packet.dimension(), packet.data(), changes));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        graphics.fill(this.left - 10, 8, this.left + this.panelWidth + 10, this.height - 4, 0xCC111111);
        graphics.drawString(this.font, this.title, this.left, 17, 0xFFFFFF);
        for (Field field : this.fields) {
            graphics.drawString(this.font, field.label, this.left + 2, field.input.getY() + 5, 0xFFFFFF);
        }
        graphics.drawString(this.font, this.error, this.left, this.height - 43, 0xFFAAAA);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Field(String key, Component label, EditBox input) {}

    private class SubEditor extends MappetScreen {
        final Screen parent;

        SubEditor(Screen parent, String key) { super(Component.translatable(key)); this.parent = parent; }

        Button button(String key, int x, int y, int width, Runnable action) {
            return this.addRenderableWidget(DashboardButton.create(Component.translatable(key), b -> action.run())
                    .bounds(x, y, width, 20));
        }

        void back() {
            this.button("mappet.gui.interaction.back", this.width / 2 - 75, this.height - 29, 150, this::onClose);
        }

        @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {
            graphics.fill(0, 0, this.width, this.height, 0xEE111319);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFF);
        }

        @Override public void onClose() { this.minecraft.setScreen(this.parent); }
        @Override public boolean isPauseScreen() { return false; }
    }

    private final class RegionBehavior extends SubEditor {
        RegionBehavior() { super(BlockEditorScreen.this, "mappet.editor.region_behavior"); }

        @Override protected void init() {
            int w = Math.min(290, this.width - 30);
            int x = (this.width - w) / 2;
            var shapes = mchorse.mappet.tile.RegionBlockEntity.Shape.values();
            var shape = mchorse.mappet.utils.EnumUtils.getValue(BlockEditorScreen.this.draft.getString("Shape"),
                    shapes, mchorse.mappet.tile.RegionBlockEntity.Shape.BOX);
            this.addRenderableWidget(DashboardCycle.builder((mchorse.mappet.tile.RegionBlockEntity.Shape item) ->
                            Component.translatable("mappet.editor.shape." + item.name().toLowerCase(java.util.Locale.ROOT)))
                    .withValues(shapes).withInitialValue(shape).create(x, 32, w, 20,
                            Component.translatable("mappet.gui.region.shapes"),
                            (button, value) -> BlockEditorScreen.this.draft.putString("Shape", value.name())))
                    .active = BlockEditorScreen.this.draft.getList("Shapes", Tag.TAG_COMPOUND).isEmpty();
            this.addRenderableWidget(new DashboardToggle(x, 58, w, 20, Component.translatable("mappet.gui.region.check_entities"),
                    BlockEditorScreen.this.draft.getBoolean("CheckEntities"),
                    value -> BlockEditorScreen.this.draft.putBoolean("CheckEntities", value)));
            EditBox expression = new DashboardEditBox(this.font, x, 94, w, 20, Component.translatable("mappet.gui.region.enabled"));
            expression.setMaxLength(4096);
            expression.setHint(Component.translatable("mappet.gui.region.enabled"));
            expression.setValue(BlockEditorScreen.this.draft.getString("Enabled"));
            expression.setResponder(value -> BlockEditorScreen.this.draft.putString("Enabled", value));
            this.addRenderableWidget(expression);
            this.addRenderableWidget(DashboardButton.create(Component.translatable("mappet.gui.region.on_tick"), button -> {
                Trigger trigger = new Trigger();
                trigger.deserializeNBT(BlockEditorScreen.this.draft.getCompound("OnTick"));
                this.minecraft.setScreen(new TriggerEditorScreen(this, trigger,
                        value -> BlockEditorScreen.this.draft.put("OnTick", value.serializeNBT())));
            }).bounds(x, 120, w, 20));
            this.button("mappet.editor.region_parts", x, 146, w, () -> this.minecraft.setScreen(new RegionParts(this)));
            this.button("mappet.editor.region_states", x, 172, w, () -> this.minecraft.setScreen(new RegionStates(this)));
            this.back();
        }
    }

    private final class RegionStates extends SubEditor {
        RegionStates(Screen parent) { super(parent, "mappet.editor.region_states"); }

        @Override protected void init() {
            CompoundTag region = BlockEditorScreen.this.draft;
            int w = Math.min(290, this.width - 30);
            int x = (this.width - w) / 2;
            this.button("mappet.editor.region_checker", x, 32, w,
                    () -> BlockEditorScreen.this.editChecker(this, region, "EnabledChecker"));
            int delay = region.getInt("Delay");
            EditBox delayInput = this.addRenderableWidget(new DashboardEditBox(this.font, x, 57, w, 18,
                    Component.translatable("mappet.gui.region.delay")));
            delayInput.setValue(delay == 0 ? "" : Integer.toString(delay));
            delayInput.setHint(Component.translatable("mappet.gui.region.delay"));
            delayInput.setResponder(input -> {
                try {
                    int value = input.isBlank() ? 0 : Integer.parseInt(input);
                    if (value < 0) throw new NumberFormatException();
                    region.putInt("Delay", value);
                    delayInput.setTextColor(0xFFFFFF);
                } catch (NumberFormatException exception) {
                    delayInput.setTextColor(0xFF7777);
                }
            });
            EditBox state = this.addRenderableWidget(new DashboardEditBox(this.font, x, 81, w, 18,
                    Component.translatable("mappet.gui.region.state")));
            state.setMaxLength(256);
            state.setValue(region.getString("State"));
            state.setHint(Component.translatable("mappet.gui.region.state"));
            state.setResponder(input -> region.putString("State", input));
            this.flag("WriteState", "mappet.gui.region.write_states", x, 106, w, region);
            this.flag("Additive", "mappet.gui.region.additive", x, 130, w, region);
            this.flag("Once", "mappet.gui.region.once", x, 154, w, region);
            this.addRenderableWidget(DashboardCycle.<Boolean>builder(value -> Component.translatable(
                    value ? "mappet.editor.region_entity" : "mappet.editor.global"))
                    .withValues(false, true).withInitialValue(region.getInt("Target") != 0).displayOnlyValue()
                    .create(x, 178, w, 20, Component.translatable("mappet.editor.region_target"),
                            (b, value) -> region.putInt("Target", value ? 1 : 0)));
            this.back();
        }

        private void flag(String key, String label, int x, int y, int width, CompoundTag region) {
            this.addRenderableWidget(new DashboardToggle(x, y, width, 20, Component.translatable(label),
                    region.getBoolean(key), value -> region.putBoolean(key, value)));
        }
    }

    private abstract class EntriesEditor extends SubEditor {
        final ListTag entries;
        private final String key;
        private int current;
        int left;
        int panel;

        EntriesEditor(Screen parent, String title, String key) {
            super(parent, title);
            this.key = key;
            this.entries = BlockEditorScreen.this.draft.getList(key, Tag.TAG_COMPOUND);
        }

        @Override protected void init() {
            this.panel = Math.min(290, this.width - 32);
            this.left = (this.width - this.panel) / 2;
            this.button("+", this.left, 32, 20, () -> {
                this.entries.add(this.create());
                this.current = this.entries.size() - 1;
                this.changed();
            }).active = this.entries.size() < 128;
            this.button("×", this.left + 23, 32, 20, () -> {
                this.entries.remove(this.current);
                this.current = Math.max(0, Math.min(this.current, this.entries.size() - 1));
                this.changed();
            }).active = !this.entries.isEmpty();
            this.button("↑", this.left + 46, 32, 20, () -> this.move(-1)).active = this.current > 0;
            this.button("↓", this.left + 69, 32, 20, () -> this.move(1)).active = this.current + 1 < this.entries.size();
            if (!this.entries.isEmpty()) {
                this.addRenderableWidget(DashboardCycle.<Integer>builder(index -> Component.literal(this.font.plainSubstrByWidth(
                                (index + 1) + ". " + this.label(this.entries.getCompound(index)), this.panel - 108)))
                        .withValues(java.util.stream.IntStream.range(0, this.entries.size()).boxed().toList())
                        .withInitialValue(this.current).displayOnlyValue()
                        .create(this.left + 93, 32, this.panel - 93, 20, this.title, (b, index) -> {
                            this.current = index;
                            this.rebuildWidgets();
                        }));
                this.edit(this.entries.getCompound(this.current));
            } else {
                this.addRenderableWidget(new net.minecraft.client.gui.components.StringWidget(this.left, 62, this.panel, 20,
                        Component.translatable("mappet.editor.entries_empty"), this.font));
            }
            this.back();
        }

        private void changed() {
            BlockEditorScreen.this.draft.put(this.key, this.entries);
            this.rebuild();
        }

        void rebuild() { this.rebuildWidgets(); }

        private void move(int delta) {
            int at = this.current + delta;
            Tag entry = this.entries.set(at, this.entries.get(this.current));
            this.entries.set(this.current, entry);
            this.current = at;
            this.changed();
        }

        abstract CompoundTag create();
        abstract String label(CompoundTag entry);
        abstract void edit(CompoundTag entry);
    }

    private final class ModelVariants extends EntriesEditor {
        ModelVariants() { super(BlockEditorScreen.this, "mappet.editor.model_variants", "list"); }

        @Override CompoundTag create() {
            CompoundTag entry = new CompoundTag();
            entry.put("checker", net.minecraft.nbt.StringTag.valueOf("1"));
            MorphData model = new MorphData();
            model.type = MorphData.MorphType.ENTITY;
            entry.put("morph", model.serializeNBT());
            return entry;
        }

        @Override String label(CompoundTag entry) {
            CompoundTag model = entry.getCompound("morph");
            return model.contains("EntityId") ? model.getString("EntityId") : model.getString("Name");
        }

        @Override void edit(CompoundTag entry) {
            this.button("mappet.gui.emitter_block.condition", this.left, 62, this.panel,
                    () -> BlockEditorScreen.this.editChecker(this, entry, "checker"));
            this.button("mappet.editor.entity", this.left, 88, this.panel,
                    () -> BlockEditorScreen.this.editEntity(this, entry, "morph"));
            this.button("mappet.editor.morph", this.left, 114, this.panel,
                    () -> this.minecraft.setScreen(new CompoundEditor(this, Component.translatable("mappet.editor.morph"),
                            entry.getCompound("morph"), tag -> {
                                entry.put("morph", tag);
                                this.rebuild();
                            })));
        }
    }

    private final class RegionParts extends EntriesEditor {
        RegionParts(Screen parent) { super(parent, "mappet.editor.region_parts", "Shapes"); }

        @Override CompoundTag create() {
            CompoundTag part = new CompoundTag();
            part.putString("Type", RegionShape.BOX);
            return part;
        }

        @Override String label(CompoundTag entry) { return this.name(entry.getString("Type")).getString(); }

        private Component name(String type) { return Component.translatable("mappet.editor.part." + type); }

        @Override void edit(CompoundTag part) {
            String type = part.getString("Type");
            var types = new ArrayList<>(List.of(RegionShape.BOX, RegionShape.SPHERE, RegionShape.CYLINDER));
            if (!types.contains(type)) types.add(type);
            this.addRenderableWidget(DashboardCycle.<String>builder(this::name).withValues(types).withInitialValue(type)
                    .displayOnlyValue().create(this.left, 61, this.panel, 20, Component.translatable("mappet.gui.region.shapes"),
                            (b, value) -> {
                                part.putString("Type", value);
                                this.rebuildWidgets();
                            }));
            int third = (this.panel - 8) / 3;
            this.decimal(part, "PosX", 0, this.left, 105, third);
            this.decimal(part, "PosY", 0, this.left + third + 4, 105, third);
            this.decimal(part, "PosZ", 0, this.left + 2 * (third + 4), 105, third);
            if (type.equals(RegionShape.BOX)) {
                this.decimal(part, "SizeX", 1, this.left, 150, third);
                this.decimal(part, "SizeY", 1, this.left + third + 4, 150, third);
                this.decimal(part, "SizeZ", 1, this.left + 2 * (third + 4), 150, third);
            } else if (type.equals(RegionShape.SPHERE) || type.equals(RegionShape.CYLINDER)) {
                int half = (this.panel - 4) / 2;
                this.decimal(part, "Horizontal", 1, this.left, 150, half);
                this.decimal(part, "Vertical", 1, this.left + half + 4, 150, half);
            }
        }

        private void decimal(CompoundTag part, String key, int fallback, int x, int y, int width) {
            Component label = Component.translatable("mappet.editor.part." + key);
            this.addRenderableWidget(new net.minecraft.client.gui.components.StringWidget(x, y - 15, width, 10, label, this.font));
            EditBox input = this.addRenderableWidget(new DashboardEditBox(this.font, x, y, width, 18, label));
            input.setValue(Double.toString(RegionShape.number(part, key, fallback)));
            input.setResponder(value -> {
                try {
                    double number = Double.parseDouble(value);
                    if (!Double.isFinite(number) || Math.abs(number) > 30_000_000 || fallback == 1 && number < 0) {
                        throw new NumberFormatException();
                    }
                    part.putDouble(key, number);
                    input.setTextColor(0xFFFFFF);
                } catch (NumberFormatException exception) {
                    input.setTextColor(0xFF7777);
                }
            });
        }
    }

    private final class CompoundEditor extends MappetScreen {
        private final Screen parent;
        private final CompoundTag initial;
        private final Consumer<CompoundTag> save;
        private MultiLineEditBox text;
        private Component error = Component.empty();

        CompoundEditor(Screen parent, Component title, CompoundTag initial, Consumer<CompoundTag> save) {
            super(title);
            this.parent = parent;
            this.initial = initial;
            this.save = save;
        }

        @Override
        protected void init() {
            String current = this.text == null
                    ? NBTToJsonLike.toJsonLike(this.initial) : this.text.getValue();
            this.text = this.addRenderableWidget(new DashboardTextArea(this.font, 20, 32, this.width - 40,
                    this.height - 88, Component.empty(), this.title));
            this.text.setValue(current);
            this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> {
                try {
                    CompoundTag tag = NBTToJsonLike.parse(this.text.getValue());
                    this.onClose();
                    this.save.accept(tag);
                } catch (CommandSyntaxException exception) {
                    this.error = Component.literal(exception.getMessage());
                }
            }).bounds(this.width / 2 - 104, this.height - 30, 100, 20));
            this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                    .bounds(this.width / 2 + 4, this.height - 30, 100, 20));
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, this.width, this.height, 0xBB111111);
            graphics.drawString(this.font, this.title, 20, 15, 0xFFFFFF);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(this.error.getString(), this.width - 40),
                    20, this.height - 47, 0xFFAAAA);
        }

        @Override
        public void onClose() {
            this.minecraft.setScreen(this.parent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
