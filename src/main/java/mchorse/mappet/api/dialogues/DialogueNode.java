package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.GraphNode;
import mchorse.mappet.api.utils.ReforgedGraphData;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Locale;

public class DialogueNode extends GraphNode implements ICompoundSerializable {
    public NodeType type = NodeType.REACTION;
    public final DialogueFragment message = new DialogueFragment();
    public String sound = "";
    public String marker = "";
    public String craftingTable = "";
    public String quest = "";
    public String chain = "";
    public String subject = "";
    public boolean skipIfCompleted;
    public boolean markRead = true;
    public Checker condition = new Checker();
    public Trigger trigger = new Trigger();
    private CompoundTag original = new CompoundTag();
    private CompoundTag loadedTrigger = new CompoundTag();
    private CompoundTag loadedCondition = new CompoundTag();
    private boolean supportedTrigger = true;
    private boolean supportedCondition = true;

    public boolean supportsTrigger() { return this.supportedTrigger; }
    public boolean supportsCondition() { return this.supportedCondition; }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = this.original.copy();
        tag.putString("Id", this.id);
        tag.putString("Title", this.title);
        tag.putInt("X", this.x);
        tag.putInt("Y", this.y);
        if (this.type != NodeType.UNKNOWN) {
            tag.putString("Type", this.type.name().toLowerCase(Locale.ROOT));
            tag.put("Message", this.message.serializeNBT());
            tag.putString("Sound", this.sound);
            tag.putString("Marker", this.marker);
            tag.putBoolean("Read", this.markRead);
            if (this.type == NodeType.CRAFTING) tag.putString("CraftingTable", this.craftingTable);
            if (this.type == NodeType.QUEST) {
                tag.putString("Quest", this.quest);
                tag.putBoolean("SkipIfCompleted", this.skipIfCompleted);
            }
            if (this.type == NodeType.QUEST_CHAIN) {
                tag.putString("Chain", this.chain);
                tag.putString("Subject", this.subject);
            }
            CompoundTag conditionData = this.condition.serializeNBT();
            if (this.supportedCondition && !conditionData.equals(this.loadedCondition)) {
                conditionData.putInt("Mode", this.condition.mode == Checker.Mode.EXPRESSION ? 0 : 1);
                tag.put("Condition", conditionData);
            }
            CompoundTag triggerData = this.trigger.serializeNBT();
            if (this.supportedTrigger && !triggerData.equals(this.loadedTrigger)) tag.put("Trigger", triggerData);
        }
        ListTag links = new ListTag();
        for (String child : this.children) links.add(StringTag.valueOf(child));
        tag.remove("Children");
        tag.put("Relations", links);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.original = tag.copy();
        this.id = tag.getString("Id");
        this.title = tag.getString("Title");
        this.x = tag.getInt("X");
        this.y = tag.getInt("Y");
        try {
            String type = tag.getString("Type");
            this.type = type.isEmpty() ? NodeType.REACTION : NodeType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            this.type = NodeType.UNKNOWN;
        }
        this.message.deserializeNBT(tag.getCompound("Message"));
        this.sound = tag.getString("Sound");
        this.marker = tag.getString("Marker");
        this.markRead = tag.contains("Read") ? tag.getBoolean("Read")
                : tag.getString("Type").equals(tag.getString("Type").toUpperCase(Locale.ROOT));
        this.craftingTable = tag.getString("CraftingTable");
        this.quest = tag.getString("Quest");
        this.chain = tag.getString("Chain");
        this.subject = tag.getString("Subject");
        this.skipIfCompleted = tag.getBoolean("SkipIfCompleted");
        CompoundTag checker = tag.getCompound("Condition").copy();
        if (checker.contains("Mode", Tag.TAG_ANY_NUMERIC)) {
            checker.putString("Mode", checker.getInt("Mode") == 0 ? "EXPRESSION" : "CONDITION");
        } else if (tag.contains("Condition", Tag.TAG_STRING)) {
            checker.putString("Mode", "EXPRESSION");
            checker.putString("Expression", tag.getString("Condition"));
        }
        boolean translated = ReforgedGraphData.translateConditions(checker);
        this.condition.deserializeNBT(checker);
        this.loadedCondition = this.condition.serializeNBT();
        this.supportedCondition = this.condition.mode == Checker.Mode.EXPRESSION || translated
                && this.condition.condition.blocks.size()
                == checker.getCompound("Condition").getList("Blocks", Tag.TAG_COMPOUND).size();
        CompoundTag triggerData = ReforgedGraphData.readTrigger(tag.getCompound("Trigger"));
        this.trigger.deserializeNBT(triggerData);
        this.loadedTrigger = this.trigger.serializeNBT();
        this.supportedTrigger = !ReforgedGraphData.hasUnknownBlocks(triggerData, this.trigger);
        this.children.clear();
        ListTag list = tag.getList(tag.contains("Relations") ? "Relations" : "Children", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) this.children.add(list.getString(i));
    }

    public enum NodeType {
        REACTION, REPLY, TRIGGER, CRAFTING, QUEST, QUEST_CHAIN, COMMENT, UNKNOWN
    }
}
