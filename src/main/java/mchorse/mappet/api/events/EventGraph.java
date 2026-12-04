package mchorse.mappet.api.events;

import mchorse.mappet.MappetConfig;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Node-based Event execution graph (Command, Trigger, Condition, Cancel nodes).
 */
public class EventGraph extends AbstractData {
    public String entryNodeId = "start";
    public final Map<String, EventNode> nodes = new LinkedHashMap<>();

    public void execute(DataContext context) {
        EventNode start = this.nodes.get(this.entryNodeId);
        if (start == null) {
            return;
        }
        int maxSteps = MappetConfig.EVENT_MAX_EXECUTIONS.get();
        int[] steps = {0};
        this.runNode(start, context, steps, maxSteps);
    }

    private void runNode(EventNode node, DataContext context, int[] steps, int maxSteps) {
        if (node == null || steps[0] >= maxSteps || context.isCanceled()) {
            return;
        }
        steps[0]++;

        switch (node.type) {
            case COMMAND -> {
                if (!node.command.isBlank()) {
                    context.execute(node.command);
                }
                for (String childId : node.children) {
                    this.runNode(this.nodes.get(childId), context, steps, maxSteps);
                }
            }
            case TRIGGER -> {
                if (!node.trigger.isEmpty()) {
                    node.trigger.trigger(context);
                }
                for (String childId : node.children) {
                    this.runNode(this.nodes.get(childId), context, steps, maxSteps);
                }
            }
            case CONDITION -> {
                boolean passed = node.condition.check(context);
                int branch = passed ? 0 : 1;
                if (branch < node.children.size()) {
                    this.runNode(this.nodes.get(node.children.get(branch)), context, steps, maxSteps);
                }
            }
            case CANCEL -> context.cancel();
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Entry", this.entryNodeId);
        ListTag list = new ListTag();
        for (EventNode node : this.nodes.values()) {
            list.add(node.serializeNBT());
        }
        tag.put("Nodes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.entryNodeId = tag.contains("Entry") ? tag.getString("Entry") : "start";
        this.nodes.clear();
        ListTag list = tag.getList("Nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            EventNode node = new EventNode();
            node.deserializeNBT(list.getCompound(i));
            this.nodes.put(node.id, node);
        }
    }

    public static class EventNode implements ICompoundSerializable {
        public String id = "";
        public Type type = Type.TRIGGER;
        public String command = "";
        public Checker condition = new Checker();
        public Trigger trigger = new Trigger();
        public final List<String> children = new ArrayList<>();

        @Override
        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", this.id);
            tag.putString("Type", this.type.name());
            if (!this.command.isEmpty()) tag.putString("Command", this.command);
            if (!this.condition.isEmpty()) tag.put("Condition", this.condition.serializeNBT());
            if (!this.trigger.isEmpty()) tag.put("Trigger", this.trigger.serializeNBT());
            ListTag list = new ListTag();
            for (String c : this.children) list.add(StringTag.valueOf(c));
            tag.put("Children", list);
            return tag;
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            this.id = tag.getString("Id");
            this.type = EnumUtils.getValue(tag.getString("Type"), Type.values(), Type.TRIGGER);
            this.command = tag.getString("Command");
            if (tag.contains("Condition")) this.condition.deserializeNBT(tag.getCompound("Condition"));
            if (tag.contains("Trigger")) this.trigger.deserializeNBT(tag.getCompound("Trigger"));
            this.children.clear();
            ListTag list = tag.getList("Children", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) this.children.add(list.getString(i));
        }

        public enum Type {
            COMMAND, TRIGGER, CONDITION, CANCEL
        }
    }
}
