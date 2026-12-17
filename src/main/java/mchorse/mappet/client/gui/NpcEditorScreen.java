package mchorse.mappet.client.gui;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock;
import mchorse.mappet.client.gui.framework.UIBaseScreen;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.client.gui.framework.elements.UIToggle;
import mchorse.mappet.client.gui.framework.elements.UITrackpad;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * BBS-styled in-game visual editor for EntityNpc with draggable UITrackpads and UIToggles.
 */
public class NpcEditorScreen extends UIBaseScreen {
    private final int entityId;
    private final NpcState state = new NpcState();

    private UITextbox nameBox;
    private UITextbox factionBox;
    private UITrackpad healthTrackpad;
    private UITrackpad speedTrackpad;
    private UITrackpad scaleTrackpad;
    private UITextbox morphTargetBox;
    private UITextbox interactScriptBox;
    private String interactScript = "";
    private UIToggle invulnerableToggle;
    private UIToggle immovableToggle;
    private UIToggle lookAtPlayerToggle;

    private MorphData.MorphType morphType;

    public NpcEditorScreen(int entityId, CompoundTag stateTag) {
        super(Component.literal("Mappet NPC Editor"));
        this.entityId = entityId;
        if (stateTag != null) {
            this.state.deserializeNBT(stateTag);
        }
        this.morphType = this.state.morph.type;
        if (!this.state.triggerInteract.blocks.isEmpty() && this.state.triggerInteract.blocks.getFirst() instanceof ScriptTriggerBlock block) {
            this.interactScript = block.script;
        }
    }

    @Override
    protected void buildUI() {
        int panelW = 360;
        int left = Math.max(16, (this.width - panelW) / 2);
        int fieldX = left + 120;
        int fieldW = panelW - 130;
        int y = 44;

        this.nameBox = new UITextbox(this.state.name, v -> this.state.name = v).placeholder("NPC Name");
        this.nameBox.bounds(fieldX, y, fieldW, 18);
        this.root.add(this.nameBox);
        y += 24;

        this.factionBox = new UITextbox(this.state.faction, v -> this.state.faction = v).placeholder("faction_id");
        this.factionBox.bounds(fieldX, y, fieldW, 18);
        this.root.add(this.factionBox);
        y += 24;

        this.healthTrackpad = new UITrackpad(this.state.maxHealth, v -> {
            this.state.maxHealth = v.floatValue();
            this.state.health = this.state.maxHealth;
        }).limit(1, 10000).increment(1).integer(true);
        this.healthTrackpad.bounds(fieldX, y, 108, 18).tooltip("Drag horizontally to adjust Max HP");
        this.root.add(this.healthTrackpad);

        this.speedTrackpad = new UITrackpad(this.state.speed, v -> this.state.speed = v.floatValue())
                .limit(0.0, 5.0).increment(0.05);
        this.speedTrackpad.bounds(fieldX + 118, y, fieldW - 118, 18).tooltip("Drag horizontally to adjust Speed");
        this.root.add(this.speedTrackpad);
        y += 26;

        UIButton pick = new UIButton("…", b -> this.minecraft.setScreen(new EntityPickerScreen(this,
                this.state.morph.entityId, false, false, value -> {
                    if (!value.equals(this.state.morph.entityId)) this.state.morph.entityNbt = new CompoundTag();
                    this.setMorphTarget(value);
                })));
        pick.enabled = this.morphType == MorphData.MorphType.ENTITY;
        pick.tooltip(Component.translatable("mappet.editor.entity").getString());
        UIButton morphBtn = new UIButton("Morph: " + this.morphType.name(), b -> {
            MorphData.MorphType[] vals = MorphData.MorphType.values();
            this.morphType = vals[(this.morphType.ordinal() + 1) % vals.length];
            b.label = "Morph: " + this.morphType.name();
            this.morphTargetBox.setText(this.morphTarget());
            pick.enabled = this.morphType == MorphData.MorphType.ENTITY;
        });
        morphBtn.bounds(fieldX, y, 126, 18);
        this.root.add(morphBtn);

        this.scaleTrackpad = new UITrackpad(this.state.morph.scale, v -> this.state.morph.scale = v.floatValue())
                .limit(0.1, 10.0).increment(0.05);
        this.scaleTrackpad.bounds(fieldX + 134, y, fieldW - 134, 18).tooltip("Drag horizontally to adjust Scale");
        this.root.add(this.scaleTrackpad);
        y += 24;

        this.morphTargetBox = new UITextbox(this.morphTarget(), this::setMorphTarget).placeholder("minecraft:villager or skin path");
        this.morphTargetBox.bounds(fieldX, y, fieldW - 24, 18);
        this.root.add(this.morphTargetBox);
        this.root.add(pick.bounds(fieldX + fieldW - 20, y, 20, 18));
        y += 24;

        this.interactScriptBox = new UITextbox(this.interactScript, value -> this.interactScript = value)
                .placeholder("script_id (runs on right-click)");
        this.interactScriptBox.bounds(fieldX, y, fieldW, 18);
        this.root.add(this.interactScriptBox);
        y += 26;

        this.invulnerableToggle = new UIToggle("Invulnerable", this.state.invulnerable, v -> this.state.invulnerable = v);
        this.invulnerableToggle.bounds(left + 10, y, 110, 18);
        this.root.add(this.invulnerableToggle);

        this.immovableToggle = new UIToggle("Immovable", this.state.immovable, v -> this.state.immovable = v);
        this.immovableToggle.bounds(left + 128, y, 105, 18);
        this.root.add(this.immovableToggle);

        this.lookAtPlayerToggle = new UIToggle("Look", this.state.lookAtPlayer, v -> this.state.lookAtPlayer = v);
        this.lookAtPlayerToggle.bounds(left + 240, y, 100, 18);
        this.root.add(this.lookAtPlayerToggle);
        y += 28;

        this.root.add(new UIButton("Save NPC", b -> this.saveAndClose()).color(UITheme.POSITIVE)
                .bounds(left + 10, y, (panelW - 28) / 2, 20));
        this.root.add(new UIButton("Cancel", b -> this.onClose())
                .bounds(left + 18 + (panelW - 28) / 2, y, (panelW - 28) / 2, 20));
    }

    private void saveAndClose() {
        this.state.name = this.nameBox.getText().trim();
        this.state.faction = this.factionBox.getText().trim();
        this.state.morph.type = this.morphType;

        this.setMorphTarget(this.morphTargetBox.getText().trim());

        String scriptId = this.interactScriptBox.getText().trim();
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

    private String morphTarget() {
        return switch (this.morphType) {
            case ENTITY -> this.state.morph.entityId;
            case GECKOLIB -> this.state.morph.geoModel;
            case PLAYER -> this.state.morph.skin;
        };
    }

    private void setMorphTarget(String value) {
        switch (this.morphType) {
            case ENTITY -> this.state.morph.entityId = value.isBlank() ? "minecraft:villager" : value;
            case GECKOLIB -> this.state.morph.geoModel = value;
            case PLAYER -> this.state.morph.skin = value;
        }
    }

    @Override
    protected void renderBackdrop(GuiGraphics graphics) {
        super.renderBackdrop(graphics);
        int panelW = 360;
        int left = Math.max(16, (this.width - panelW) / 2);
        graphics.fill(left, 16, left + panelW, 252, UITheme.BG_PANEL);
        graphics.fill(left, 16, left + panelW, 36, UITheme.BG_HEADER);
        graphics.fill(left, 36, left + panelW, 37, UITheme.ACCENT);

        graphics.drawString(this.font, "Mappet NPC Editor (#" + this.entityId + ")", left + 10, 22, UITheme.TEXT);

        int y = 49;
        graphics.drawString(this.font, "Name:", left + 10, y, UITheme.TEXT_MUTED);
        y += 24;
        graphics.drawString(this.font, "Faction:", left + 10, y, UITheme.TEXT_MUTED);
        y += 24;
        graphics.drawString(this.font, "HP / Speed:", left + 10, y, UITheme.TEXT_MUTED);
        y += 26;
        graphics.drawString(this.font, "Morph / Scale:", left + 10, y, UITheme.TEXT_MUTED);
        y += 24;
        graphics.drawString(this.font, "Entity / Skin:", left + 10, y, UITheme.TEXT_MUTED);
        y += 24;
        graphics.drawString(this.font, "Interact Script:", left + 10, y, UITheme.TEXT_MUTED);
    }
}
