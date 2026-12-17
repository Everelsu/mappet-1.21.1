package mchorse.mappet.client.gui;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mchorse.mappet.api.dialogues.Dialogue;
import mchorse.mappet.api.events.EventGraph;
import mchorse.mappet.api.huds.HudScene;
import mchorse.mappet.api.quests.QuestChain;
import mchorse.mappet.client.gui.editors.UICraftingEditor;
import mchorse.mappet.client.gui.editors.UIDocsPanel;
import mchorse.mappet.client.gui.editors.UIFactionEditor;
import mchorse.mappet.client.gui.editors.UINpcPresetEditor;
import mchorse.mappet.client.gui.editors.UIQuestEditor;
import mchorse.mappet.client.gui.framework.UIBaseScreen;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.elements.UICodeEditor;
import mchorse.mappet.network.MappetNetwork;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MappetDashboardScreen extends UIBaseScreen {
    private static final String KEY = "mappet.gui.panels.";
    private static final List<Panel> PANELS = List.of(
            new Panel("settings", 0, 0), new Panel("crafting", 0, 48), new Panel("quests", 16, 48),
            new Panel("events", 80, 48), new Panel("dialogues", 64, 48), new Panel("regions", 128, 32),
            new Panel("condition_models", 240, 16), new Panel("npcs", 96, 48), new Panel("factions", 128, 48),
            new Panel("chains", 48, 16), new Panel("scripts", 16, 0), new Panel("huds", 112, 0),
            new Panel("logs", 0, 0));

    private final DashboardSettings settings;
    private final DashboardLogs logs = new DashboardLogs(this);
    private final DashboardContextMenu contentMenu = new DashboardContextMenu();
    private final List<String> entries = new ArrayList<>();
    private final List<Button> rows = new ArrayList<>();
    private Panel panel = PANELS.getFirst();
    private DashboardEditor graph;
    private CompoundTag graphSnapshot;
    private boolean graphFocused;
    private Form form;
    private UICodeEditor code;
    private String codeBaseline = "";
    private String selectedId = "";
    private String pendingId = "";
    private String draft = "";
    private String lastSaved = "";
    private String query = "";
    private String folder = "";
    private Component error = Component.empty();
    private boolean sidebar = true;
    private boolean raw;
    private boolean docs;
    private int sidebarX;
    private int scroll;

    public MappetDashboardScreen(CompoundTag states, CompoundTag triggers) {
        super(Component.literal("Mappet"));
        this.settings = new DashboardSettings(this, states, triggers);
    }

    boolean isSettings() { return this.panel.name.equals("settings"); }
    private boolean isLogs() { return this.panel.name.equals("logs"); }
    private boolean isScript() { return this.panel.name.equals("scripts"); }

    private boolean isBlockDirectory() {
        return this.panel.name.equals("regions") || this.panel.name.equals("condition_models");
    }

    private boolean ready() { return !this.selectedId.isEmpty() && this.pendingId.isEmpty(); }
    private int paneWidth() { return Math.max(50, this.sidebarX - 40); }
    private int graphWidth() { return this.graph instanceof HudSceneScreen ? this.width - 20 : this.paneWidth(); }

    private String graphEmptyHint() {
        return switch (this.panel.name) {
            case "events" -> "mappet.gui.nodes.info.empty_event";
            case "dialogues" -> "mappet.gui.nodes.info.empty_dialogue";
            case "chains" -> "mappet.gui.nodes.info.empty_chain";
            default -> "";
        };
    }

    @Override protected void buildUI() {
        this.rows.clear();
        this.sidebarX = this.sidebar ? Math.max(this.width / 2, this.width - 200) : this.width;
        for (int i = 0; i < PANELS.size(); i++) {
            Panel option = PANELS.get(i);
            var atlas = switch (option.name) {
                case "scripts" -> DashboardIcon.METAMORPH_ATLAS;
                case "logs" -> DashboardIcon.MAPPET_ATLAS;
                default -> DashboardIcon.ATLAS;
            };
            this.addRenderableWidget(new DashboardIcon(0, i * Math.min(20, (this.height - 20) / (PANELS.size() - 1)),
                    atlas, option.u, option.v, Component.translatable(KEY + option.name), option.equals(this.panel),
                    b -> this.switchPanel(option)));
        }
        if (this.isSettings()) {
            this.settings.init();
        } else if (this.isLogs()) {
            this.logs.init();
        } else {
            this.buildContent();
        }
    }

    private void buildContent() {
        int bar = this.sidebarX - 20;
        this.icon(bar, 0, this.sidebar ? 48 : 32, 48, KEY + "keys.toggle_sidebar", this::toggleSidebar);
        if (this.sidebar) this.buildSidebar();
        if (!this.ready() || this.isBlockDirectory()) return;

        String run = switch (this.panel.name) {
            case "npcs" -> "mappet.dashboard.spawn";
            case "crafting", "quests", "events", "dialogues" -> KEY + this.panel.name + "_run";
            case "scripts" -> "mappet.dashboard.run";
            case "huds" -> "mappet.hud_editor.preview";
            default -> "";
        };
        if (!run.isEmpty()) this.icon(bar, 20, 48, 32, run, this::runSelected);
        if (this.isScript()) {
            this.icon(bar, 40, 16, 32, "mappet.gui.scripts.documentation.title", () -> {
                this.docs = !this.docs;
                this.rebuild();
            });
        }
        if (!this.raw && (!this.graphEmptyHint().isEmpty() || this.panel.name.equals("huds"))) {
            if (this.graph == null) this.createGraph();
            if (this.graph != null) this.graph.init(this.minecraft, this.graphWidth(), this.height);
            return;
        }
        if (this.isScript() || this.raw) {
            if (this.code == null) {
                this.code = new UICodeEditor();
                this.code.setText(this.draft);
                this.codeBaseline = this.code.getText();
            }
            int width = this.paneWidth();
            boolean showDocs = this.isScript() && this.docs && width >= 105;
            int docsWidth = showDocs ? Math.min(180, width / 2) : 0;
            this.code.bounds(25, 10, width - docsWidth - 10, this.height - 20);
            this.root.add(this.code);
            if (showDocs) {
                this.root.add(new UIDocsPanel(snippet -> this.code.insertText(snippet))
                        .bounds(25 + width - docsWidth - 5, 10, docsWidth, this.height - 20));
            }
        } else {
            if (this.form == null) this.createForm();
            if (this.form != null) {
                this.form.element.bounds(20, 0, this.paneWidth(), this.height);
                this.root.add(this.form.element);
            }
        }
    }

    private void buildSidebar() {
        int right = this.width - 10;
        if (this.isBlockDirectory()) {
            this.icon(right - 20, 5, 240, 0, "mappet.gui.logs.context.update", () -> this.send("list", "", ""));
        } else {
            this.icon(right - 80, 5, 64, 0, KEY + "modals.add", () ->
                    this.prompt("add", "", id -> this.requestSelection("new", id, "", id)));
            this.icon(right - 60, 5, 80, 0, KEY + "modals.dupe", () -> this.prompt("dupe", basename(this.selectedId) + "_copy", id -> {
                if (this.saveDraft()) this.requestSelection("create", id, this.draft, id);
            })).active = this.ready();
            this.icon(right - 40, 5, 80, 16, KEY + "modals.rename", () ->
                    this.prompt("rename", basename(this.selectedId), id -> this.requestSelection("rename", this.selectedId, id, id))).active = this.ready();
            this.icon(right - 20, 5, 96, 0, KEY + "modals.remove", this::confirmDelete).active = this.ready();
        }
        EditBox search = new DashboardEditBox(this.font, this.sidebarX + 10, 25, right - this.sidebarX - 10, 18,
                Component.translatable("mappet.gui.search"));
        search.setHint(Component.translatable("mappet.gui.search"));
        search.setValue(this.query);
        search.setResponder(value -> {
            this.query = value;
            this.scroll = 0;
            this.buildRows();
        });
        this.addRenderableWidget(search);
        if (!this.folder.isEmpty()) {
            this.icon(this.sidebarX + 8, 44, 32, 48, "mappet.dashboard.parent_folder",
                    () -> this.openFolder(this.folder.substring(0, this.folder.lastIndexOf('/', this.folder.length() - 2) + 1)));
        }
        this.buildRows();
    }

    private void buildRows() {
        this.rows.forEach(this::removeWidget);
        this.rows.clear();
        if (!this.sidebar || this.isSettings() || this.isLogs()) return;
        String filter = this.query.toLowerCase(Locale.ROOT);
        var children = new LinkedHashSet<String>();
        for (String id : this.entries) {
            if (!id.startsWith(this.folder) || id.equals(this.folder)) continue;
            if (filter.isEmpty()) {
                int separator = id.indexOf('/', this.folder.length());
                children.add(separator < 0 ? id : id.substring(0, separator + 1));
            } else if (id.toLowerCase(Locale.ROOT).contains(filter)) children.add(id);
        }
        List<String> visible = this.isBlockDirectory() ? List.copyOf(children) : children.stream().sorted(Comparator
                .comparing((String id) -> !id.endsWith("/")).thenComparing(String.CASE_INSENSITIVE_ORDER)).toList();
        int y = this.folder.isEmpty() ? 47 : 66;
        int available = Math.max(1, (this.height - y - 7) / 20);
        this.scroll = Math.clamp(this.scroll, 0, Math.max(0, visible.size() - available));
        for (int i = this.scroll; i < Math.min(this.scroll + available, visible.size()); i++) {
            String id = visible.get(i);
            boolean directory = id.endsWith("/");
            int width = this.width - this.sidebarX - 20;
            String name = filter.isEmpty() ? id.substring(this.folder.length()) : id;
            int u = directory ? 48 : this.panel.name.equals("chains") ? 192 : this.panel.u;
            int v = directory ? 16 : this.panel.name.equals("chains") ? 0 : this.panel.v;
            var button = DashboardIcon.file(this.sidebarX + 10, y + (i - this.scroll) * 20, width,
                    Component.literal(this.font.plainSubstrByWidth(name, width - 25)), u, v, id.equals(this.selectedId), b -> {
                        if (this.isBlockDirectory()) this.send("load", id, "");
                        else if (directory) this.openFolder(id);
                        else if (!this.selectedId.equals(id) || !this.pendingId.isEmpty()) this.select(id);
                    });
            button.setTooltip(Tooltip.create(Component.literal(id)));
            this.rows.add(this.addRenderableWidget(button));
        }
    }

    private void createGraph() {
        try {
            CompoundTag tag = NBTToJsonLike.parse(this.draft);
            switch (this.panel.name) {
                case "events" -> {
                    EventGraph data = new EventGraph();
                    data.deserializeNBT(tag);
                    this.graphSnapshot = data.serializeNBT();
                    this.graph = new EventGraphScreen(this, this.selectedId, data, edited -> this.recordGraph(edited.serializeNBT()));
                }
                case "dialogues" -> {
                    Dialogue data = new Dialogue();
                    data.deserializeNBT(tag);
                    this.graphSnapshot = data.serializeNBT();
                    this.graph = new DialogueGraphScreen(this, this.selectedId, data, edited -> this.recordGraph(edited.serializeNBT()));
                }
                case "chains" -> {
                    QuestChain data = new QuestChain();
                    data.deserializeNBT(tag);
                    this.graphSnapshot = data.serializeNBT();
                    this.graph = new QuestChainScreen(this, this.selectedId, data, edited -> this.recordGraph(edited.serializeNBT()));
                }
                case "huds" -> {
                    HudScene data = new HudScene();
                    data.deserializeNBT(tag);
                    this.graphSnapshot = data.serializeNBT();
                    this.graph = new HudSceneScreen(this, this.selectedId, data, edited -> this.recordGraph(edited.serializeNBT()));
                }
            }
        } catch (CommandSyntaxException exception) {
            this.error = Component.literal(exception.getMessage());
        }
    }

    private void createForm() {
        try {
            CompoundTag source = NBTToJsonLike.parse(this.draft);
            switch (this.panel.name) {
                case "quests" -> {
                    var editor = new UIQuestEditor();
                    editor.loadJson(this.draft);
                    this.form = new Form(editor, editor::toJson, source);
                }
                case "factions" -> {
                    var editor = new UIFactionEditor();
                    editor.loadJson(this.draft);
                    this.form = new Form(editor, editor::toJson, source);
                }
                case "crafting" -> {
                    var editor = new UICraftingEditor();
                    editor.loadJson(this.draft);
                    this.form = new Form(editor, editor::toJson, source);
                }
                case "npcs" -> {
                    var editor = new UINpcPresetEditor();
                    editor.loadJson(this.draft);
                    this.form = new Form(editor, editor::toJson, source);
                }
            }
        } catch (CommandSyntaxException exception) {
            this.error = Component.literal(exception.getMessage());
        }
    }

    private void recordGraph(CompoundTag updated) {
        if (!updated.equals(this.graphSnapshot)) {
            this.graphSnapshot = updated;
            this.draft = NBTToJsonLike.toJsonLike(updated);
        }
    }

    private void clearEditors() {
        this.graph = null;
        this.graphSnapshot = null;
        this.graphFocused = false;
        this.form = null;
        this.code = null;
        this.codeBaseline = "";
    }

    private boolean saveDraft() {
        if (!this.ready() || this.isBlockDirectory()) return true;
        this.uiContext.setFocused(null);
        if (this.graph != null) this.graph.commit();
        if (this.code != null) {
            String text = this.code.getText();
            this.draft = text.equals(this.codeBaseline) ? this.lastSaved : text;
        }
        try {
            if (this.form != null) this.draft = this.form.updated(this.draft);
            if (this.draft.equals(this.lastSaved)) return true;
            if (!this.isScript()) NBTToJsonLike.parse(this.draft);
        } catch (CommandSyntaxException exception) {
            this.error = Component.literal(exception.getMessage());
            return false;
        }
        this.error = Component.empty();
        this.send("save", this.selectedId, this.draft);
        this.lastSaved = this.draft;
        if (this.code != null) this.codeBaseline = this.code.getText();
        return true;
    }

    private void switchPanel(Panel next) {
        if (this.panel.equals(next) || !this.saveDraft()) return;
        this.panel = next;
        this.selectedId = this.pendingId = this.draft = this.lastSaved = this.query = this.folder = "";
        this.scroll = 0;
        this.raw = false;
        this.entries.clear();
        this.clearEditors();
        this.contentMenu.close();
        this.logs.closeMenu();
        this.rebuild();
        if (this.isSettings()) this.settings.reload();
        else if (this.isLogs()) this.logs.reload();
        else this.send("list", "", "");
    }

    private void select(String id) { this.requestSelection("load", id, "", id); }

    private void requestSelection(String action, String id, String content, String next) {
        if (!this.saveDraft()) return;
        this.pendingId = next;
        this.rebuild();
        this.send(action, id, content);
    }

    private void openFolder(String path) {
        this.folder = path;
        this.query = "";
        this.scroll = 0;
        this.rebuild();
    }

    private void toggleSidebar() { this.sidebar = !this.sidebar; this.rebuild(); }

    private static String basename(String id) { return id.substring(id.lastIndexOf('/') + 1); }

    private void prompt(String action, String initial, Consumer<String> callback) {
        String base = action.equals("add") ? this.folder : this.selectedId.substring(0, this.selectedId.lastIndexOf('/') + 1);
        this.minecraft.setScreen(new DashboardPrompt(this, Component.translatable(KEY + "modals." + action), initial,
                id -> !id.isBlank() && !id.endsWith("/") && !this.entries.contains(resolveId(base, id)),
                id -> callback.accept(resolveId(base, id))));
    }

    private static String resolveId(String directory, String id) { return id.contains("/") ? id : directory + id; }

    private void confirmDelete() {
        String id = this.selectedId;
        this.minecraft.setScreen(new DashboardConfirm(confirmed -> {
            if (confirmed) {
                this.send("delete", id, "");
                this.selectedId = this.pendingId = this.draft = this.lastSaved = "";
                this.clearEditors();
            }
            this.minecraft.setScreen(this);
        }, Component.translatable(KEY + "modals.remove"), Component.literal(id)));
    }

    private void runSelected() {
        if (!this.ready() || !this.saveDraft()) return;
        this.send("exec", this.selectedId, "");
        if (List.of("dialogues", "crafting", "huds").contains(this.panel.name)) super.onClose();
    }

    private void send(String action, String id, String content) {
        PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.panel.name, action, id, content));
    }

    public void receiveContentList(String tab, List<String> list) {
        if (!tab.equals(this.panel.name)) return;
        this.entries.clear();
        this.entries.addAll(list);
        this.buildRows();
    }

    public void receiveContentData(String tab, String id, String content) {
        if (tab.equals("states") || tab.equals("settings")) {
            this.settings.receive(tab, id, content);
        } else if (tab.equals(this.panel.name) && id.equals(this.pendingId)) {
            this.selectedId = id;
            this.pendingId = "";
            this.clearEditors();
            this.draft = this.lastSaved = content;
            this.error = Component.empty();
            this.rebuild();
        }
    }

    public void receiveMapLog(CompoundTag tag) { if (this.isLogs()) this.logs.receive(tag); }

    DashboardIcon icon(int x, int y, int u, int v, String key, Runnable action) {
        return this.addRenderableWidget(new DashboardIcon(x, y, DashboardIcon.ATLAS, u, v,
                Component.translatable(key), false, b -> action.run()));
    }

    <T extends AbstractWidget> T widget(T widget) { return this.addRenderableWidget(widget); }
    void rebuild() { this.rebuildWidgets(); }

    private boolean overGraph(double x) { return this.graph != null && x >= 20 && x < 20 + this.graphWidth(); }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (this.contentMenu.click(x, y, button)) return true;
        if (this.graph != null && (this.overGraph(x) || this.graph.hasMenu())
                && this.graph.mouseClicked(x - 20, y, button)) {
            this.setFocused(null);
            this.graphFocused = true;
            return true;
        }
        this.graphFocused = false;
        if (this.isLogs() && this.logs.click(x, y, button)) return true;
        if (button == 1 && this.sidebar && x >= this.sidebarX + 10 && y >= 45
                && !this.isSettings() && !this.isLogs() && !this.isBlockDirectory() && !this.isScript()
                && this.openContentMenu((int) x, (int) y)) return true;
        return super.mouseClicked(x, y, button);
    }

    private boolean openContentMenu(int x, int y) {
        var actions = new ArrayList<DashboardContextMenu.Action>();
        if (this.ready()) {
            actions.add(new DashboardContextMenu.Action(192, 0, KEY + "context.copy", () -> {
                if (!this.saveDraft()) return;
                try {
                    CompoundTag tag = NBTToJsonLike.parse(this.draft);
                    tag.putString("_ContentType", this.panel.name);
                    this.minecraft.keyboardHandler.setClipboard(tag.toString());
                } catch (CommandSyntaxException exception) {
                    this.error = Component.literal(exception.getMessage());
                }
            }));
            actions.add(new DashboardContextMenu.Action(80, 16, this.raw ? "mappet.dashboard.visual_mode" : "mappet.dashboard.raw_mode", () -> {
                if (!this.saveDraft()) return;
                this.raw = !this.raw;
                this.clearEditors();
                this.rebuild();
            }));
        }
        try {
            CompoundTag tag = NBTToJsonLike.parse(this.minecraft.keyboardHandler.getClipboard());
            if (tag.getString("_ContentType").equals(this.panel.name)) {
                tag.remove("_ContentType");
                actions.add(new DashboardContextMenu.Action(208, 0, KEY + "context.paste", () ->
                        this.prompt("add", "", id -> this.requestSelection("create", id, NBTToJsonLike.toJsonLike(tag), id))));
            }
        } catch (CommandSyntaxException ignored) {
            // Clipboard does not contain Mappet content.
        }
        if (actions.isEmpty()) return false;
        this.contentMenu.open(this.font, x, y, this.width, this.height, actions);
        return true;
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return this.graph != null && this.graphFocused && this.graph.mouseDragged(x - 20, y, button, dx, dy)
                || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        return this.graph != null && this.graphFocused && this.graph.mouseReleased(x - 20, y, button)
                || super.mouseReleased(x, y, button);
    }

    @Override public boolean charTyped(char character, int modifiers) {
        return this.graph != null && this.graphFocused && this.graph.charTyped(character, modifiers)
                || super.charTyped(character, modifiers);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (this.overGraph(x) && this.graph.mouseScrolled(x - 20, y, horizontal, vertical)) return true;
        if (this.isSettings() && this.settings.scroll(x, y, vertical)) return true;
        if (this.isLogs() && this.logs.scroll(x, y, vertical)) return true;
        if (!this.isSettings() && !this.isLogs() && this.sidebar && x >= this.sidebarX && y >= 47 && vertical != 0) {
            this.scroll += vertical > 0 ? -1 : 1;
            this.buildRows();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (this.contentMenu.isOpen()) { this.contentMenu.close(); return true; }
            if (this.isLogs() && this.logs.closeMenu()) return true;
            if (!this.pendingId.isEmpty()) {
                this.pendingId = "";
                this.rebuild();
                return true;
            }
        }
        if (this.graph != null && this.graphFocused && this.graph.keyPressed(key, scanCode, modifiers)) return true;
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            this.switchPanel(PANELS.get(key - GLFW.GLFW_KEY_KP_0));
            return true;
        }
        if (!this.isSettings() && !this.isLogs() && key == GLFW.GLFW_KEY_N && this.getFocused() == null
                && this.uiContext.focused == null && (this.graph == null || !this.graph.textFocused())) {
            this.toggleSidebar();
            return true;
        }
        if (this.isScript() && key == GLFW.GLFW_KEY_F6) {
            this.runSelected();
            return true;
        }
        if (key == GLFW.GLFW_KEY_S && hasControlDown()) return this.saveDraft();
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override protected void renderBackdrop(GuiGraphics graphics) {
        if (this.graph instanceof HudSceneScreen hud) hud.preview(graphics);
        graphics.fillGradient(20, 0, this.width, this.height / 8, 0x44000000, 0);
        graphics.fillGradient(20, this.height - this.height / 8, this.width, this.height, 0, 0x44000000);
        graphics.fill(0, 0, 20, this.height, 0xFF111111);
        if (this.isSettings()) { this.settings.render(graphics); return; }
        if (this.isLogs()) { this.logs.render(graphics); return; }
        if (!this.isBlockDirectory()) graphics.fill(this.sidebarX - 20, 0, this.sidebarX, this.height, 0x77000000);
        if (this.sidebar) {
            graphics.fill(this.sidebarX, 0, this.width, this.height, this.isBlockDirectory() ? 0xDD000000 : 0xAA000000);
            graphics.drawString(this.font, Component.translatable(KEY + this.panel.name), this.sidebarX + 10, 10, 0xFFFFFF);
            if (!this.folder.isEmpty()) graphics.drawString(this.font, this.font.plainSubstrByWidth(this.folder,
                    this.width - this.sidebarX - 38), this.sidebarX + 32, 50, 0xFFFFFF);
        }
    }

    @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {}

    @Override public void render(GuiGraphics graphics, int x, int y, float tick) {
        super.render(graphics, x, y, tick);
        if (this.graph != null && this.ready()) {
            graphics.pose().pushPose();
            graphics.pose().translate(20, 0, 0);
            this.graph.render(graphics, x - 20, y, tick);
            graphics.pose().popPose();
        } else if (this.isBlockDirectory() || !this.graphEmptyHint().isEmpty() && !this.ready()) {
            String hint = this.isBlockDirectory() ? this.panel.name.equals("regions") ? "mappet.gui.region.info.empty"
                    : "mappet.gui.conditionModel.info.empty" : this.graphEmptyHint();
            this.drawEmpty(graphics, hint);
        }
        this.contentMenu.render(graphics, this.font, x, y);
        if (this.isLogs()) this.logs.renderMenu(graphics, x, y);
        if (!this.error.getString().isEmpty()) {
            graphics.fill(20, this.height - 14, this.sidebarX - 20, this.height, 0xDD330000);
            graphics.drawString(this.font, this.font.plainSubstrByWidth(this.error.getString(), this.paneWidth() - 8),
                    25, this.height - 12, 0xFFAAAA);
        }
    }

    private void drawEmpty(GuiGraphics graphics, String key) {
        var lines = this.font.split(Component.translatable(key), Math.max(48, this.paneWidth() / 2));
        int y = (this.height - lines.size() * 12) / 2;
        for (var line : lines) {
            graphics.drawCenteredString(this.font, line, 20 + this.paneWidth() / 2, y, 0xFFFFFF);
            y += 12;
        }
    }

    @Override public void onClose() { if (this.saveDraft()) super.onClose(); }

    private record Panel(String name, int u, int v) {}

    private static final class Form {
        private final UIElement element;
        private final Supplier<String> serialize;
        private final CompoundTag source;
        private CompoundTag baseline;

        Form(UIElement element, Supplier<String> serialize, CompoundTag source) throws CommandSyntaxException {
            this.element = element;
            this.serialize = serialize;
            this.source = source;
            this.baseline = NBTToJsonLike.parse(serialize.get());
        }

        String updated(String draft) throws CommandSyntaxException {
            CompoundTag next = NBTToJsonLike.parse(this.serialize.get());
            if (next.equals(this.baseline)) return draft;
            DashboardDocument.merge(this.source, this.baseline, next);
            this.baseline = next;
            return NBTToJsonLike.toJsonLike(this.source);
        }
    }
}
