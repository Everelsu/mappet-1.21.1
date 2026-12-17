package mchorse.mappet.client.gui.editors;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UIContextMenu;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive visual Node Graph Editor for Mappet Dialogues and Events.
 * Supports panning, dragging nodes, connecting/disconnecting edges, right-click context menu,
 * and an inline inspector bar for the selected node.
 */
public class UINodeGraphEditor extends UIElement {
    private static final int NODE_W = 128;
    private static final int NODE_H = 44;
    private static final int INSPECTOR_H = 54;

    private final boolean isDialogue;
    private CompoundTag rootTag = new CompoundTag();
    private String entryId = "start";
    private final Map<String, VisualNode> nodes = new LinkedHashMap<>();

    private int panX = 24;
    private int panY = 24;
    private boolean panning = false;
    private double lastMouseX;
    private double lastMouseY;

    private VisualNode selected;
    private VisualNode draggingNode;
    private VisualNode connectingFrom;

    private UITextbox textInput;
    private UITextbox extraInput;

    public UINodeGraphEditor(boolean isDialogue) {
        this.isDialogue = isDialogue;
        this.rebuildInspector();
    }

    public void loadJson(String json) {
        this.nodes.clear();
        this.selected = null;
        this.connectingFrom = null;
        try {
            this.rootTag = NBTToJsonLike.parse(json);
        } catch (Exception e) {
            this.rootTag = new CompoundTag();
        }
        this.entryId = this.rootTag.contains("Entry") ? this.rootTag.getString("Entry") : "start";
        ListTag list = this.rootTag.getList("Nodes", Tag.TAG_COMPOUND);
        int autoIdx = 0;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i).copy();
            String id = t.getString("Id");
            if (id.isEmpty()) id = "node_" + (i + 1);
            int x = t.contains("X") ? t.getInt("X") : (20 + (autoIdx % 3) * 155);
            int y = t.contains("Y") ? t.getInt("Y") : (20 + (autoIdx / 3) * 74);
            autoIdx++;
            this.nodes.put(id, new VisualNode(id, x, y, t));
        }
        if (this.nodes.isEmpty()) {
            this.addNewNode(this.isDialogue ? "REACTION" : "TRIGGER", 40, 40, "start");
        }
        this.selected = this.nodes.getOrDefault(this.entryId, this.nodes.values().iterator().next());
        this.syncInspectorFromSelected();
    }

    public String toJson() {
        this.rootTag.putString("Entry", this.entryId);
        ListTag list = new ListTag();
        for (VisualNode n : this.nodes.values()) {
            n.tag.putString("Id", n.id);
            n.tag.putInt("X", n.x);
            n.tag.putInt("Y", n.y);
            list.add(n.tag.copy());
        }
        this.rootTag.put("Nodes", list);
        return NBTToJsonLike.toJsonLike(this.rootTag);
    }

    private void rebuildInspector() {
        this.clearChildren();
        this.textInput = new UITextbox("", val -> {
            if (this.selected == null) return;
            if (this.isDialogue) {
                CompoundTag msg = this.selected.tag.getCompound("Message");
                msg.putString("Text", val);
                this.selected.tag.put("Message", msg);
            } else {
                String type = this.selected.tag.getString("Type");
                if ("CONDITION".equals(type)) {
                    CompoundTag cond = this.selected.tag.getCompound("Condition");
                    cond.putString("Mode", "EXPRESSION");
                    cond.putString("Expression", val);
                    this.selected.tag.put("Condition", cond);
                } else {
                    this.selected.tag.putString("Command", val);
                }
            }
        }).placeholder(this.isDialogue ? "Dialogue text..." : "Command or Expression...");

        this.extraInput = new UITextbox("", val -> {
            if (this.selected == null) return;
            if (this.isDialogue) {
                this.selected.tag.putString("Marker", val);
            }
        }).placeholder(this.isDialogue ? "Marker (optional)" : "Node info");

        this.add(this.textInput);
        this.add(this.extraInput);
        this.add(new UIButton("+ Node", b -> {
            String type = this.isDialogue ? "REACTION" : "COMMAND";
            this.addNewNode(type, 40 - this.panX + (this.nodes.size() * 24) % 240, 40 - this.panY + (this.nodes.size() * 18) % 160, null);
        }).color(UITheme.POSITIVE));
    }

    private void layoutInspector() {
        int iy = this.area.ey() - INSPECTOR_H + 22;
        int w = Math.max(80, this.area.w - 180);
        this.textInput.bounds(this.area.x + 8, iy, w, 18);
        this.extraInput.bounds(this.area.x + 12 + w, iy, 96, 18);
        if (this.children.size() >= 3) {
            this.children.get(2).bounds(this.area.ex() - 64, iy, 56, 18);
        }
    }

    private void syncInspectorFromSelected() {
        if (this.selected == null) {
            this.textInput.setText("");
            this.extraInput.setText("");
            return;
        }
        if (this.isDialogue) {
            this.textInput.setText(this.selected.tag.getCompound("Message").getString("Text"));
            this.extraInput.setText(this.selected.tag.getString("Marker"));
        } else {
            String type = this.selected.tag.getString("Type");
            if ("CONDITION".equals(type)) {
                this.textInput.setText(this.selected.tag.getCompound("Condition").getString("Expression"));
            } else {
                this.textInput.setText(this.selected.tag.getString("Command"));
            }
            this.extraInput.setText(type);
        }
    }

    private VisualNode addNewNode(String type, int x, int y, String forcedId) {
        String id = forcedId;
        if (id == null) {
            int n = this.nodes.size() + 1;
            while (this.nodes.containsKey("node_" + n)) n++;
            id = "node_" + n;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id);
        tag.putString("Type", type);
        tag.putInt("X", x);
        tag.putInt("Y", y);
        tag.put("Children", new ListTag());
        if (this.isDialogue) {
            CompoundTag msg = new CompoundTag();
            msg.putString("Text", "REPLY".equals(type) ? "Reply option" : "Hello!");
            msg.putInt("Color", 0xffffff);
            tag.put("Message", msg);
        }
        VisualNode node = new VisualNode(id, x, y, tag);
        this.nodes.put(id, node);
        this.selected = node;
        this.syncInspectorFromSelected();
        return node;
    }

    private void toggleConnection(VisualNode from, VisualNode to) {
        if (from == null || to == null || from == to) return;
        ListTag list = from.tag.getList("Children", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(to.id)) {
                list.remove(i);
                from.tag.put("Children", list);
                return;
            }
        }
        list.add(StringTag.valueOf(to.id));
        from.tag.put("Children", list);
    }

    private VisualNode hitNode(double mx, double my) {
        List<VisualNode> list = new ArrayList<>(this.nodes.values());
        for (int i = list.size() - 1; i >= 0; i--) {
            VisualNode n = list.get(i);
            int sx = this.area.x + this.panX + n.x;
            int sy = this.area.y + this.panY + n.y;
            if (mx >= sx && mx < sx + NODE_W && my >= sy && my < sy + NODE_H) {
                return n;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(UIContext ctx, double mx, double my, int button) {
        if (!this.isEnabled() || !this.area.isInside(mx, my)) return false;
        this.layoutInspector();
        if (my >= this.area.ey() - INSPECTOR_H) {
            return super.mouseClicked(ctx, mx, my, button);
        }

        VisualNode hit = this.hitNode(mx, my);
        if (button == 0) {
            if (hit != null) {
                if (this.connectingFrom != null) {
                    this.toggleConnection(this.connectingFrom, hit);
                    this.connectingFrom = null;
                    return true;
                }
                this.selected = hit;
                this.draggingNode = hit;
                this.lastMouseX = mx;
                this.lastMouseY = my;
                this.syncInspectorFromSelected();
                return true;
            } else {
                this.connectingFrom = null;
                this.panning = true;
                this.lastMouseX = mx;
                this.lastMouseY = my;
                return true;
            }
        } else if (button == 1) {
            UIContextMenu menu = new UIContextMenu();
            if (hit != null) {
                this.selected = hit;
                this.syncInspectorFromSelected();
                menu.action("Connect / Unlink...", UITheme.ACCENT_BRIGHT, () -> this.connectingFrom = hit);
                menu.action("Set as Entry", UITheme.WARNING, () -> this.entryId = hit.id);
                menu.action("Delete Node", UITheme.NEGATIVE, () -> {
                    this.nodes.remove(hit.id);
                    for (VisualNode other : this.nodes.values()) {
                        ListTag ch = other.tag.getList("Children", Tag.TAG_STRING);
                        for (int i = ch.size() - 1; i >= 0; i--) {
                            if (ch.getString(i).equals(hit.id)) ch.remove(i);
                        }
                    }
                    if (this.selected == hit) this.selected = null;
                    this.syncInspectorFromSelected();
                });
            } else {
                int gx = (int) (mx - this.area.x - this.panX);
                int gy = (int) (my - this.area.y - this.panY);
                if (this.isDialogue) {
                    menu.action("+ Reaction", UITheme.POSITIVE, () -> this.addNewNode("REACTION", gx, gy, null));
                    menu.action("+ Reply", UITheme.ACCENT_BRIGHT, () -> this.addNewNode("REPLY", gx, gy, null));
                    menu.action("+ Trigger", UITheme.WARNING, () -> this.addNewNode("TRIGGER", gx, gy, null));
                } else {
                    menu.action("+ Command", 0xFFFF4488, () -> this.addNewNode("COMMAND", gx, gy, null));
                    menu.action("+ Trigger", UITheme.WARNING, () -> this.addNewNode("TRIGGER", gx, gy, null));
                    menu.action("+ Condition", 0xFFAA55FF, () -> this.addNewNode("CONDITION", gx, gy, null));
                    menu.action("+ Cancel", UITheme.NEGATIVE, () -> this.addNewNode("CANCEL", gx, gy, null));
                }
            }
            ctx.openContextMenu(menu, (int) mx, (int) my);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(UIContext ctx, double mx, double my, int button, double dx, double dy) {
        if (this.draggingNode != null) {
            this.draggingNode.x += (int) (mx - this.lastMouseX);
            this.draggingNode.y += (int) (my - this.lastMouseY);
            this.lastMouseX = mx;
            this.lastMouseY = my;
            return true;
        }
        if (this.panning) {
            this.panX += (int) (mx - this.lastMouseX);
            this.panY += (int) (my - this.lastMouseY);
            this.lastMouseX = mx;
            this.lastMouseY = my;
            return true;
        }
        return super.mouseDragged(ctx, mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(UIContext ctx, double mx, double my, int button) {
        this.draggingNode = null;
        this.panning = false;
        return super.mouseReleased(ctx, mx, my, button);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutInspector();
        int canvasH = this.area.h - INSPECTOR_H;
        ctx.box(this.area.x, this.area.y, this.area.w, canvasH, UITheme.BG_INPUT);
        ctx.outline(this.area.x, this.area.y, this.area.w, canvasH, UITheme.BORDER);

        ctx.graphics.enableScissor(this.area.x + 1, this.area.y + 1, this.area.ex() - 1, this.area.y + canvasH - 1);

        // Subtle grid
        int step = 24;
        int gx0 = this.area.x + (this.panX % step);
        int gy0 = this.area.y + (this.panY % step);
        for (int x = gx0; x < this.area.ex(); x += step) {
            ctx.box(x, this.area.y, 1, canvasH, 0x18FFFFFF);
        }
        for (int y = gy0; y < this.area.y + canvasH; y += step) {
            ctx.box(this.area.x, y, this.area.w, 1, 0x18FFFFFF);
        }

        // Edges
        for (VisualNode from : this.nodes.values()) {
            ListTag ch = from.tag.getList("Children", Tag.TAG_STRING);
            int x1 = this.area.x + this.panX + from.x + NODE_W;
            int y1 = this.area.y + this.panY + from.y + NODE_H / 2;
            for (int i = 0; i < ch.size(); i++) {
                VisualNode to = this.nodes.get(ch.getString(i));
                if (to == null) continue;
                int x2 = this.area.x + this.panX + to.x;
                int y2 = this.area.y + this.panY + to.y + NODE_H / 2;
                this.drawEdge(ctx, x1, y1, x2, y2, UITheme.ACCENT);
            }
        }

        if (this.connectingFrom != null) {
            int x1 = this.area.x + this.panX + this.connectingFrom.x + NODE_W;
            int y1 = this.area.y + this.panY + this.connectingFrom.y + NODE_H / 2;
            this.drawEdge(ctx, x1, y1, ctx.mouseX, ctx.mouseY, UITheme.WARNING);
        }

        // Nodes
        for (VisualNode n : this.nodes.values()) {
            int nx = this.area.x + this.panX + n.x;
            int ny = this.area.y + this.panY + n.y;
            String type = n.tag.getString("Type");
            int headerColor = colorForType(type);
            boolean isSel = n == this.selected;

            ctx.box(nx, ny, NODE_W, NODE_H, UITheme.BG_PANEL);
            ctx.box(nx, ny, NODE_W, 14, headerColor);
            ctx.outline(nx, ny, NODE_W, NODE_H, isSel ? 0xFFFFFFFF : UITheme.BORDER);

            String title = (n.id.equals(this.entryId) ? "* " : "") + n.id + " (" + type + ")";
            ctx.text(ctx.font.plainSubstrByWidth(title, NODE_W - 8), nx + 4, ny + 3, 0xFFFFFFFF);

            String preview = this.isDialogue
                    ? n.tag.getCompound("Message").getString("Text")
                    : ("CONDITION".equals(type) ? n.tag.getCompound("Condition").getString("Expression") : n.tag.getString("Command"));
            ctx.text(ctx.font.plainSubstrByWidth(preview.isEmpty() ? "<empty>" : preview, NODE_W - 8), nx + 4, ny + 22, UITheme.TEXT_MUTED);
        }

        ctx.graphics.disableScissor();

        // Bottom inspector bar
        int iy = this.area.ey() - INSPECTOR_H;
        ctx.box(this.area.x, iy, this.area.w, INSPECTOR_H, UITheme.BG_HEADER);
        ctx.outline(this.area.x, iy, this.area.w, INSPECTOR_H, UITheme.BORDER);
        String hint = this.selected != null
                ? ("Selected: " + this.selected.id + " | Right-click canvas/node for menu, drag to move")
                : "Right-click canvas to add a node";
        ctx.text(hint, this.area.x + 8, iy + 6, UITheme.TEXT_MUTED);
    }

    private void drawEdge(UIContext ctx, int x1, int y1, int x2, int y2, int color) {
        int midX = (x1 + x2) / 2;
        ctx.box(Math.min(x1, midX), y1, Math.abs(midX - x1) + 1, 2, color);
        ctx.box(midX, Math.min(y1, y2), 2, Math.abs(y2 - y1) + 1, color);
        ctx.box(Math.min(midX, x2), y2, Math.abs(x2 - midX) + 1, 2, color);
        ctx.box(x2 - 2, y2 - 2, 5, 5, 0xFFFFFFFF);
    }

    private static int colorForType(String type) {
        return switch (type) {
            case "REACTION" -> 0xFF228844;
            case "REPLY" -> 0xFF2266CC;
            case "COMMAND" -> 0xFFCC2255;
            case "CONDITION" -> 0xFF7733CC;
            case "CANCEL" -> 0xFFAA2222;
            default -> 0xFFCC7700;
        };
    }

    private static class VisualNode {
        final String id;
        int x;
        int y;
        final CompoundTag tag;

        VisualNode(String id, int x, int y, CompoundTag tag) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.tag = tag;
        }
    }
}
