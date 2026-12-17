package mchorse.mappet.api.quests;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.GraphNode;
import mchorse.mappet.api.utils.ReforgedGraphData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashMap;
import java.util.Map;

public final class QuestChain extends AbstractData {
    public final Map<String, Node> nodes = new LinkedHashMap<>();
    public String entry = "";
    private CompoundTag original = new CompoundTag();

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = this.original.copy();
        tag.putString("Main", this.entry);
        ListTag list = new ListTag();
        for (Node node : this.nodes.values()) list.add(node.write());
        tag.put("Nodes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.original = tag.copy();
        this.entry = tag.getString("Main");
        this.nodes.clear();
        ListTag list = tag.getList("Nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Node node = new Node(list.getCompound(i));
            if (!node.id.isEmpty()) this.nodes.put(node.id, node);
        }
    }

    public static final class Node extends GraphNode {
        public String quest = "";
        public String giver = "";
        public String receiver = "";
        public boolean autoAccept;
        public boolean allowRetake;
        public Checker condition = new Checker();
        public final boolean supportedType;
        public final boolean supportedCondition;
        private final CompoundTag original;
        private final CompoundTag loadedCondition;

        public Node() { this(new CompoundTag()); }

        private Node(CompoundTag tag) {
            this.original = tag.copy();
            this.id = tag.getString("Id");
            this.title = tag.getString("Title");
            this.x = tag.getInt("X");
            this.y = tag.getInt("Y");
            this.supportedType = !tag.contains("Type") || tag.getString("Type").equals("quest");
            this.quest = tag.getString("Quest");
            this.giver = tag.getString("Giver");
            this.receiver = tag.getString("Receiver");
            this.autoAccept = tag.getBoolean("AutoAccept");
            this.allowRetake = tag.getBoolean("AllowRetake");
            CompoundTag checker = tag.getCompound("Condition").copy();
            if (checker.contains("Mode", Tag.TAG_ANY_NUMERIC)) {
                checker.putString("Mode", checker.getInt("Mode") == 0 ? "EXPRESSION" : "CONDITION");
            }
            boolean translated = ReforgedGraphData.translateConditions(checker);
            this.condition.deserializeNBT(checker);
            this.supportedCondition = this.condition.mode == Checker.Mode.EXPRESSION || translated
                    && this.condition.condition.blocks.size()
                    == checker.getCompound("Condition").getList("Blocks", Tag.TAG_COMPOUND).size();
            this.loadedCondition = this.condition.serializeNBT();
            ListTag links = tag.getList("Relations", Tag.TAG_STRING);
            for (int i = 0; i < links.size(); i++) this.children.add(links.getString(i));
        }

        private CompoundTag write() {
            CompoundTag tag = this.original.copy();
            tag.putString("Id", this.id);
            tag.putString("Title", this.title);
            tag.putInt("X", this.x);
            tag.putInt("Y", this.y);
            if (this.supportedType) {
                tag.putString("Type", "quest");
                tag.putString("Quest", this.quest);
                tag.putString("Giver", this.giver);
                tag.putString("Receiver", this.receiver);
                tag.putBoolean("AutoAccept", this.autoAccept);
                tag.putBoolean("AllowRetake", this.allowRetake);
                CompoundTag data = this.condition.serializeNBT();
                if (this.supportedCondition && !data.equals(this.loadedCondition)) {
                    data.putInt("Mode", this.condition.mode == Checker.Mode.EXPRESSION ? 0 : 1);
                    tag.put("Condition", data);
                }
            }
            ListTag links = new ListTag();
            for (String id : this.children) links.add(StringTag.valueOf(id));
            tag.put("Relations", links);
            return tag;
        }
    }
}
