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
 * Native 1.21.1 Mappet Dashboard screen (Scripts editor + Global States inspector).
 */
public class MappetDashboardScreen extends Screen {
    private final List<String> scripts;
    private final CompoundTag states;

    private String selectedScript = "";
    private EditBox scriptNameBox;
    private MultiLineEditBox codeEditor;
    private boolean showStatesTab = false;

    public MappetDashboardScreen(List<String> scripts, CompoundTag states) {
        super(Component.literal("Mappet Dashboard"));
        this.scripts = new ArrayList<>(scripts);
        this.states = states != null ? states : new CompoundTag();
        if (!this.scripts.isEmpty()) {
            this.selectedScript = this.scripts.getFirst();
        }
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int top = 12;
        this.addRenderableWidget(Button.builder(Component.literal("Scripts"), b -> {
            this.showStatesTab = false;
            this.init();
        }).bounds(12, top, 70, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("States"), b -> {
            this.showStatesTab = true;
            this.init();
        }).bounds(86, top, 70, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                .bounds(this.width - 68, top, 56, 20).build());

        if (!this.showStatesTab) {
            this.initScriptsTab();
        }
    }

    private void initScriptsTab() {
        int sidebarWidth = 140;
        int editorX = sidebarWidth + 24;
        int editorWidth = Math.max(120, this.width - editorX - 12);

        this.scriptNameBox = new EditBox(this.font, editorX, 40, editorWidth - 186, 20, Component.literal("Script ID"));
        this.scriptNameBox.setValue(this.selectedScript);
        this.addRenderableWidget(this.scriptNameBox);

        this.addRenderableWidget(Button.builder(Component.literal("Load"), b -> {
            String id = this.scriptNameBox.getValue().trim();
            if (!id.isEmpty()) {
                this.selectedScript = id;
                PacketDistributor.sendToServer(new MappetNetwork.ScriptActionPayload("load", id, ""));
            }
        }).bounds(editorX + editorWidth - 180, 40, 56, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
            String id = this.scriptNameBox.getValue().trim();
            if (!id.isEmpty() && this.codeEditor != null) {
                this.selectedScript = id;
                if (!this.scripts.contains(id)) {
                    this.scripts.add(id);
                    Collections.sort(this.scripts);
                }
                PacketDistributor.sendToServer(new MappetNetwork.ScriptActionPayload("save", id, this.codeEditor.getValue()));
            }
        }).bounds(editorX + editorWidth - 120, 40, 56, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Run"), b -> {
            String id = this.scriptNameBox.getValue().trim();
            if (!id.isEmpty()) {
                PacketDistributor.sendToServer(new MappetNetwork.ScriptActionPayload("exec", id, ""));
            }
        }).bounds(editorX + editorWidth - 60, 40, 60, 20).build());

        int editorHeight = Math.max(80, this.height - 80);
        this.codeEditor = new MultiLineEditBox(
                this.font,
                editorX,
                68,
                editorWidth,
                editorHeight,
                Component.literal("function main(c) {\n    c.send(\"Hello!\");\n}"),
                Component.literal("Script Code")
        );
        this.addRenderableWidget(this.codeEditor);

        /* Sidebar script buttons */
        int y = 40;
        for (String id : this.scripts) {
            if (y + 22 > this.height - 12) {
                break;
            }
            this.addRenderableWidget(Button.builder(Component.literal(id), b -> {
                this.selectedScript = id;
                this.scriptNameBox.setValue(id);
                PacketDistributor.sendToServer(new MappetNetwork.ScriptActionPayload("load", id, ""));
            }).bounds(12, y, sidebarWidth, 20).build());
            y += 22;
        }

        if (!this.selectedScript.isEmpty()) {
            PacketDistributor.sendToServer(new MappetNetwork.ScriptActionPayload("load", this.selectedScript, ""));
        }
    }

    public void receiveScriptContent(String scriptId, String code) {
        this.selectedScript = scriptId;
        if (this.scriptNameBox != null) {
            this.scriptNameBox.setValue(scriptId);
        }
        if (this.codeEditor != null) {
            this.codeEditor.setValue(code);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, this.width, 36, 0xCC111118);

        if (this.showStatesTab) {
            graphics.drawString(this.font, "Global States (" + this.states.size() + ")", 16, 46, 0xFFFFFF);
            int y = 64;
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
