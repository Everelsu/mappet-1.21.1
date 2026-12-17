package mchorse.mappet.client.gui.editors;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.client.gui.EntityPickerScreen;
import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.client.gui.framework.elements.UIToggle;
import mchorse.mappet.client.gui.framework.elements.UITrackpad;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Visual NPC Preset editor panel embedded inside MappetDashboardScreen.
 */
public class UINpcPresetEditor extends UIElement {
    private final Npc npc = new Npc();
    private NpcState state = new NpcState();

    private final UITextbox nameBox;
    private final UITextbox factionBox;
    private final UITrackpad hpTrackpad;
    private final UITrackpad speedTrackpad;
    private final UITrackpad damageTrackpad;
    private final UIButton morphTypeBtn;
    private final UITrackpad scaleTrackpad;
    private final UITextbox morphTargetBox;
    private final UIButton pickMorph;
    private final UIToggle invulnerableToggle;
    private final UIToggle immovableToggle;
    private final UIToggle respawnToggle;
    private final UITrackpad respawnDelayTrackpad;

    public UINpcPresetEditor() {
        this.nameBox = this.add(new UITextbox("", v -> this.state.name = v).placeholder("Display Name"));
        this.factionBox = this.add(new UITextbox("", v -> this.state.faction = v).placeholder("faction_id"));
        this.hpTrackpad = this.add(new UITrackpad(20, v -> {
            this.state.maxHealth = v.floatValue();
            this.state.health = this.state.maxHealth;
        }).integer(true).limit(1, 10000));
        this.speedTrackpad = this.add(new UITrackpad(1.0, v -> this.state.speed = v.floatValue()).limit(0, 5).increment(0.05));
        this.damageTrackpad = this.add(new UITrackpad(2.0, v -> this.state.damage = v.floatValue()).limit(0, 1000).increment(0.5));
        this.morphTypeBtn = this.add(new UIButton("Morph: PLAYER", b -> {
            MorphData.MorphType[] vals = MorphData.MorphType.values();
            this.state.morph.type = vals[(this.state.morph.type.ordinal() + 1) % vals.length];
            b.label = "Morph: " + this.state.morph.type.name();
            this.refreshMorphTarget();
        }));
        this.scaleTrackpad = this.add(new UITrackpad(1.0, v -> this.state.morph.scale = v.floatValue()).limit(0.1, 10.0).increment(0.05));
        this.morphTargetBox = this.add(new UITextbox("", v -> {
            if (this.state.morph.type == MorphData.MorphType.ENTITY) this.state.morph.entityId = v;
            else if (this.state.morph.type == MorphData.MorphType.GECKOLIB) this.state.morph.geoModel = v;
            else this.state.morph.skin = v;
        }).placeholder("minecraft:villager or skin"));
        this.pickMorph = this.add(new UIButton("…", button -> {
            var client = Minecraft.getInstance();
            client.setScreen(new EntityPickerScreen(client.screen, this.state.morph.entityId, false, false, value -> {
                if (!value.equals(this.state.morph.entityId)) this.state.morph.entityNbt = new net.minecraft.nbt.CompoundTag();
                this.state.morph.entityId = value;
                this.refreshMorphTarget();
            }));
        }));
        this.pickMorph.tooltip(Component.translatable("mappet.editor.entity").getString());
        this.invulnerableToggle = this.add(new UIToggle("Invulnerable", false, v -> this.state.invulnerable = v));
        this.immovableToggle = this.add(new UIToggle("Immovable", false, v -> this.state.immovable = v));
        this.respawnToggle = this.add(new UIToggle("Respawn", false, v -> this.state.respawn = v));
        this.respawnDelayTrackpad = this.add(new UITrackpad(100, v -> this.state.respawnDelay = v.intValue()).integer(true).limit(1, 72000).increment(20));
    }

    public void loadJson(String json) {
        try {
            this.npc.deserializeNBT(NBTToJsonLike.parse(json));
        } catch (Exception ignored) {}
        this.state = this.npc.states.computeIfAbsent("default", k -> new NpcState());
        this.nameBox.setText(this.state.name);
        this.factionBox.setText(this.state.faction);
        this.hpTrackpad.setValue(this.state.maxHealth);
        this.speedTrackpad.setValue(this.state.speed);
        this.damageTrackpad.setValue(this.state.damage);
        this.morphTypeBtn.label = "Morph: " + this.state.morph.type.name();
        this.scaleTrackpad.setValue(this.state.morph.scale);
        this.refreshMorphTarget();
        this.invulnerableToggle.setValue(this.state.invulnerable);
        this.immovableToggle.setValue(this.state.immovable);
        this.respawnToggle.setValue(this.state.respawn);
        this.respawnDelayTrackpad.setValue(this.state.respawnDelay);
    }

    private void refreshMorphTarget() {
        this.pickMorph.enabled = this.state.morph.type == MorphData.MorphType.ENTITY;
        this.morphTargetBox.setText(switch (this.state.morph.type) {
            case ENTITY -> this.state.morph.entityId;
            case GECKOLIB -> this.state.morph.geoModel;
            case PLAYER -> this.state.morph.skin;
        });
    }

    public String toJson() {
        this.npc.states.put("default", this.state);
        return NBTToJsonLike.toJsonLike(this.npc.serializeNBT());
    }

    private void layoutWidgets() {
        int x = this.area.x + 110;
        int w = Math.max(120, Math.min(280, this.area.w - 124));
        int y = this.area.y + 14;
        this.nameBox.bounds(x, y, w, 18); y += 24;
        this.factionBox.bounds(x, y, w, 18); y += 24;
        int third = (w - 8) / 3;
        this.hpTrackpad.bounds(x, y, third, 18);
        this.speedTrackpad.bounds(x + third + 4, y, third, 18);
        this.damageTrackpad.bounds(x + (third + 4) * 2, y, third, 18);
        y += 26;
        this.morphTypeBtn.bounds(x, y, 120, 18);
        this.scaleTrackpad.bounds(x + 126, y, Math.max(60, w - 126), 18);
        y += 24;
        this.morphTargetBox.bounds(x, y, w - 24, 18);
        this.pickMorph.bounds(x + w - 20, y, 20, 18);
        y += 26;
        this.invulnerableToggle.bounds(this.area.x + 12, y, 110, 18);
        this.immovableToggle.bounds(this.area.x + 128, y, 100, 18);
        y += 24;
        this.respawnToggle.bounds(this.area.x + 12, y, 92, 18);
        this.respawnDelayTrackpad.bounds(x, y, Math.min(120, w), 18);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutWidgets();
        ctx.box(this.area, UITheme.BG_PANEL);
        ctx.outline(this.area, UITheme.BORDER);
        int lx = this.area.x + 12;
        int y = this.area.y + 19;
        ctx.text("Name:", lx, y, UITheme.TEXT_MUTED); y += 24;
        ctx.text("Faction:", lx, y, UITheme.TEXT_MUTED); y += 24;
        ctx.text("HP / Spd / Dmg:", lx, y, UITheme.TEXT_MUTED); y += 26;
        ctx.text("Morph / Scale:", lx, y, UITheme.TEXT_MUTED); y += 24;
        ctx.text("Entity / Skin:", lx, y, UITheme.TEXT_MUTED);
    }
}
