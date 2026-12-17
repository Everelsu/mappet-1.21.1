package mchorse.mappet.client.gui;

import mchorse.mappet.api.misc.ServerSettings;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.network.MappetNetwork;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

final class DashboardSettings {
    private static final String STATE_KEY = "mappet.gui.states.";
    private static final String TRIGGER_KEY = "mappet.gui.settings.triggers.";

    private final MappetDashboardScreen screen;
    private CompoundTag states;
    private CompoundTag triggers;
    private String target = "~";
    private String trigger = "player_chat";
    private String state = "";
    private int scroll;
    private int triggerScroll;
    private static final List<String> TRIGGERS = ServerSettings.GLOBAL_TRIGGERS.stream().sorted().toList();

    DashboardSettings(MappetDashboardScreen screen, CompoundTag states, CompoundTag triggers) {
        this.screen = screen;
        this.states = states;
        this.triggers = triggers;
    }

    void reload() {
        send("states", "load", this.target, "");
        send("settings", "load", "", "");
    }

    private int middle() {
        return 20 + (this.screen.width - 20) / 2;
    }

    private int stateRows() {
        return Math.max(1, (this.screen.height - 98) / 18);
    }

    private int triggerRows() {
        return Math.max(1, Math.min(TRIGGERS.size(), (this.screen.height - 98) / 18));
    }

    void init() {
        Font font = Minecraft.getInstance().font;
        int middle = this.middle();
        List<String> targets = new ArrayList<>();
        targets.add("~");
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            connection.getOnlinePlayers().stream().map(PlayerInfo::getProfile).map(profile -> profile.getName())
                    .sorted(String.CASE_INSENSITIVE_ORDER).forEach(targets::add);
        }
        if (!targets.contains(this.target)) targets.add(this.target);
        this.screen.widget(DashboardCycle.builder(DashboardSettings::targetLabel).withValues(targets)
                .withInitialValue(this.target).displayOnlyValue()
                .create(30, 10, middle - 62, 20, Component.translatable(STATE_KEY + "pick"), (button, value) -> {
                    this.target = value;
                    this.states = new CompoundTag();
                    this.state = "";
                    this.scroll = 0;
                    this.screen.rebuild();
                    send("states", "load", value, "");
                }));
        this.screen.icon(middle - 30, 10, 64, 0, "mappet.gui.panels.modals.add", () ->
                Minecraft.getInstance().setScreen(new DashboardPrompt(this.screen,
                        Component.translatable("mappet.gui.panels.modals.add"), "",
                        value -> !value.isBlank() && !this.states.contains(value), value -> {
                    this.state = value;
                    this.storeState("", value, StringTag.valueOf(""));
                })));

        List<String> keys = this.states.getAllKeys().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        int rows = this.stateRows();
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, keys.size() - rows));
        for (int i = this.scroll; i < Math.min(this.scroll + rows, keys.size()); i++) {
            String key = keys.get(i);
            String display = key + " = " + this.states.get(key).getAsString();
            Component name = Component.literal(font.plainSubstrByWidth(display, middle - 48));
            this.screen.widget(DashboardIcon.row(30, 36 + (i - this.scroll) * 18, middle - 40, name,
                    key.equals(this.state), clicked -> {
                        if (this.state.equals(key)) return;
                        this.state = key;
                        this.screen.rebuild();
                    }));
        }
        if (this.states.contains(this.state)) this.initStateEditor(font, middle);

        int right = middle + 10;
        int width = this.screen.width - right - 10;
        int rowsVisible = this.triggerRows();
        this.triggerScroll = Math.clamp(this.triggerScroll, 0, TRIGGERS.size() - rowsVisible);
        for (int index = this.triggerScroll; index < this.triggerScroll + rowsVisible; index++) {
            String key = TRIGGERS.get(index);
            int count = this.triggers.getCompound(key).getList("Blocks", Tag.TAG_COMPOUND).size();
            String title = Component.translatable(TRIGGER_KEY + key).getString();
            if (count > 0) title += " (" + count + ")";
            Component name = Component.literal(font.plainSubstrByWidth(title, width - 8));
            this.screen.widget(DashboardIcon.row(right, 35 + (index - this.triggerScroll) * 18, width, name,
                    key.equals(this.trigger), clicked -> {
                        if (this.trigger.equals(key)) return;
                        this.trigger = key;
                        this.screen.rebuild();
                    }));
        }
        this.screen.widget(DashboardButton.create(Component.translatable("mappet.gui.triggers.title"), button -> {
            String key = this.trigger;
            Trigger value = new Trigger();
            value.deserializeNBT(this.triggers.getCompound(key));
            Minecraft.getInstance().setScreen(new TriggerEditorScreen(this.screen, value, edited ->
                    send("settings", "save", key, NBTToJsonLike.toJsonLike(edited.serializeNBT()))));
        }).bounds(right, this.screen.height - 30, width, 20));
    }

    private void initStateEditor(Font font, int middle) {
        int y = this.screen.height - 52;
        int typeWidth = Math.min(64, (middle - 48) / 2);
        EditBox name = new DashboardEditBox(font, 30, y, middle - 44 - typeWidth, 18,
                Component.translatable("mappet.dashboard.state_name"));
        name.setMaxLength(512);
        name.setValue(this.state);
        this.screen.widget(name);

        EditBox value = new DashboardEditBox(font, 30, y + 22, middle - 84, 18, Component.translatable("mappet.dashboard.state_value"));
        value.setMaxLength(12000);
        Tag current = this.states.get(this.state);
        StateType type = current instanceof ByteTag ? StateType.BOOLEAN
                : current instanceof NumericTag ? StateType.NUMBER : StateType.TEXT;
        value.setValue(type == StateType.BOOLEAN ? Boolean.toString(((ByteTag) current).getAsByte() != 0) : current.getAsString());
        this.screen.widget(value);

        var typeButton = this.screen.widget(DashboardCycle.builder(StateType::label).withValues(StateType.values())
                .withInitialValue(type).displayOnlyValue().create(middle - 10 - typeWidth, y, typeWidth, 18,
                        Component.translatable("mappet.dashboard.state_type"), (button, selected) -> {
                            if (selected == StateType.BOOLEAN) value.setValue("false");
                            if (selected == StateType.NUMBER) value.setValue("0");
                        }));
        this.screen.icon(middle - 52, y + 21, 48, 0, "mappet.dashboard.save", () -> {
            String id = name.getValue().trim();
            try {
                if (id.isEmpty() || (!id.equals(this.state) && this.states.contains(id))) {
                    throw new IllegalArgumentException();
                }
                this.storeState(this.state, id, typeButton.getValue().encode(value.getValue()));
                value.setTextColor(0xE0E0E0);
                name.setTextColor(0xE0E0E0);
            } catch (IllegalArgumentException exception) {
                value.setTextColor(0xFF5555);
                name.setTextColor(0xFF5555);
            }
        });
        String key = this.state;
        this.screen.icon(middle - 30, y + 21, 96, 0, "mappet.gui.panels.modals.remove", () ->
                Minecraft.getInstance().setScreen(new DashboardConfirm(remove -> {
                    Minecraft.getInstance().setScreen(this.screen);
                    if (remove) this.storeState(key, "", null);
                }, Component.translatable("mappet.gui.panels.modals.remove"), Component.literal(key))));
    }

    private void storeState(String previous, String key, Tag value) {
        CompoundTag change = new CompoundTag();
        change.putString("Previous", previous);
        change.putString("Key", key);
        if (value != null) change.put("Value", value);
        send("states", "save", this.target, change.toString());
    }

    private enum StateType {
        TEXT, NUMBER, BOOLEAN;

        Component label() {
            return Component.translatable("mappet.dashboard.state_type." + this.name().toLowerCase(java.util.Locale.ROOT));
        }

        Tag encode(String value) {
            return switch (this) {
                case TEXT -> StringTag.valueOf(value);
                case NUMBER -> {
                    double number = Double.parseDouble(value);
                    if (!Double.isFinite(number)) throw new IllegalArgumentException();
                    yield DoubleTag.valueOf(number);
                }
                case BOOLEAN -> {
                    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) throw new IllegalArgumentException();
                    yield ByteTag.valueOf(Boolean.parseBoolean(value));
                }
            };
        }
    }

    private static Component targetLabel(String target) {
        return target.equals("~") ? Component.translatable(STATE_KEY + "server")
                : Component.translatable(STATE_KEY + "player", target);
    }

    private static void send(String tab, String action, String id, String content) {
        PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(tab, action, id, content));
    }

    void receive(String tab, String id, String content) {
        try {
            if (tab.equals("states") && id.equals(this.target)) {
                CompoundTag data = NBTToJsonLike.parse(content);
                this.states = data.getCompound("Values");
                if (data.contains("Selected", Tag.TAG_STRING)) this.state = data.getString("Selected");
            } else if (tab.equals("settings")) {
                this.triggers = NBTToJsonLike.parse(content);
            }
            if (this.screen.isSettings()) this.screen.rebuild();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
            Minecraft.getInstance().player.displayClientMessage(Component.literal(exception.getMessage()), false);
        }
    }

    boolean scroll(double x, double y, double direction) {
        if (direction == 0 || x < 20 || y < 35) return false;
        int offset = direction > 0 ? -1 : 1;
        if (x < this.middle() && y < this.screen.height - 54) {
            int next = Math.clamp(this.scroll + offset, 0, Math.max(0, this.states.size() - this.stateRows()));
            if (next != this.scroll) {
                this.scroll = next;
                this.screen.rebuild();
            }
            return true;
        }
        if (x >= this.middle() && y < 35 + this.triggerRows() * 18) {
            int next = Math.clamp(this.triggerScroll + offset, 0, TRIGGERS.size() - this.triggerRows());
            if (next != this.triggerScroll) {
                this.triggerScroll = next;
                this.screen.rebuild();
            }
            return true;
        }
        return false;
    }

    void render(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int middle = this.middle();
        graphics.fill(20, 0, middle, this.screen.height, 0x66000000);
        graphics.fill(middle, 0, this.screen.width, this.screen.height, 0x88000000);
        graphics.drawString(font, Component.translatable("mappet.gui.settings.title"), middle + 10, 16, 0xFFFFFF);
        if (this.states.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable(STATE_KEY + "empty"), 30, 40, middle - 40, 0xDDDDDD);
        }
        int y = 44 + this.triggerRows() * 18;
        int width = this.screen.width - middle - 20;
        if (this.screen.height - 30 - y >= font.lineHeight * 2) {
            graphics.enableScissor(middle + 10, y, this.screen.width - 10, this.screen.height - 34);
            String description = Component.translatable(TRIGGER_KEY + "descriptions." + this.trigger).getString();
            graphics.drawWordWrap(font, Component.literal(description.replace("\\n", "\n")), middle + 10, y, width, 0xDDDDDD);
            graphics.disableScissor();
        }
    }
}
