package mchorse.mappet.client.gui.editors;

import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UIStringList;
import mchorse.mappet.client.gui.framework.elements.UITextbox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * In-game searchable Scripting API documentation panel with one-click snippet insertion.
 */
public class UIDocsPanel extends UIElement {
    private static final List<DocEntry> DOCS = List.of(
            new DocEntry("c.send(msg)", "Send chat message to player or server", "c.send(\"Hello!\");"),
            new DocEntry("c.getPlayer()", "Get ScriptPlayer triggering this script", "const p = c.getPlayer();"),
            new DocEntry("c.getWorld()", "Get ScriptWorld (ServerLevel wrapper)", "const w = c.getWorld();"),
            new DocEntry("c.getNpc()", "Get ScriptNpc if triggered by an NPC", "const npc = c.getNpc();"),
            new DocEntry("c.executeCommand(cmd)", "Run a Minecraft command as server", "c.executeCommand(\"say Hi\");"),
            new DocEntry("c.scheduleScript(ticks, fn)", "Run callback after N ticks", "c.scheduleScript(20, () => {\n    c.send(\"1 sec later\");\n});"),
            new DocEntry("c.cancel()", "Cancel current event (chat/block)", "c.cancel();"),
            new DocEntry("mappet.getStates()", "Access global world States", "const st = mappet.getStates();\nst.setNumber(\"gold\", 100);"),
            new DocEntry("mappet.createUI(script, fn)", "Create a custom Script UI screen", "const ui = mappet.createUI(\"my_script\", \"handler\").title(\"Menu\");\nui.button(\"Click\").id(\"btn\").rxy(20, 40).wh(100, 20);\nc.getPlayer().openUI(ui);"),
            new DocEntry("mappet.math.lerp(a, b, t)", "BBS MathUtils/Lerps helper", "const v = mappet.math.lerp(0, 10, 0.5);"),
            new DocEntry("mappet.createItem(id, n)", "Create a ScriptItemStack", "const item = mappet.createItem(\"minecraft:diamond\", 1);"),
            new DocEntry("player.openDialogue(id)", "Open branching Dialogue for player", "c.getPlayer().openDialogue(\"intro\");"),
            new DocEntry("player.addQuest(id)", "Give a Quest to player", "c.getPlayer().addQuest(\"slay_zombies\");"),
            new DocEntry("player.openCrafting(id)", "Open Mappet Crafting Table", "c.getPlayer().openCrafting(\"forge\");"),
            new DocEntry("player.showHud(id, txt, x, y, col)", "Show script HUD text overlay", "c.getPlayer().showHud(\"hp\", \"Wave 1\", 10, 10, 0xFFFFFF);"),
            new DocEntry("world.spawnNpc(id, state, x, y, z)", "Spawn EntityNpc at coordinates", "c.getWorld().spawnNpc(\"guard\", \"default\", 0, 64, 0);"),
            new DocEntry("npc.setMorphEntity(id, scale)", "Morph NPC into any 1.21.1 entity", "c.getNpc().setMorphEntity(\"minecraft:iron_golem\", 1.2);")
    );

    private final Consumer<String> onInsert;
    private final UITextbox searchBox;
    private final UIStringList list;
    private final UIButton insertBtn;
    private String query = "";
    private DocEntry selected = DOCS.getFirst();

    public UIDocsPanel(Consumer<String> onInsert) {
        this.onInsert = onInsert;
        this.searchBox = this.add(new UITextbox("", q -> {
            this.query = q;
            this.refresh();
        }).placeholder("Search API docs..."));
        this.list = this.add(new UIStringList(sig -> {
            for (DocEntry d : DOCS) {
                if (d.signature.equals(sig)) {
                    this.selected = d;
                    break;
                }
            }
        }));
        this.insertBtn = this.add(new UIButton("Insert Snippet", b -> {
            if (this.selected != null && this.onInsert != null) {
                this.onInsert.accept(this.selected.snippet);
            }
        }).color(UITheme.POSITIVE));
        this.refresh();
    }

    private void refresh() {
        String q = this.query.toLowerCase();
        List<String> names = new ArrayList<>();
        for (DocEntry d : DOCS) {
            if (q.isEmpty() || d.signature.toLowerCase().contains(q) || d.description.toLowerCase().contains(q)) {
                names.add(d.signature);
            }
        }
        this.list.setItems(names);
        if (this.selected != null) this.list.setSelected(this.selected.signature);
    }

    private void layoutWidgets() {
        int x = this.area.x + 6;
        int w = Math.max(80, this.area.w - 12);
        this.searchBox.bounds(x, this.area.y + 6, w, 18);
        int detailH = 68;
        this.list.bounds(x, this.area.y + 28, w, Math.max(40, this.area.h - 34 - detailH));
        this.insertBtn.bounds(x, this.area.ey() - 24, w, 18);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutWidgets();
        ctx.box(this.area, UITheme.BG_PANEL);
        ctx.outline(this.area, UITheme.ACCENT);

        if (this.selected != null) {
            int dy = this.area.ey() - 62;
            ctx.text(ctx.font.plainSubstrByWidth(this.selected.signature, this.area.w - 12), this.area.x + 6, dy, UITheme.SYN_API);
            ctx.text(ctx.font.plainSubstrByWidth(this.selected.description, this.area.w - 12), this.area.x + 6, dy + 13, UITheme.TEXT_MUTED);
        }
    }

    private record DocEntry(String signature, String description, String snippet) {}
}
