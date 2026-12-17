package mchorse.mappet.client.gui;

import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

final class DashboardLogs {
    private static final String KEY = "mappet.gui.logs.";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
    private final MappetDashboardScreen screen;
    private final DashboardContextMenu menu = new DashboardContextMenu();
    private final EnumSet<Level> levels = EnumSet.allOf(Level.class);
    private List<Entry> all = List.of();
    private List<Line> lines = List.of();
    private String query = "";
    private boolean ignoreCase;
    private boolean regex;
    private boolean messageOnly;
    private int scroll;

    DashboardLogs(MappetDashboardScreen screen) { this.screen = screen; }

    private int right() { return 20 + (this.screen.width - 20) * 3 / 4; }
    private int bottom() { return this.screen.height - 40; }

    void init() {
        var font = Minecraft.getInstance().font;
        int toggleWidth = Math.max(50, (this.screen.width - 20) / 5 - 10);
        int right = this.screen.width - 10 - toggleWidth;
        EditBox search = new DashboardEditBox(font, 30, this.screen.height - 30, this.right() - 30, 20,
                Component.translatable("mappet.gui.search"));
        search.setHint(Component.translatable("mappet.gui.search"));
        search.setMaxLength(512);
        search.setValue(this.query);
        search.setResponder(value -> { this.query = value; this.filter(); });
        this.screen.widget(search);
        DashboardToggle ignore = this.screen.widget(new DashboardToggle(right, this.screen.height - 30, toggleWidth, 20,
                Component.translatable(KEY + "toggle.ignore_case"), this.ignoreCase, value -> {
                    this.ignoreCase = value;
                    this.filter();
                }));
        ignore.active = !this.regex;
        this.screen.widget(new DashboardToggle(right, this.screen.height - 60, toggleWidth, 20,
                Component.translatable(KEY + "toggle.regex"), this.regex, value -> {
                    this.regex = value;
                    ignore.active = !value;
                    this.filter();
                }));
        this.screen.widget(new DashboardToggle(right, this.screen.height - 90, toggleWidth, 20,
                Component.translatable(KEY + "toggle.onlyMessage"), this.messageOnly, value -> {
                    this.messageOnly = value;
                    this.filter();
                }));
        int y = 18;
        for (Level level : Level.values()) {
            this.screen.widget(new DashboardToggle(right + 4, y, toggleWidth - 8, 16,
                    Component.literal(level.name()), this.levels.contains(level), value -> {
                        if (value) this.levels.add(level);
                        else this.levels.remove(level);
                        this.filter();
                    }));
            y += 16;
        }
        this.filter();
    }

    void reload() { PacketDistributor.sendToServer(new MappetNetwork.RequestMapLogPayload()); }

    void receive(CompoundTag tag) {
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        var entries = new ArrayList<Entry>(list.size());
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag row = list.getCompound(i);
            try {
                entries.add(new Entry(row.getLong("Time"), Level.valueOf(row.getString("Level")), row.getString("Message")));
            } catch (IllegalArgumentException ignored) {
                // Older clients can skip newly added levels.
            }
        }
        this.all = entries;
        this.filter();
    }

    private void filter() {
        Pattern pattern;
        try {
            pattern = this.regex ? Pattern.compile(this.query) : null;
        } catch (PatternSyntaxException exception) {
            this.lines = List.of();
            this.scroll = 0;
            return;
        }
        String query = this.ignoreCase && !this.regex ? this.query.toLowerCase(Locale.ROOT) : this.query;
        var lines = new ArrayList<Line>();
        Font font = Minecraft.getInstance().font;
        int y = 0;
        for (Entry entry : this.all) {
            if (!this.levels.contains(entry.level)) continue;
            String text = this.messageOnly ? entry.message : entry.line();
            boolean matches = pattern != null ? pattern.matcher(text).find()
                    : (this.ignoreCase ? text.toLowerCase(Locale.ROOT) : text).contains(query);
            if (!matches) continue;
            for (var line : font.split(Component.literal(entry.line()), Math.max(20, this.right() - 50))) {
                lines.add(new Line(y, line, entry));
                y += 10;
            }
            y += 5;
        }
        this.lines = lines;
        this.scroll = 0;
    }

    boolean scroll(double x, double y, double direction) {
        if (x < 30 || x >= this.right() || y < 10 || y >= this.bottom() || direction == 0) return false;
        int end = this.lines.isEmpty() ? 0 : this.lines.getLast().y + 10;
        this.scroll = Math.clamp(this.scroll + (direction > 0 ? -15 : 15), 0, Math.max(0, end - this.bottom() + 30));
        return true;
    }

    boolean click(double x, double y, int button) {
        if (this.menu.click(x, y, button)) return true;
        if (button != 1 || x < 20) return false;
        var actions = new ArrayList<DashboardContextMenu.Action>();
        if (x >= 30 && x < this.right() && y >= 10 && y < this.bottom()) {
            int at = (int) y + this.scroll - 20;
            this.lines.stream().filter(line -> at >= line.y && at < line.y + 10).findFirst().ifPresent(line ->
                    actions.add(new DashboardContextMenu.Action(192, 0, KEY + "context.copy",
                            () -> Minecraft.getInstance().keyboardHandler.setClipboard(line.entry.message))));
        }
        actions.add(new DashboardContextMenu.Action(240, 0, KEY + "context.update", this::reload));
        this.menu.open(Minecraft.getInstance().font, (int) x, (int) y, this.screen.width, this.screen.height, actions);
        return true;
    }

    boolean closeMenu() {
        if (!this.menu.isOpen()) return false;
        this.menu.close();
        return true;
    }

    void renderMenu(GuiGraphics graphics, int x, int y) { this.menu.render(graphics, Minecraft.getInstance().font, x, y); }

    void render(GuiGraphics graphics) {
        var font = Minecraft.getInstance().font;
        graphics.fill(30, 10, this.right(), this.bottom(), 0x80000000);
        int levelsLeft = this.screen.width - 10 - (this.screen.width - 20) / 5;
        graphics.fill(levelsLeft, 10, this.screen.width - 10, Math.max(84, this.screen.height / 2 - 10), 0x80000000);
        graphics.enableScissor(30, 10, this.right(), this.bottom());
        for (Line line : this.lines) {
            int y = 20 + line.y - this.scroll;
            if (y + 9 < 10 || y >= this.bottom()) continue;
            graphics.drawString(font, line.text, 40, y, line.entry.level.color, false);
        }
        graphics.disableScissor();
    }

    private enum Level {
        ERROR(0xFF5555), WARNING(0xFFAA00), INFO(0xFFFFFF), DEBUG(0xAAAAAA);
        final int color;
        Level(int color) { this.color = color; }
    }

    private record Entry(long time, Level level, String message) {
        String line() { return "[" + TIME.format(Instant.ofEpochMilli(this.time)) + "] [" + this.level + "] " + this.message; }
    }

    private record Line(int y, FormattedCharSequence text, Entry entry) {}

}
