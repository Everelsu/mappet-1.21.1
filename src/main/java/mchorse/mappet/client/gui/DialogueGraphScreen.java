package mchorse.mappet.client.gui;

import mchorse.mappet.api.dialogues.Dialogue;
import mchorse.mappet.api.dialogues.DialogueNode;
import mchorse.mappet.api.dialogues.DialogueNode.NodeType;
import mchorse.mappet.api.triggers.Trigger;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class DialogueGraphScreen extends GraphEditorScreen<DialogueNode, NodeType> {
    private static final String DIALOGUE = "mappet.dialogue_graph.";
    private final Dialogue dialogue;

    DialogueGraphScreen(Screen parent, String id, Dialogue dialogue, Consumer<Dialogue> save) {
        super(parent, Component.translatable(DIALOGUE + "title", id), dialogue.nodes, () -> dialogue.entryNodeId,
                entry -> dialogue.entryNodeId = entry,
                List.of(NodeType.REACTION, NodeType.REPLY, NodeType.TRIGGER, NodeType.CRAFTING, NodeType.QUEST, NodeType.QUEST_CHAIN, NodeType.COMMENT),
                () -> save.accept(dialogue));
        this.dialogue = dialogue;
    }

    @Override
    protected DialogueNode createNode(NodeType type) {
        DialogueNode node = new DialogueNode();
        node.type = type;
        node.markRead = false;
        return node;
    }

    @Override
    protected NodeType nodeType(DialogueNode node) { return node.type; }

    @Override
    protected Component typeLabel(NodeType type) {
        return Component.translatable(type == NodeType.UNKNOWN ? KEY + "unsupported"
                : "mappet.gui.node_types." + type.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected Component defaultNodeLabel(DialogueNode node) {
        String summary = switch (node.type) {
            case REACTION, REPLY -> node.message.text.lines().findFirst().orElse("");
            case CRAFTING -> node.craftingTable;
            case QUEST -> node.quest;
            case QUEST_CHAIN -> node.chain;
            default -> "";
        };
        return summary.isBlank() ? super.defaultNodeLabel(node) : Component.literal(summary);
    }

    @Override
    protected void initGraphInspector(int x, int width) {
        this.addRenderableWidget(new DashboardToggle(x, this.top + 10, width, 18,
                Component.translatable("mappet.gui.nodes.dialogue.closable"), this.dialogue.closable,
                value -> this.dialogue.closable = value));
        this.button(x, this.top + 33, width, DIALOGUE + "on_close",
                () -> this.editTrigger(this.dialogue.onClose, value -> this.dialogue.onClose = value))
                .active = this.dialogue.supportsCloseTrigger();
    }

    @Override
    protected void initNodeInspector(DialogueNode node, int x, int width) {
        if (node.type == NodeType.UNKNOWN) {
            this.label(Component.translatable(KEY + "unsupported"), x, this.top + 91, width);
            this.label(Component.translatable(KEY + "raw_preserved"), x, this.top + 103, width);
            return;
        }

        int half = (width - 4) / 2;
        this.button(x, this.top + 83, half, DIALOGUE + "condition", () -> this.minecraft.setScreen(
                new EventConditionScreen(this.editorParent(), node.condition, edited -> node.condition = edited)))
                .active = node.supportsCondition();
        this.button(x + half + 4, this.top + 83, width - half - 4, DIALOGUE + "actions",
                () -> this.editTrigger(node.trigger, trigger -> node.trigger = trigger))
                .active = node.supportsTrigger();
        if (node.type == NodeType.CRAFTING) {
            this.field(x, this.top + 116, width, Component.translatable("mappet.gui.panels.crafting"),
                    node.craftingTable, table -> node.craftingTable = table);
        }
        if (node.type == NodeType.QUEST) {
            this.field(x, this.top + 116, width, Component.translatable("mappet.gui.conditions.quest.id"),
                    node.quest, quest -> node.quest = quest);
            this.addRenderableWidget(new DashboardToggle(x, this.top + 141, width, 18,
                    Component.translatable("mappet.gui.nodes.dialogue.skip_if_completed"), node.skipIfCompleted,
                    value -> node.skipIfCompleted = value));
        }
        if (node.type == NodeType.QUEST_CHAIN) {
            this.field(x, this.top + 116, width, Component.translatable("mappet.gui.panels.chains"),
                    node.chain, chain -> node.chain = chain);
            this.field(x, this.top + 148, width, Component.translatable("mappet.gui.nodes.event.subject"),
                    node.subject, subject -> node.subject = subject);
        }
        if (node.type == NodeType.REACTION || node.type == NodeType.REPLY) {
            this.button(x, this.top + 105, width, DIALOGUE + "text",
                    () -> this.minecraft.setScreen(new DialogueTextScreen(node)));
        }
        if (node.type == NodeType.REACTION) {
            this.addRenderableWidget(new DashboardToggle(x, this.top + 122, width, 18,
                    Component.translatable("mappet.gui.nodes.dialogue.read"), node.markRead, value -> node.markRead = value));
            this.field(x, this.top + 151, width, Component.translatable("mappet.gui.nodes.dialogue.marker"),
                    node.marker, value -> node.marker = value);
        }
    }

    private Button button(int x, int y, int width, String key, Runnable action) {
        return this.addRenderableWidget(DashboardButton.create(Component.translatable(key), b -> action.run())
                .bounds(x, y, width, 18));
    }

    private void editTrigger(Trigger original, Consumer<Trigger> change) {
        Trigger copy = new Trigger();
        copy.deserializeNBT(original.serializeNBT());
        this.minecraft.setScreen(new TriggerEditorScreen(this.editorParent(), copy, change));
    }

    private final class DialogueTextScreen extends MappetScreen {
        private final DialogueNode node;
        private String text;
        private String sound;
        private String color;

        DialogueTextScreen(DialogueNode node) {
            super(Component.translatable(DIALOGUE + "text"));
            this.node = node;
            this.text = node.message.text;
            this.sound = node.sound;
            this.color = String.format(Locale.ROOT, "%06X", node.message.color & 0xFFFFFF);
        }

        @Override
        protected void init() {
            int editorWidth = this.width - 36;
            var content = new DashboardTextArea(this.font, 18, 30, editorWidth, this.height - 110,
                    Component.empty(), this.title);
            content.setCharacterLimit(8192);
            content.setValue(this.text);
            content.setValueListener(value -> this.text = value);
            this.addRenderableWidget(content);
            int y = this.height - 58;
            var soundInput = new DashboardEditBox(this.font, 18, y,
                    editorWidth - 80, 18, Component.translatable("mappet.gui.trigger.sound"));
            soundInput.setMaxLength(512);
            soundInput.setValue(this.sound);
            soundInput.setResponder(value -> this.sound = value);
            this.addRenderableWidget(soundInput);
            var colorInput = new DashboardEditBox(this.font, this.width - 92, y,
                    74, 18, Component.translatable(DIALOGUE + "color"));
            colorInput.setMaxLength(6);
            colorInput.setValue(this.color);
            colorInput.setFilter(value -> value.matches("[0-9a-fA-F]{0,6}"));
            this.addRenderableWidget(colorInput);
            Button done = this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> {
                this.node.message.text = this.text;
                this.node.sound = this.sound;
                this.node.message.color = Integer.parseInt(this.color, 16);
                this.onClose();
            }).bounds(this.width / 2 - 103, this.height - 28, 100, 20));
            done.active = this.color.length() == 6;
            colorInput.setResponder(value -> {
                this.color = value;
                done.active = value.length() == 6;
            });
            this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                    .bounds(this.width / 2 + 3, this.height - 28, 100, 20));
        }

        @Override
        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, float tick) {
            graphics.fill(0, 0, this.width, this.height, 0xEE111319);
            graphics.drawString(this.font, this.title, 18, 13, 0xFFFFFF);
            graphics.drawString(this.font, Component.translatable("mappet.gui.trigger.sound"),
                    18, this.height - 70, 0xFFFFFF);
            graphics.drawString(this.font, Component.translatable(DIALOGUE + "color"),
                    this.width - 92, this.height - 70, 0xFFFFFF);
        }

        @Override
        public void onClose() { this.minecraft.setScreen(DialogueGraphScreen.this.editorParent()); }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}
