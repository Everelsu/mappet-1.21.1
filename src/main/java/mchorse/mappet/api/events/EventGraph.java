package mchorse.mappet.api.events;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mchorse.mappet.Mappet;
import mchorse.mappet.MappetConfig;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.GraphNode;
import mchorse.mappet.api.utils.ReforgedGraphData;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Uses Reforged's Main/Nodes/Relations graph format. Entry/Children remain readable
 * for events written by earlier builds of the NeoForge port.
 */
public class EventGraph extends AbstractData {
    public String entryNodeId = "start";
    public final Map<String, EventNode> nodes = new LinkedHashMap<>();
    private CompoundTag metadata = new CompoundTag();

    public void execute(DataContext context) {
        EventNode start = this.nodes.get(this.entryNodeId);
        if (start != null) new Execution(context).run(List.of(start.id));
    }

    private final class Execution {
        private int remaining = MappetConfig.getEventMaxExecutions();
        private final DataContext context;

        private Execution(DataContext context) {
            this.context = context;
        }

        private void run(List<String> first) {
            ArrayDeque<String> stack = new ArrayDeque<>();
            push(stack, first);
            this.run(stack);
        }

        private void run(ArrayDeque<String> stack) {
            while (!stack.isEmpty() && this.remaining > 0 && !this.context.isCanceled()) {
                EventNode node = EventGraph.this.nodes.get(stack.pop());
                if (node == null) continue;
                this.remaining--;

                if (node.type == EventNode.Type.COMMAND) {
                    if (!this.runCommand(node, stack)) return;
                    continue;
                }

                int result = switch (node.type) {
                    case COMMAND -> throw new AssertionError();
                    case CONDITION -> node.supportedCondition
                            ? node.outcome((node.legacyFlow || !node.condition.isEmpty()) && node.condition.check(this.context))
                            : -1;
                    case SWITCH -> switchBranch(node.expression, this.context);
                    case TIMER -> {
                        if (node.timer <= 0) yield 0;
                        if (Mappet.scripts != null && !node.children.isEmpty() && this.remaining > 0) {
                            List<String> children = List.copyOf(node.children);
                            Mappet.scripts.scheduleRunnable(node.timer, () -> this.run(children));
                        }
                        yield -1;
                    }
                    case TRIGGER -> node.supportedTrigger ? node.outcome(this.runTrigger(node)) : -1;
                    case CANCEL -> {
                        this.context.cancel();
                        yield -1;
                    }
                    case COMMENT, UNKNOWN -> -1;
                };

                pushOutcome(stack, node, result);
            }
        }

        private boolean runCommand(EventNode node, ArrayDeque<String> stack) {
            if (node.legacyFlow) {
                this.context.execute(node.command);
                push(stack, node.children);
                return true;
            }

            // Vanilla can queue nested commands until the current command has returned.
            boolean[] result = {false, false};
            int dispatched = this.context.execute(node.command, (success, value) -> {
                result[0] = true;
                result[1] |= success;
            });
            if (dispatched > 0 && !result[0] && Mappet.scripts != null) {
                Mappet.scripts.scheduleRunnable(1, () -> {
                    pushOutcome(stack, node, node.outcome(result[1]));
                    this.run(stack);
                });
                return false;
            }
            pushOutcome(stack, node, node.outcome(result[1]));
            return true;
        }

        private static void pushOutcome(ArrayDeque<String> stack, EventNode node, int result) {
            if (result == 0) {
                push(stack, node.children);
            } else if (result > 0 && result <= node.children.size()) {
                stack.push(node.children.get(result - 1));
            }
        }

        private boolean runTrigger(EventNode node) {
            DataContext data = node.legacyFlow ? this.context : this.context.copy();
            if (!node.customData.isBlank()) {
                try {
                    CompoundTag tag = TagParser.parseTag(data.process(node.customData));
                    for (String key : tag.getAllKeys()) {
                        Tag value = tag.get(key);
                        data.set(key, value instanceof NumericTag number ? number.getAsNumber() : value.getAsString());
                    }
                } catch (CommandSyntaxException exception) {
                    Mappet.LOGGER.warn("Invalid custom data on event node {}", node.id, exception);
                    return false;
                }
            }
            if (!node.trigger.isEmpty()) node.trigger.trigger(data);
            if (node.cancel && data.isCanceled()) this.context.cancel();
            return node.cancel || !data.isCanceled();
        }

        private static int switchBranch(String expression, DataContext context) {
            if (expression.isBlank() || Mappet.expressions == null) return -1;
            Object value = Mappet.expressions.eval(expression, context, null);
            if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) return -1;
            int index = number.intValue();
            return index < 0 || index == Integer.MAX_VALUE ? -1 : index + 1;
        }

        private static void push(ArrayDeque<String> stack, List<String> children) {
            for (int i = children.size() - 1; i >= 0; i--) stack.push(children.get(i));
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = this.metadata.copy();
        if (this.nodes.containsKey(this.entryNodeId)) tag.putString("Main", serializedId(this.entryNodeId));
        ListTag list = new ListTag();
        for (EventNode node : this.nodes.values()) {
            CompoundTag nodeTag = node.serializeNBT();
            nodeTag.putString("Id", serializedId(node.id));
            ListTag links = new ListTag();
            for (String child : node.children) links.add(StringTag.valueOf(serializedId(child)));
            if (!links.isEmpty()) nodeTag.put("Relations", links);
            list.add(nodeTag);
        }
        tag.put("Nodes", list);
        return tag;
    }

    private static String serializedId(String id) {
        try {
            return UUID.fromString(id).toString();
        } catch (IllegalArgumentException exception) {
            return UUID.nameUUIDFromBytes(("mappet:event:" + id).getBytes(StandardCharsets.UTF_8)).toString();
        }
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.metadata = tag.copy();
        this.metadata.remove("Entry");
        this.metadata.remove("Main");
        this.metadata.remove("Nodes");
        boolean legacy = tag.contains("Entry", Tag.TAG_STRING);
        this.entryNodeId = legacy ? tag.getString("Entry") : tag.getString("Main");
        this.nodes.clear();
        ListTag list = tag.getList("Nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            EventNode node = new EventNode();
            node.deserializeNBT(list.getCompound(i));
            if (node.id.isEmpty()) continue;
            if (legacy) {
                node.legacyFlow = true;
                node.binary |= node.type == EventNode.Type.CONDITION;
                node.x = 24 + i % 3 * 145;
                node.y = 25 + i / 3 * 66;
            }
            this.nodes.put(node.id, node);
        }
    }

    public static class EventNode extends GraphNode implements ICompoundSerializable {
        public Type type = Type.TRIGGER;
        public String command = "";
        public Checker condition = new Checker();
        public Trigger trigger = new Trigger();
        public String customData = "";
        public String expression = "";
        public int timer;
        public boolean binary;
        public boolean cancel;
        private boolean legacyFlow;
        private boolean supportedTrigger = true;
        private boolean supportedCondition = true;
        private CompoundTag original = new CompoundTag();
        private CompoundTag loadedTrigger = new CompoundTag();
        private CompoundTag loadedCondition = new CompoundTag();

        public boolean supportsPayloadEditing() {
            return this.type != Type.UNKNOWN && this.supportedTrigger && this.supportedCondition;
        }

        private int outcome(boolean success) {
            return this.binary
                    ? success ? 1 : 2 : success ? 0 : -1;
        }

        @Override
        public CompoundTag serializeNBT() {
            CompoundTag tag = this.original.copy();
            tag.remove("Children");
            tag.remove("Relations");
            tag.putString("Id", this.id);
            tag.putString("Title", this.title);
            tag.putInt("X", this.x);
            tag.putInt("Y", this.y);
            if (this.type == Type.UNKNOWN) return tag;
            tag.putString("Type", this.type.name().toLowerCase(Locale.ROOT));
            tag.putBoolean("Binary", this.binary);
            if (this.legacyFlow) tag.putBoolean("LegacyFlow", true);
            switch (this.type) {
                case COMMAND -> tag.putString("Command", this.command);
                case CONDITION -> {
                    if (this.supportedCondition) {
                        CompoundTag data = this.condition.serializeNBT();
                        if (!tag.contains("Condition") || !data.equals(this.loadedCondition) || this.legacyFlow) {
                            data.putInt("Mode", this.condition.mode == Checker.Mode.EXPRESSION ? 0 : 1);
                            tag.put("Condition", data);
                        }
                    }
                }
                case TRIGGER -> {
                    if (this.supportedTrigger) {
                        CompoundTag data = this.trigger.serializeNBT();
                        if (!tag.contains("Trigger") || !data.equals(this.loadedTrigger)) tag.put("Trigger", data);
                    }
                    tag.putString("CustomData", this.customData);
                    tag.putBoolean("Cancel", this.cancel);
                }
                case TIMER -> tag.putInt("Timer", this.timer);
                case SWITCH -> tag.putString("Expression", this.expression);
                default -> { }
            }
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
                this.type = Type.valueOf(tag.getString("Type").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                this.type = Type.UNKNOWN;
            }
            this.command = tag.getString("Command");
            this.binary = tag.getBoolean("Binary");
            this.cancel = tag.getBoolean("Cancel");
            this.legacyFlow = tag.getBoolean("LegacyFlow");
            this.customData = tag.getString("CustomData");
            this.expression = tag.getString("Expression");
            this.timer = tag.getInt("Timer");

            CompoundTag conditionData = tag.getCompound("Condition").copy();
            if (conditionData.contains("Mode", Tag.TAG_ANY_NUMERIC)) {
                conditionData.putString("Mode", conditionData.getInt("Mode") == 0 ? "EXPRESSION" : "CONDITION");
            } else if (tag.contains("Condition", Tag.TAG_STRING)) {
                conditionData.putString("Mode", "EXPRESSION");
                conditionData.putString("Expression", tag.getString("Condition"));
            }
            if (this.type == Type.CONDITION) {
                boolean translated = ReforgedGraphData.translateConditions(conditionData);
                this.condition.deserializeNBT(conditionData);
                this.loadedCondition = this.condition.serializeNBT();
                this.supportedCondition = this.condition.mode == Checker.Mode.EXPRESSION
                        || translated && this.condition.condition.blocks.size()
                        == conditionData.getCompound("Condition").getList("Blocks", Tag.TAG_COMPOUND).size();
            }
            if (this.type == Type.TRIGGER) {
                CompoundTag data = ReforgedGraphData.readTrigger(tag.getCompound("Trigger"));
                this.trigger.deserializeNBT(data);
                this.loadedTrigger = this.trigger.serializeNBT();
                this.supportedTrigger = !ReforgedGraphData.hasUnknownBlocks(data, this.trigger);
            }
            this.children.clear();
            ListTag list = tag.getList(tag.contains("Relations") ? "Relations" : "Children", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) this.children.add(list.getString(i));
        }

        public enum Type {
            COMMAND, TRIGGER, CONDITION, CANCEL, TIMER, SWITCH, COMMENT, UNKNOWN
        }
    }
}
