package mchorse.mappet.client.gui;

import mchorse.mappet.api.quests.QuestChain;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

final class QuestChainScreen extends GraphEditorScreen<QuestChain.Node, Boolean> {
    QuestChainScreen(Screen parent, String id, QuestChain chain, Consumer<QuestChain> save) {
        super(parent, Component.translatable("mappet.quest_chain.title", id), chain.nodes, () -> chain.entry,
                entry -> chain.entry = entry, List.of(true), () -> save.accept(chain));
    }

    @Override protected boolean usesEntry() { return false; }
    @Override protected QuestChain.Node createNode(Boolean type) { return new QuestChain.Node(); }
    @Override protected Boolean nodeType(QuestChain.Node node) { return node.supportedType; }

    @Override protected Component typeLabel(Boolean supported) {
        return Component.translatable(supported ? "mappet.gui.node_types.quest" : KEY + "unsupported");
    }

    @Override
    protected Component defaultNodeLabel(QuestChain.Node node) {
        return node.quest.isBlank() ? super.defaultNodeLabel(node) : Component.literal(node.quest);
    }

    @Override
    protected void initNodeInspector(QuestChain.Node node, int x, int width) {
        if (!node.supportedType) return;
        this.field(x, this.top + 54, width, Component.translatable("mappet.gui.conditions.quest.id"),
                node.quest, value -> node.quest = value);
        this.field(x, this.top + 83, width, Component.translatable("mappet.gui.nodes.dialogue.provider"),
                node.giver, value -> node.giver = value);
        this.field(x, this.top + 112, width, Component.translatable("mappet.gui.nodes.dialogue.receiver"),
                node.receiver, value -> node.receiver = value);

        int half = (width - 4) / 2;
        this.addRenderableWidget(new DashboardToggle(x, this.top + 132, half, 18, Component.translatable("mappet.quest_chain.auto"),
                node.autoAccept, value -> node.autoAccept = value))
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("mappet.gui.nodes.dialogue.auto_accept")));
        this.addRenderableWidget(new DashboardToggle(x + half + 4, this.top + 132, width - half - 4, 18,
                Component.translatable("mappet.quest_chain.retake"), node.allowRetake, value -> node.allowRetake = value))
                .setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("mappet.gui.nodes.dialogue.allow_retake")));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("mappet.dialogue_graph.condition"), button ->
                this.minecraft.setScreen(new EventConditionScreen(this.editorParent(), node.condition, edited -> node.condition = edited)))
                .bounds(x, this.top + 152, width, 18)).active = node.supportedCondition;
    }
}
