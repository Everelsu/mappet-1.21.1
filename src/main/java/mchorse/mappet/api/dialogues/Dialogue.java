package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.ReforgedGraphData;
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
    private CompoundTag original = new CompoundTag();
    private CompoundTag loadedClose = new CompoundTag();
    private boolean supportedClose = true;

    public boolean supportsCloseTrigger() { return this.supportedClose; }

    public DialogueNode getNode(String id) {
        return this.nodes.get(id);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = this.original.copy();
        tag.remove("Entry");
        tag.putString("Main", this.entryNodeId);
        tag.putBoolean("Closable", this.closable);
        CompoundTag close = this.onClose.serializeNBT();
        if (!close.equals(this.loadedClose)) tag.put("OnClose", close);
        ListTag list = new ListTag();
        for (DialogueNode node : this.nodes.values()) {
            list.add(node.serializeNBT());
        }
        tag.put("Nodes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.original = tag.copy();
        this.entryNodeId = tag.contains("Main") ? tag.getString("Main")
                : tag.contains("Entry") ? tag.getString("Entry") : "start";
        this.closable = !tag.contains("Closable") || tag.getBoolean("Closable");
        CompoundTag close = ReforgedGraphData.readTrigger(tag.getCompound("OnClose"));
        this.onClose.deserializeNBT(close);
        this.supportedClose = !ReforgedGraphData.hasUnknownBlocks(close, this.onClose);
        this.loadedClose = this.onClose.serializeNBT();
        this.nodes.clear();
        ListTag list = tag.getList("Nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            DialogueNode node = new DialogueNode();
            CompoundTag raw = list.getCompound(i);
            node.deserializeNBT(raw);
            if (node.id.isEmpty()) continue;
            if (!raw.contains("X") && !raw.contains("Y")) {
                node.x = 24 + i % 3 * 145;
                node.y = 25 + i / 3 * 66;
            }
            this.nodes.put(node.id, node);
        }
    }
}
