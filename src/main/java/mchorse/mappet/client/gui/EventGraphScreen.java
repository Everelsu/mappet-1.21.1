package mchorse.mappet.client.gui;

import mchorse.mappet.api.events.EventGraph;
import mchorse.mappet.api.events.EventGraph.EventNode;
import mchorse.mappet.api.events.EventGraph.EventNode.Type;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class EventGraphScreen extends GraphEditorScreen<EventNode, Type> {
    private static final List<Type> TYPES = List.of(
            Type.COMMAND, Type.COMMENT, Type.CONDITION, Type.SWITCH, Type.TIMER, Type.TRIGGER, Type.CANCEL);

    EventGraphScreen(Screen parent, String id, EventGraph graph, Consumer<EventGraph> save) {
        super(parent, Component.translatable(KEY + "title", id), graph.nodes, () -> graph.entryNodeId,
                entry -> graph.entryNodeId = entry, TYPES, () -> save.accept(graph));
    }

    @Override
    protected EventNode createNode(Type type) {
        EventNode node = new EventNode();
        node.type = type;
        node.binary = type == Type.CONDITION;
        return node;
    }

    @Override
    protected Component typeLabel(Type type) {
        return Component.translatable(type == Type.UNKNOWN ? KEY + "unsupported"
                : "mappet.gui.node_types." + type.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected Type nodeType(EventNode node) { return node.type; }

    @Override protected int inspectorHeight(EventNode node) {
        return switch (node.type) {
            case TRIGGER -> 153;
            case CONDITION, COMMAND -> 117;
            case SWITCH, TIMER -> 96;
            case UNKNOWN -> 78;
            default -> 51;
        };
    }

    @Override
    protected void initNodeInspector(EventNode node, int left, int width) {
        int row = this.top + 61;
        if (node.supportsPayloadEditing()) {
            switch (node.type) {
                case COMMAND -> this.field(left, row, width, Component.translatable("mappet.gui.nodes.event.command"),
                        node.command, command -> node.command = command);
                case CONDITION -> {
                    this.label(Component.translatable("mappet.gui.nodes.event.condition"), left, row - 10, width);
                    if (node.condition.mode == mchorse.mappet.api.conditions.Checker.Mode.EXPRESSION) {
                        this.field(left, row, width - 20, Component.empty(), node.condition.expression,
                                value -> node.condition.expression = value);
                    } else {
                        this.addRenderableWidget(new DashboardButton(left, row, width - 20, 20,
                                Component.translatable("mappet.gui.checker.edit"), () -> this.minecraft.setScreen(
                                new EventConditionScreen(this.editorParent(), node.condition, condition -> node.condition = condition))));
                    }
                    this.addRenderableWidget(new DashboardIcon(left + width - 20, row, DashboardIcon.ATLAS, 240, 0,
                            Component.translatable("mappet.gui.checker.toggle"), false, b -> {
                                node.condition.mode = node.condition.mode == mchorse.mappet.api.conditions.Checker.Mode.CONDITION
                                        ? mchorse.mappet.api.conditions.Checker.Mode.EXPRESSION
                                        : mchorse.mappet.api.conditions.Checker.Mode.CONDITION;
                                this.refresh();
                            }));
                }
                case SWITCH -> this.field(left, row, width, Component.translatable("mappet.gui.checker.expression"),
                        node.expression, value -> node.expression = value);
                case TIMER -> {
                    EditBox timer = this.field(left, row, width, Component.translatable("mappet.gui.nodes.event.timer"),
                            Integer.toString(node.timer), value -> node.timer = value.isBlank() ? 0 : Integer.parseInt(value));
                    timer.setMaxLength(8);
                    timer.setFilter(value -> value.matches("[0-9]*"));
                }
                case TRIGGER -> {
                    this.addRenderableWidget(new DashboardButton(left, this.top + 43, width, 20,
                            Component.translatable("mappet.gui.trigger.edit"), () ->
                            this.minecraft.setScreen(new TriggerEditorScreen(this.editorParent(), copyTrigger(node), trigger -> node.trigger = trigger))));
                    this.field(left, this.top + 82, width, Component.translatable("mappet.gui.nodes.event.data"),
                            node.customData, value -> node.customData = value);
                }
                default -> { }
            }
        } else {
            this.label(Component.translatable(KEY + "unsupported"), left, this.top + 45, width);
            this.label(Component.translatable(KEY + "raw_preserved"), left, this.top + 57, width);
        }

        if (node.type == Type.CONDITION || node.type == Type.COMMAND || node.type == Type.TRIGGER) {
            if (node.type == Type.TRIGGER) {
                this.addRenderableWidget(new DashboardToggle(left, this.top + 104, width, 16,
                        Component.translatable("mappet.gui.nodes.event.cancel"), node.cancel, value -> node.cancel = value));
            }
            this.addRenderableWidget(new DashboardToggle(left, this.top + (node.type == Type.TRIGGER ? 124 : 86), width, 16,
                    Component.translatable("mappet.gui.nodes.event.binary"), node.binary, value -> node.binary = value));
        }
    }

    private static mchorse.mappet.api.triggers.Trigger copyTrigger(EventNode node) {
        var copy = new mchorse.mappet.api.triggers.Trigger();
        copy.deserializeNBT(node.trigger.serializeNBT());
        return copy;
    }
}
