package mchorse.mappet.client.gui;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * In-game visual editor for an EntityNpc (opened by right-clicking an NPC with NpcTool).
 */
public class NpcEditorScreen extends Screen {
    private final int entityId;
    private final NpcState state = new NpcState();

    private EditBox nameBox;
    private EditBox factionBox;
    private EditBox healthBox;
    private EditBox speedBox;
    private EditBox morphTargetBox;
    private EditBox scaleBox;
    private EditBox interactScriptBox;

    private MorphData.MorphType morphType;
    private boolean invulnerable;
    private boolean immovable;

    public NpcEditorScreen(int entityId, CompoundTag stateTag) {
        super(Component.literal("Mappet NPC Editor"));
        this.entityId = entityId;
        if (stateTag != null) {
            this.state.deserializeNBT(stateTag);
        }
        this.morphType = this.state.morph.type;
        this.invulnerable = this.state.invulnerable;
        this.immovable = this.state.immovable;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int left = Math.max(20, (this.width - 340) / 2);
        int fieldX = left + 120;
        int w = 220;
        int y = 40;

        this.nameBox = this.addField(fieldX, y, w, this.state.name);
        y += 24;
        this.factionBox = this.addField(fieldX, y, w, this.state.faction);
        y += 24;
        this.healthBox = this.addField(fieldX, y, 95, String.valueOf(this.state.maxHealth));
        this.speedBox = this.addField(fieldX + 125, y, 95, String.valueOf(this.state.speed));
        y += 26;

        this.addRenderableWidget(Button.builder(Component.literal("Morph: " + this.morphType.name()), b -> {
            MorphData.MorphType[] vals = MorphData.MorphType.values();
            this.morphType = vals[(this.morphType.ordinal() + 1) % vals.length];
            b.setMessage(Component.literal("Morph: " + this.morphType.name()));
        }).bounds(fieldX, y, 130, 20).build());

        this.scaleBox = this.addField(fieldX + 140, y, 80, String.valueOf(this.state.morph.scale));
        y += 24;

        String morphTarget = this.morphType == MorphData.MorphType.ENTITY ? this.state.morph.entityId
                : (this.morphType == MorphData.MorphType.GECKOLIB ? this.state.morph.geoModel : this.state.morph.skin);
        this.morphTargetBox = this.addField(fieldX, y, w, morphTarget);
        y += 24;

        String existingScript = "";
        if (!this.state.triggerInteract.blocks.isEmpty() && this.state.triggerInteract.blocks.getFirst() instanceof ScriptTriggerBlock sb) {
            existingScript = sb.script;
        }
        this.interactScriptBox = this.addField(fieldX, y, w, existingScript);
        y += 26;

        this.addRenderableWidget(Button.builder(Component.literal("Invulnerable: " + (this.invulnerable ? "YES" : "NO")), b -> {
            this.invulnerable = !this.invulnerable;
            b.setMessage(Component.literal("Invulnerable: " + (this.invulnerable ? "YES" : "NO")));
        }).bounds(left, y, 165, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Immovable: " + (this.immovable ? "YES" : "NO")), b -> {
            this.immovable = !this.immovable;
            b.setMessage(Component.literal("Immovable: " + (this.immovable ? "YES" : "NO")));
        }).bounds(left + 175, y, 165, 20).build());
        y += 30;

        this.addRenderableWidget(Button.builder(Component.literal("Save NPC"), b -> this.saveAndClose())
                .bounds(left, y, 165, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose())
                .bounds(left + 175, y, 165, 20).build());
    }

    private EditBox addField(int x, int y, int w, String value) {
        EditBox box = new EditBox(this.font, x, y, w, 18, Component.empty());
        box.setMaxLength(256);
        box.setValue(value == null ? "" : value);
        this.addRenderableWidget(box);
        return box;
    }

    private void saveAndClose() {
        this.state.name = this.nameBox.getValue().trim();
        this.state.faction = this.factionBox.getValue().trim();
        this.state.maxHealth = parseFloat(this.healthBox.getValue(), 20.0F);
        this.state.health = this.state.maxHealth;
        this.state.speed = parseFloat(this.speedBox.getValue(), 1.0F);
        this.state.invulnerable = this.invulnerable;
        this.state.immovable = this.immovable;

        this.state.morph.type = this.morphType;
        this.state.morph.scale = parseFloat(this.scaleBox.getValue(), 1.0F);
        String target = this.morphTargetBox.getValue().trim();
        if (this.morphType == MorphData.MorphType.ENTITY) {
            this.state.morph.entityId = target.isEmpty() ? "minecraft:villager" : target;
        } else if (this.morphType == MorphData.MorphType.GECKOLIB) {
            this.state.morph.geoModel = target;
        } else {
            this.state.morph.skin = target;
        }

        String scriptId = this.interactScriptBox.getValue().trim();
        if (!scriptId.isEmpty()) {
            this.state.triggerInteract.blocks.clear();
            ScriptTriggerBlock block = new ScriptTriggerBlock();
            block.script = scriptId;
            block.function = "main";
            this.state.triggerInteract.blocks.add(block);
        }

        PacketDistributor.sendToServer(new MappetNetwork.SaveNpcEditorPayload(this.entityId, this.state.serializeNBT()));
        this.onClose();
    }

    private static float parseFloat(String raw, float fallback) {
        try {
            return Float.parseFloat(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = Math.max(20, (this.width - 340) / 2);
        graphics.fill(left - 12, 14, left + 352, 246, 0xCC111118);
        graphics.drawString(this.font, "Mappet NPC Editor (#" + this.entityId + ")", left, 22, 0xFFCC44);

        int y = 45;
        graphics.drawString(this.font, "Name:", left, y, 0xDDDDDD);
        y += 24;
        graphics.drawString(this.font, "Faction:", left, y, 0xDDDDDD);
        y += 24;
        graphics.drawString(this.font, "HP / Speed:", left, y, 0xDDDDDD);
        y += 26;
        graphics.drawString(this.font, "Morph / Scale:", left, y, 0xDDDDDD);
        y += 24;
        graphics.drawString(this.font, "Entity / Skin:", left, y, 0xDDDDDD);
        y += 24;
        graphics.drawString(this.font, "Interact Script:", left, y, 0xDDDDDD);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
