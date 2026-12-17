package mchorse.mappet.client.gui;

import mchorse.mappet.api.utils.GraphNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.UUID;
import java.util.function.Consumer;

abstract class GraphEditorScreen<N extends GraphNode, T> extends DashboardEditor {
    protected static final String KEY = "mappet.event_graph.";
    protected int top;
    private static final int NODE_WIDTH = 120;
    private static final int NODE_HEIGHT = 70;
    private final Map<String, N> nodes;
    private final Supplier<String> entry;
    private final Consumer<String> setEntry;
    private final Runnable save;
    private final List<T> types;
    private final DashboardContextMenu menu = new DashboardContextMenu();
    private final List<Label> labels = new ArrayList<>();
    private N selected;
    private N connecting;
    private N dragging;
    private double panX = 12;
    private double panY = 12;
    private double zoom = 1;
    private double grabX;
    private double grabY;
    private boolean panning;
    private boolean positioned;

    GraphEditorScreen(Screen parent, Component title, Map<String, N> nodes, Supplier<String> entry,
                      Consumer<String> setEntry, List<T> types, Runnable save) {
        super(parent, title);
        this.nodes = nodes;
        this.entry = entry;
        this.setEntry = setEntry;
        this.types = types;
        this.save = save;
    }

    protected abstract N createNode(T type);
    protected abstract Component typeLabel(T type);
    protected abstract T nodeType(N node);
    protected abstract void initNodeInspector(N node, int left, int width);
    protected void initGraphInspector(int left, int width) {}
    protected boolean usesEntry() { return true; }
    protected int inspectorHeight(N node) { return 185; }
    @Override void commit() { this.save.run(); }
    @Override boolean hasMenu() { return this.menu.isOpen(); }

    protected void label(Component text, int x, int y, int width) {
        this.labels.add(new Label(text, x, y, width));
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.top = this.selected == null ? 0 : Math.max(0, this.height - this.inspectorHeight(this.selected));
        int inspector = Math.min(220, this.width);
        if (!this.positioned) {
            this.positioned = true;
            if (!this.nodes.isEmpty()) this.centerOnEntry();
        }
        int left = 6;
        int width = inspector - 12;

        if (this.selected == null) {
            this.initGraphInspector(left, width);
            return;
        }
        N node = this.selected;
        this.labels.add(new Label(Component.translatable("mappet.gui.nodes.node.title"), left, this.top + 7, width));
        this.field(left, this.top + 20, width, Component.translatable("mappet.gui.nodes.node.title"), node.title,
                value -> node.title = value);

        this.initNodeInspector(node, left, width);

    }

    protected final EditBox field(int x, int y, int width, Component label, String value, Consumer<String> responder) {
        EditBox field = new DashboardEditBox(this.font, x, y, width, 18, label);
        field.setMaxLength(12000);
        field.setValue(value);
        field.setResponder(responder);
        this.addRenderableWidget(field);
        if (y == this.top + 20) field.setHint(label);
        else this.labels.add(new Label(label, x, y - 10, width));
        return field;
    }

    protected final void refresh() {
        this.setFocused(null);
        this.clearWidgets();
        this.init();
    }

    private void addNode(T type, int x, int y) {
        N node = this.createNode(type);
        node.id = UUID.randomUUID().toString();
        node.x = x;
        node.y = y;
        this.nodes.put(node.id, node);
        if (this.usesEntry() && this.nodes.size() == 1) this.setEntry.accept(node.id);
        this.select(node);
    }

    private void removeSelected() {
        if (this.selected == null) return;
        String id = this.selected.id;
        this.nodes.remove(id);
        this.nodes.values().forEach(node -> node.children.removeIf(id::equals));
        if (id.equals(this.entry.get())) this.setEntry.accept("");
        if (this.connecting == this.selected) this.connecting = null;
        this.select(null);
    }

    private void select(N node) {
        this.selected = node;
        this.refresh();
    }

    protected Component defaultNodeLabel(N node) {
        return this.typeLabel(this.nodeType(node));
    }

    private void centerOnEntry() {
        N node = this.nodes.get(this.entry.get());
        if (node == null && !this.nodes.isEmpty()) node = this.nodes.values().iterator().next();
        this.zoom = 1;
        this.panX = node == null ? 12 : this.width / 2.0 - node.x;
        this.panY = node == null ? 12 : this.height / 2.0 - node.y;
    }

    private double worldX(double x) { return (x - this.panX) / this.zoom; }
    private double worldY(double y) { return (y - this.panY) / this.zoom; }
    private int screenX(double x) { return (int) Math.round(this.panX + x * this.zoom); }
    private int screenY(double y) { return (int) Math.round(this.panY + y * this.zoom); }
    private boolean inCanvas(double x, double y) {
        return x >= 0 && x < this.width && y >= 0 && y < this.height
                && !(this.selected != null && x < Math.min(220, this.width) && y >= this.top);
    }

    private N hit(double x, double y, boolean port) {
        for (N node : new ArrayList<>(this.nodes.values()).reversed()) {
            double localX = this.worldX(x) - node.x;
            double localY = this.worldY(y) - node.y;
            if (port ? Math.abs(localX) <= 7 && Math.abs(localY - NODE_HEIGHT / 2 - 7) <= 6
                    : Math.abs(localX) <= NODE_WIDTH / 2 && Math.abs(localY) <= NODE_HEIGHT / 2) return node;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (this.menu.click(x, y, button)) return true;
        if (super.mouseClicked(x, y, button)) return true;
        if (!this.inCanvas(x, y)) return false;
        N node = this.hit(x, y, false);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (this.connecting != null) {
                this.connecting = null;
            } else {
                if (node != null && node != this.selected) this.select(node);
                this.openContext((int) x, (int) y);
            }
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            this.panning = true;
            return true;
        }
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return false;
        if (this.connecting != null) {
            if (node != null && node != this.connecting && !this.connecting.children.contains(node.id)) {
                this.connecting.children.add(node.id);
                this.select(this.connecting);
            }
            this.connecting = null;
            return true;
        }
        N output = this.hit(x, y, true);
        if (output != null) {
            this.connecting = output;
            this.select(output);
        } else if (node == null) {
            this.select(null);
            this.panning = true;
        } else {
            this.select(node);
            this.dragging = node;
            this.grabX = this.worldX(x) - node.x;
            this.grabY = this.worldY(y) - node.y;
        }
        return true;
    }

    private void openContext(int x, int y) {
        int worldX = (int) this.worldX(x);
        int worldY = (int) this.worldY(y);
        var actions = new ArrayList<DashboardContextMenu.Action>();
        actions.add(new DashboardContextMenu.Action(64, 0, "mappet.gui.nodes.context.add", () ->
                this.menu.open(this.font, x, y, this.width, this.height, this.types.stream()
                        .map(type -> new DashboardContextMenu.Action(64, 0,
                                Component.translatable("mappet.gui.nodes.context.add_node", this.typeLabel(type)), this.color(type),
                                () -> this.addNode(type, worldX, worldY))).toList())));
        if (this.selected != null) {
            if (this.usesEntry()) actions.add(new DashboardContextMenu.Action(0, 16, "mappet.gui.nodes.context.main",
                    () -> this.setEntry.accept(this.selected.id)));
            if (!this.selected.children.isEmpty()) {
                actions.add(new DashboardContextMenu.Action(112, 16, "mappet.gui.nodes.context.sort", this::sortConnections));
                actions.add(new DashboardContextMenu.Action(128, 32, "mappet.gui.nodes.context.untie", () -> {
                    this.selected.children.clear();
                    this.refresh();
                }));
            }
            actions.add(new DashboardContextMenu.Action(96, 0, "mappet.gui.nodes.context.remove", this::removeSelected));
        }
        this.menu.open(this.font, x, y, this.width, this.height, actions);
    }

    private void sortConnections() {
        this.selected.children.sort(Comparator.comparingInt(id -> {
            N node = this.nodes.get(id);
            return node == null ? Integer.MAX_VALUE : node.x;
        }));
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (this.dragging != null) {
            this.dragging.x = (int) Math.round(this.worldX(x) - this.grabX);
            this.dragging.y = (int) Math.round(this.worldY(y) - this.grabY);
            return true;
        }
        if (this.panning) {
            this.panX += dx;
            this.panY += dy;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.connecting != null && this.inCanvas(x, y)) {
            double worldX = this.worldX(x);
            double worldY = this.worldY(y);
            for (N target : this.nodes.values()) {
                if (Math.abs(worldX - target.x) > 7 || Math.abs(worldY - target.y + NODE_HEIGHT / 2 + 7) > 6) continue;
                if (target != this.connecting && !target.id.equals(this.entry.get()) && !this.connecting.children.contains(target.id)) {
                    this.connecting.children.add(target.id);
                    this.connecting = null;
                    this.refresh();
                    return true;
                }
            }
        }
        if (this.panning || this.dragging != null) {
            this.panning = false;
            this.dragging = null;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!this.inCanvas(x, y)) return super.mouseScrolled(x, y, horizontal, vertical);
        double worldX = this.worldX(x);
        double worldY = this.worldY(y);
        this.zoom = Math.clamp(this.zoom * Math.pow(1.15, vertical), 0.45, 2.25);
        this.panX = x - worldX * this.zoom;
        this.panY = y - worldY * this.zoom;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE && this.menu.isOpen()) {
            this.menu.close();
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME && !(this.getFocused() instanceof EditBox)) {
            this.centerOnEntry();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && this.connecting != null) {
            this.connecting = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE && !(this.getFocused() instanceof EditBox) && this.selected != null) {
            this.removeSelected();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) return false;
        if (!(this.getFocused() instanceof EditBox) && key == GLFW.GLFW_KEY_M && this.selected != null && this.usesEntry()) {
            this.setEntry.accept(this.selected.id);
            return true;
        }
        if (!(this.getFocused() instanceof EditBox) && key == GLFW.GLFW_KEY_C && this.selected != null && !Screen.hasControlDown()) {
            this.sortConnections();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.enableScissor(0, 0, this.width, this.height);
        for (N from : this.nodes.values()) {
            for (int i = 0; i < from.children.size(); i++) {
                N to = this.nodes.get(from.children.get(i));
                if (to == null) continue;
                int color = from == this.selected ? 0xFFFFFFFF : 0xAA0088FF;
                int targetX = this.screenX(to.x);
                int targetY = this.screenY(to.y - NODE_HEIGHT / 2 - 7);
                this.wire(graphics, this.screenX(from.x), this.screenY(from.y + NODE_HEIGHT / 2 + 7),
                        targetX, targetY, color);
                if (from == this.selected && from.children.size() > 1) {
                    String order = Integer.toString(i + 1);
                    graphics.drawString(this.font, order, targetX - this.font.width(order) - 6, targetY - 10, color);
                }
            }
        }
        if (this.connecting != null) {
            this.line(graphics, this.screenX(this.connecting.x),
                    this.screenY(this.connecting.y + NODE_HEIGHT / 2 + 7), mouseX, mouseY, 0xAA0088FF);
        }
        for (N node : this.nodes.values()) this.drawNode(graphics, node);
        graphics.disableScissor();

        if (this.nodes.isEmpty()) {
            Component empty = Component.translatable("mappet.gui.nodes.info.empty_nodes");
            var lines = this.font.split(empty, Math.max(40, this.width / 2));
            int y = (this.height - lines.size() * 12) / 2;
            for (var line : lines) {
                graphics.drawCenteredString(this.font, line, this.width / 2, y, 0xFFFFFF);
                y += 12;
            }
        }
        if (this.selected != null) {
            int width = Math.min(220, this.width);
            graphics.fillGradient(0, this.top, width, this.height - 40, 0, 0x80000000);
            graphics.fill(0, this.height - 40, width, this.height, 0x80000000);
        }
        for (Label label : this.labels) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(label.text.getString(), label.width),
                    label.x, label.y, 0xFFFFFF);
        }
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float tick) {
        super.render(graphics, x, y, tick);
        this.menu.render(graphics, this.font, x, y);
    }

    private void wire(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        if (y2 >= y1) {
            this.line(graphics, x1, y1, x2, y2, color);
            return;
        }
        int mid = x1 + (x2 - x1) / 2;
        graphics.hLine(x1, mid, y1, color);
        graphics.vLine(mid, Math.min(y1, y2), Math.max(y1, y2), color);
        graphics.hLine(mid, x2, y2, color);
    }

    private void line(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x1, y1, 0);
        pose.mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(y2 - y1, x2 - x1)));
        graphics.fill(0, 0, (int) Math.round(Math.hypot(x2 - x1, y2 - y1)), 1, color);
        pose.popPose();
    }

    private int color(T type) {
        return switch (type.toString().toUpperCase(java.util.Locale.ROOT)) {
            case "COMMAND" -> 0x942AFF;
            case "CONDITION" -> 0xFF1493;
            case "SWITCH" -> 0xB3FF00;
            case "TIMER" -> 0x0088FF;
            case "COMMENT" -> 0xF1FA8C;
            case "CANCEL" -> 0xEEEEEE;
            case "REPLY" -> 0x00A0FF;
            case "CRAFTING" -> 0xFF6600;
            case "QUEST", "QUEST_CHAIN" -> 0xFFAA00;
            case "TRUE" -> 0xFFAA00;
            default -> 0xFF0033;
        };
    }

    private void drawNode(GuiGraphics graphics, N node) {
        int x = this.screenX(node.x - NODE_WIDTH / 2);
        int y = this.screenY(node.y - NODE_HEIGHT / 2);
        int right = this.screenX(node.x + NODE_WIDTH / 2);
        int bottom = this.screenY(node.y + NODE_HEIGHT / 2);
        boolean entry = node.id.equals(this.entry.get());
        int center = this.screenX(node.x);
        if (node == this.selected) {
            graphics.fill(x - 2, y - 2, right + 2, bottom + 2, 0x770088FF);
        }
        graphics.fill(x + 1, y, right - 1, bottom, 0xFF000000);
        graphics.fill(x, y + 1, right, bottom - 1, 0xFF000000);
        graphics.renderOutline(x + 3, y + 3, right - x - 6, bottom - y - 6,
                0xAA000000 | this.color(this.nodeType(node)));
        if (right - x > 25) {
            int outlet = this.screenY(node.y + NODE_HEIGHT / 2 + 7);
            graphics.renderOutline(center - 4, outlet - 4, 8, 8, 0xFF999999);
            if (!entry) {
                int inlet = this.screenY(node.y - NODE_HEIGHT / 2 - 7);
                graphics.renderOutline(center - 4, inlet - 4, 8, 8, 0xFF999999);
            }
        }
        if (entry && this.usesEntry()) graphics.blit(DashboardIcon.ATLAS, center - 8, y - 20, 0, 16, 16, 16);
        if (!node.title.isEmpty() && right - x > 40) {
            String label = this.font.plainSubstrByWidth(node.title, right - x - 14);
            graphics.drawCenteredString(this.font, label, center, this.screenY(node.y) - 4, 0xFFFFFF);
        }
    }

    private record Label(Component text, int x, int y, int width) {}
}
