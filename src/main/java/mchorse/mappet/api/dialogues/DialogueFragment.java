package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;

public class DialogueFragment implements ICompoundSerializable {
    public String text = "";
    public int color = 0xffffff;

    public DialogueFragment() {}

    public DialogueFragment(String text, int color) {
        this.text = text;
        this.color = color;
    }

    public String getProcessedText(DataContext context) {
        return context != null ? context.process(this.text) : this.text;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Text", this.text);
        tag.putInt("Color", this.color);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.text = tag.getString("Text");
        this.color = tag.contains("Color") ? tag.getInt("Color") : 0xffffff;
    }
}
