package mchorse.mappet.client.gui;

import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Full multi-tab Mappet Dashboard for 1.21.1:
 * Scripts, NPCs, Quests, Dialogues, Factions, Events, Crafting, and Global States.
 */
public class MappetDashboardScreen extends Screen {
    private static final String[] TABS = {"scripts", "npcs", "quests", "dialogues", "factions", "events", "crafting", "states"};

    private String activeTab = "scripts";
    private final List<String> entries = new ArrayList<>();
    private final CompoundTag states;

    private String selectedId = "";
    private EditBox idBox;
    private MultiLineEditBox contentEditor;

    public MappetDashboardScreen(List<String> initialScripts, CompoundTag states) {
        super(Component.literal("Mappet Dashboard"));
        this.entries.addAll(initialScripts);
        this.states = states != null ? states : new CompoundTag();
        if (!this.entries.isEmpty()) {
            this.selectedId = this.entries.getFirst();
        }
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int x = 8;
        for (String tab : TABS) {
            String label = Character.toUpperCase(tab.charAt(0)) + tab.substring(1);
            int w = Math.max(46, this.font.width(label) + 12);
            Button btn = Button.builder(Component.literal(label), b -> this.switchTab(tab))
                    .bounds(x, 8, w, 20).build();
            btn.active = !tab.equals(this.activeTab);
            this.addRenderableWidget(btn);
            x += w + 3;
        }

        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose())
                .bounds(this.width - 26, 8, 20, 20).build());

        if (!"states".equals(this.activeTab)) {
            this.initContentTab();
        }
    }

    private void switchTab(String tab) {
        this.activeTab = tab;
        this.selectedId = "";
        this.entries.clear();
        if (!"states".equals(tab)) {
            PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(tab, "list", "", ""));
        }
        this.init();
    }

    private void initContentTab() {
        int sidebarWidth = 132;
        int editorX = sidebarWidth + 18;
        int editorWidth = Math.max(140, this.width - editorX - 10);

        boolean hasRun = "scripts".equals(this.activeTab) || "events".equals(this.activeTab) || "npcs".equals(this.activeTab);
        int actionWidth = hasRun ? 210 : 158;

        this.idBox = new EditBox(this.font, editorX, 38, Math.max(60, editorWidth - actionWidth), 20, Component.literal("ID"));
        this.idBox.setValue(this.selectedId);
        this.addRenderableWidget(this.idBox);

        int bx = editorX + Math.max(64, editorWidth - actionWidth + 4);
        this.addRenderableWidget(Button.builder(Component.literal("Load"), b -> {
            String id = this.idBox.getValue().trim();
            if (!id.isEmpty()) {
                this.selectedId = id;
                PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "load", id, ""));
            }
        }).bounds(bx, 38, 46, 20).build());
        bx += 49;

        this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
            String id = this.idBox.getValue().trim();
            if (!id.isEmpty() && this.contentEditor != null) {
                this.selectedId = id;
                if (!this.entries.contains(id)) {
                    this.entries.add(id);
                    Collections.sort(this.entries);
                }
                PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "save", id, this.contentEditor.getValue()));
            }
        }).bounds(bx, 38, 46, 20).build());
        bx += 49;

        this.addRenderableWidget(Button.builder(Component.literal("Del"), b -> {
            String id = this.idBox.getValue().trim();
            if (!id.isEmpty()) {
                this.entries.remove(id);
                PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "delete", id, ""));
                this.selectedId = "";
                this.init();
            }
        }).bounds(bx, 38, 36, 20).build());
        bx += 39;

        if (hasRun) {
            String runLabel = "npcs".equals(this.activeTab) ? "Spawn" : "Run";
            this.addRenderableWidget(Button.builder(Component.literal(runLabel), b -> {
                String id = this.idBox.getValue().trim();
                if (!id.isEmpty()) {
                    PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "exec", id, ""));
                }
            }).bounds(bx, 38, 48, 20).build());
        }

        int editorHeight = Math.max(80, this.height - 76);
        this.contentEditor = new MultiLineEditBox(
                this.font,
                editorX,
                64,
                editorWidth,
                editorHeight,
                Component.literal("Enter ID and click Load / Save"),
                Component.literal("Content")
        );
        this.addRenderableWidget(this.contentEditor);

        int y = 38;
        for (String id : this.entries) {
            if (y + 22 > this.height - 10) break;
            this.addRenderableWidget(Button.builder(Component.literal(id), b -> {
                this.selectedId = id;
                this.idBox.setValue(id);
                PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "load", id, ""));
            }).bounds(10, y, sidebarWidth, 20).build());
            y += 22;
        }

        if (!this.selectedId.isEmpty()) {
            PacketDistributor.sendToServer(new MappetNetwork.ContentActionPayload(this.activeTab, "load", this.selectedId, ""));
        }
    }

    public void receiveContentList(String tab, List<String> list) {
        if (!tab.equals(this.activeTab)) return;
        this.entries.clear();
        this.entries.addAll(list);
        if (this.selectedId.isEmpty() && !this.entries.isEmpty()) {
            this.selectedId = this.entries.getFirst();
        }
        this.init();
    }

    public void receiveContentData(String tab, String id, String content) {
        if (!tab.equals(this.activeTab)) return;
        this.selectedId = id;
        if (this.idBox != null) this.idBox.setValue(id);
        if (this.contentEditor != null) this.contentEditor.setValue(content);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, this.width, 34, 0xCC111118);

        if ("states".equals(this.activeTab)) {
            graphics.drawString(this.font, "Global States (" + this.states.size() + ")", 16, 44, 0xFFFFFF);
            int y = 62;
            List<String> keys = new ArrayList<>(this.states.getAllKeys());
            Collections.sort(keys);
            for (String key : keys) {
                if (y > this.height - 16) break;
                graphics.drawString(this.font, key + " = " + this.states.get(key), 20, y, 0xCCCCCC);
                y += 12;
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
