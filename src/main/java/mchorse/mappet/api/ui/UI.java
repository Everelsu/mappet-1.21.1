package mchorse.mappet.api.ui;

import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Custom Script UI definition created via `mappet.createUI(handler)` and opened via `player.openUI(ui)`.
 */
public class UI implements ICompoundSerializable {
    public String uiId = UUID.randomUUID().toString();
    public String title = "";
    public boolean background = true;
    public boolean closable = true;
    public String handlerScript = "";
    public String handlerFunction = "";
    public final List<UIComponent> components = new ArrayList<>();

    public UIComponent label(String text) {
        UIComponent c = new UIComponent();
        c.type = UIComponent.Type.LABEL;
        c.label = text;
        this.components.add(c);
        return c;
    }

    public UIComponent button(String label) {
        UIComponent c = new UIComponent();
        c.type = UIComponent.Type.BUTTON;
        c.label = label;
        this.components.add(c);
        return c;
    }

    public UIComponent textbox(String value) {
        UIComponent c = new UIComponent();
        c.type = UIComponent.Type.TEXTBOX;
        c.value = value;
        this.components.add(c);
        return c;
    }

    public UIComponent toggle(String label, boolean state) {
        UIComponent c = new UIComponent();
        c.type = UIComponent.Type.TOGGLE;
        c.label = label;
        c.toggled = state;
        this.components.add(c);
        return c;
    }

    public UIComponent rect(int color) {
        UIComponent c = new UIComponent();
        c.type = UIComponent.Type.RECT;
        c.background = color;
        this.components.add(c);
        return c;
    }

    public UI background(boolean background) {
        this.background = background;
        return this;
    }

    public UI closable(boolean closable) {
        this.closable = closable;
        return this;
    }

    public UI title(String title) {
        this.title = title;
        return this;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("UiId", this.uiId);
        tag.putString("Title", this.title);
        tag.putBoolean("Background", this.background);
        tag.putBoolean("Closable", this.closable);
        tag.putString("HandlerScript", this.handlerScript);
        tag.putString("HandlerFunction", this.handlerFunction);
        ListTag list = new ListTag();
        for (UIComponent c : this.components) {
            list.add(c.serializeNBT());
        }
        tag.put("Components", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.uiId = tag.contains("UiId") ? tag.getString("UiId") : UUID.randomUUID().toString();
        this.title = tag.getString("Title");
        this.background = !tag.contains("Background") || tag.getBoolean("Background");
        this.closable = !tag.contains("Closable") || tag.getBoolean("Closable");
        this.handlerScript = tag.getString("HandlerScript");
        this.handlerFunction = tag.getString("HandlerFunction");
        this.components.clear();
        ListTag list = tag.getList("Components", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            UIComponent c = new UIComponent();
            c.deserializeNBT(list.getCompound(i));
            this.components.add(c);
        }
    }
}
