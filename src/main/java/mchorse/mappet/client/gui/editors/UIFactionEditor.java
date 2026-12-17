package mchorse.mappet.client.gui.editors;

import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.client.gui.framework.elements.UIToggle;
import mchorse.mappet.client.gui.framework.elements.UITrackpad;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.network.chat.Component;

/**
 * Visual Faction editor panel embedded inside MappetDashboardScreen.
 */
public class UIFactionEditor extends UIElement {
    private final Faction faction = new Faction();
    private final UITextbox titleBox;
    private final UITextbox colorBox;
    private final UITrackpad scoreTrackpad;
    private final UITrackpad friendlyTrackpad;
    private final UITrackpad aggressiveTrackpad;
    private final UIToggle visibleToggle;

    public UIFactionEditor() {
        this.titleBox = this.add(new UITextbox("", v -> this.faction.title = v).placeholder("Faction Title"));
        this.colorBox = this.add(new UITextbox("0088ff", v -> {
            try {
                String clean = v.trim().replace("#", "");
                this.faction.color = Integer.parseInt(clean, 16) & 0xFFFFFF;
            } catch (Exception ignored) {}
        }).placeholder("RRGGBB"));
        this.scoreTrackpad = this.add(new UITrackpad(0, v -> this.faction.score = v.intValue()).integer(true).limit(-10000, 10000));
        this.friendlyTrackpad = this.add(new UITrackpad(20, v -> this.faction.friendlyThreshold = v.intValue()).integer(true).limit(-10000, 10000));
        this.aggressiveTrackpad = this.add(new UITrackpad(-20, v -> this.faction.aggressiveThreshold = v.intValue()).integer(true).limit(-10000, 10000));
        this.visibleToggle = this.add(new UIToggle("Visible in UI", true, v -> this.faction.visible = v));
    }

    public void loadJson(String json) {
        try {
            this.faction.deserializeNBT(NBTToJsonLike.parse(json));
        } catch (Exception ignored) {}
        this.titleBox.setText(this.faction.title);
        this.colorBox.setText(String.format("%06x", this.faction.color & 0xFFFFFF));
        this.scoreTrackpad.setValue(this.faction.score);
        this.friendlyTrackpad.setValue(this.faction.friendlyThreshold);
        this.aggressiveTrackpad.setValue(this.faction.aggressiveThreshold);
        this.visibleToggle.setValue(this.faction.visible);
    }

    public String toJson() {
        return NBTToJsonLike.toJsonLike(this.faction.serializeNBT());
    }

    private void layoutWidgets() {
        int x = this.area.x + 10;
        int w = this.area.w - 20;
        int y = this.area.y + 22;
        this.titleBox.bounds(x, y, w, 18);
        y += 34;
        this.colorBox.bounds(x, y, w - 26, 18);
        y += 34;
        this.scoreTrackpad.bounds(x, y, w, 18);
        y += 34;
        this.friendlyTrackpad.bounds(x, y, w, 18);
        y += 34;
        this.aggressiveTrackpad.bounds(x, y, w, 18);
        y += 28;
        this.visibleToggle.bounds(this.area.x + 12, y, 160, 18);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutWidgets();
        ctx.box(this.area, UITheme.BG_PANEL);
        ctx.outline(this.area, UITheme.BORDER);

        int lx = this.area.x + 10;
        int y = this.area.y + 10;
        ctx.text(Component.translatable("mappet.gui.factions.title").getString(), lx, y, UITheme.TEXT);
        y += 34;
        ctx.text(Component.translatable("mappet.gui.factions.color").getString(), lx, y, UITheme.TEXT);
        // Live color swatch preview
        int swatchX = this.colorBox.area.ex() + 6;
        ctx.box(swatchX, this.colorBox.area.y, 20, 18, 0xFF000000 | (this.faction.color & 0xFFFFFF));
        ctx.outline(swatchX, this.colorBox.area.y, 20, 18, UITheme.BORDER);
        y += 34;
        ctx.text(Component.translatable("mappet.gui.factions.score").getString(), lx, y, UITheme.TEXT);
        y += 34;
        ctx.text("Friendly >=", lx, y, UITheme.POSITIVE);
        y += 34;
        ctx.text("Aggressive <=", lx, y, UITheme.NEGATIVE);
    }
}
