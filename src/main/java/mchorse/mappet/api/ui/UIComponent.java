package mchorse.mappet.api.ui;

import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;

/**
 * Serializable UI component for Mappet Script UI (Label, Button, Textbox, Toggle, Rect).
 */
public class UIComponent implements ICompoundSerializable {
    public String id = "";
    public Type type = Type.LABEL;
    public String label = "";
    public String value = "";
    public int x = 10;
    public int y = 10;
    public int width = 100;
    public int height = 20;
    public int color = 0xffffff;
    public int background = 0x88000000;
    public boolean visible = true;
    public boolean enabled = true;
    public boolean toggled = false;

    public UIComponent id(String id) {
        this.id = id;
        return this;
    }

    public UIComponent label(String label) {
        this.label = label;
        return this;
    }

    public UIComponent value(String value) {
        this.value = value;
        return this;
    }

    public UIComponent rxy(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public UIComponent wh(int w, int h) {
        this.width = w;
        this.height = h;
        return this;
    }

    public UIComponent color(int color) {
        this.color = color;
        return this;
    }

    public UIComponent background(int background) {
        this.background = background;
        return this;
    }

    public UIComponent visible(boolean visible) {
        this.visible = visible;
        return this;
    }

    public UIComponent enabled(boolean enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", this.id);
        tag.putString("Type", this.type.name());
        tag.putString("Label", this.label);
        tag.putString("Value", this.value);
        tag.putInt("X", this.x);
        tag.putInt("Y", this.y);
        tag.putInt("W", this.width);
        tag.putInt("H", this.height);
        tag.putInt("Color", this.color);
        tag.putInt("Background", this.background);
        tag.putBoolean("Visible", this.visible);
        tag.putBoolean("Enabled", this.enabled);
        tag.putBoolean("Toggled", this.toggled);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.id = tag.getString("Id");
        this.type = EnumUtils.getValue(tag.getString("Type"), Type.values(), Type.LABEL);
        this.label = tag.getString("Label");
        this.value = tag.getString("Value");
        this.x = tag.getInt("X");
        this.y = tag.getInt("Y");
        this.width = tag.contains("W") ? tag.getInt("W") : 100;
        this.height = tag.contains("H") ? tag.getInt("H") : 20;
        this.color = tag.contains("Color") ? tag.getInt("Color") : 0xffffff;
        this.background = tag.contains("Background") ? tag.getInt("Background") : 0x88000000;
        this.visible = !tag.contains("Visible") || tag.getBoolean("Visible");
        this.enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        this.toggled = tag.getBoolean("Toggled");
    }

    public enum Type {
        LABEL,
        BUTTON,
        TEXTBOX,
        TOGGLE,
        RECT
    }
}
