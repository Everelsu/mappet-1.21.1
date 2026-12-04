package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * A node in a Mappet Dialogue graph (Reaction = NPC line, Reply = player choice, Trigger = action).
 */
public class DialogueNode implements ICompoundSerializable {
    public String id = "";
    public NodeType type = NodeType.REACTION;
    public DialogueFragment message = new DialogueFragment();
    public String sound = "";
    public String marker = "";
    public Checker condition = new Checker();
    public Trigger trigger = new Trigger();
    public final List<String> children = new ArrayList<>();

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", this.id);
        tag.putString("Type", this.type.name());
        tag.put("Message", this.message.serializeNBT());
        if (!this.sound.isEmpty()) tag.putString("Sound", this.sound);
        if (!this.marker.isEmpty()) tag.putString("Marker", this.marker);
        if (!this.condition.isEmpty()) tag.put("Condition", this.condition.serializeNBT());
        if (!this.trigger.isEmpty()) tag.put("Trigger", this.trigger.serializeNBT());
        ListTag list = new ListTag();
        for (String child : this.children) {
            list.add(StringTag.valueOf(child));
        }
        tag.put("Children", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.id = tag.getString("Id");
        this.type = EnumUtils.getValue(tag.getString("Type"), NodeType.values(), NodeType.REACTION);
        if (tag.contains("Message")) this.message.deserializeNBT(tag.getCompound("Message"));
        this.sound = tag.getString("Sound");
        this.marker = tag.getString("Marker");
        if (tag.contains("Condition")) this.condition.deserializeNBT(tag.getCompound("Condition"));
        if (tag.contains("Trigger")) this.trigger.deserializeNBT(tag.getCompound("Trigger"));
        this.children.clear();
        ListTag list = tag.getList("Children", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            this.children.add(list.getString(i));
        }
    }

    public enum NodeType {
        REACTION,
        REPLY,
        TRIGGER
    }
}
