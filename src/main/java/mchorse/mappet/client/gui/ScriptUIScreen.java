package mchorse.mappet.client.gui;

import mchorse.mappet.api.ui.UI;
import mchorse.mappet.api.ui.UIComponent;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Renders custom Script UIs created from JavaScript (`mappet.createUI(...)`).
 */
public class ScriptUIScreen extends Screen {
    private final UI ui;
    private final Map<String, EditBox> textboxes = new LinkedHashMap<>();
    private final Map<String, Boolean> toggles = new LinkedHashMap<>();

    public ScriptUIScreen(UI ui) {
        super(Component.literal(ui.title));
        this.ui = ui;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.textboxes.clear();
        this.toggles.clear();

        for (UIComponent c : this.ui.components) {
            if (!c.visible) continue;
            switch (c.type) {
                case BUTTON -> {
                    Button btn = Button.builder(Component.literal(c.label), b -> this.sendInteraction(c.id))
                            .bounds(c.x, c.y, c.width, c.height).build();
                    btn.active = c.enabled;
                    this.addRenderableWidget(btn);
                }
                case TEXTBOX -> {
                    EditBox box = new EditBox(this.font, c.x, c.y, c.width, c.height, Component.literal(c.label));
                    box.setValue(c.value);
                    box.setEditable(c.enabled);
                    if (!c.id.isEmpty()) {
                        this.textboxes.put(c.id, box);
                    }
                    this.addRenderableWidget(box);
                }
                case TOGGLE -> {
                    if (!c.id.isEmpty()) {
                        this.toggles.put(c.id, c.toggled);
                    }
                    Button btn = Button.builder(Component.literal(this.toggleLabel(c.label, c.toggled)), b -> {
                        boolean next = !this.toggles.getOrDefault(c.id, c.toggled);
                        this.toggles.put(c.id, next);
                        b.setMessage(Component.literal(this.toggleLabel(c.label, next)));
                        this.sendInteraction(c.id);
                    }).bounds(c.x, c.y, c.width, c.height).build();
                    btn.active = c.enabled;
                    this.addRenderableWidget(btn);
                }
                default -> {}
            }
        }
    }

    private String toggleLabel(String label, boolean state) {
        return label + ": " + (state ? "ON" : "OFF");
    }

    private void sendInteraction(String componentId) {
        CompoundTag data = new CompoundTag();
        for (Map.Entry<String, EditBox> e : this.textboxes.entrySet()) {
            data.putString(e.getKey(), e.getValue().getValue());
        }
        for (Map.Entry<String, Boolean> e : this.toggles.entrySet()) {
            data.putString(e.getKey(), String.valueOf(e.getValue()));
        }
        PacketDistributor.sendToServer(new MappetNetwork.ScriptUIActionPayload(componentId, data));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.ui.background) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
        for (UIComponent c : this.ui.components) {
            if (!c.visible) continue;
            if (c.type == UIComponent.Type.RECT) {
                graphics.fill(c.x, c.y, c.x + c.width, c.y + c.height, c.background);
            } else if (c.type == UIComponent.Type.LABEL) {
                graphics.drawString(this.font, c.label, c.x, c.y, c.color);
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.ui.closable;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
