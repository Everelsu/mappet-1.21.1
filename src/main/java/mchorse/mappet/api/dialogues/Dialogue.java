package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashMap;
import java.util.Map;

public class Dialogue extends AbstractData {
    public String entryNodeId = "start";
    public boolean closable = true;
    public Trigger onClose = new Trigger();
    public final Map<String, DialogueNode> nodes = new LinkedHashMap<>();

    public DialogueNode getNode(String id) {
        return this.nodes.get(id);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Entry", this.entryNodeId);
        tag.putBoolean("Closable", this.closable);
        if (!this.onClose.isEmpty()) tag.put("OnClose", this.onClose.serializeNBT());
        ListTag list = new ListTag();
        for (DialogueNode node : this.nodes.values()) {
            list.add(node.serializeNBT());
        }
        tag.put("Nodes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.entryNodeId = tag.contains("Entry") ? tag.getString("Entry") : "start";
        this.closable = !tag.contains("Closable") || tag.getBoolean("Closable");
        if (tag.contains("OnClose")) this.onClose.deserializeNBT(tag.getCompound("OnClose"));
        this.nodes.clear();
        ListTag list = tag.getList("Nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            DialogueNode node = new DialogueNode();
            node.deserializeNBT(list.getCompound(i));
            this.nodes.put(node.id, node);
        }
    }
}
