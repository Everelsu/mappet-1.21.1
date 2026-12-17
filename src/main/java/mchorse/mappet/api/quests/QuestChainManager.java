package mchorse.mappet.api.quests;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QuestChainManager extends BaseManager<QuestChain> {
    public QuestChainManager(File folder) { super(folder); }

    @Override protected QuestChain createData(String id, CompoundTag tag) {
        QuestChain chain = new QuestChain();
        if (tag != null) chain.deserializeNBT(tag);
        return chain;
    }

    public List<Offer> evaluate(String id, String subject, ServerPlayer player, boolean autoAccept) {
        QuestChain chain = this.load(id);
        if (chain == null || Mappet.quests == null) return List.of();

        Quests active = MappetAttachments.getQuests(player);
        var states = MappetAttachments.getStates(player);
        DataContext data = new DataContext(player);
        Map<String, Offer> offers = new LinkedHashMap<>();
        HashSet<String> incoming = new HashSet<>();
        chain.nodes.values().forEach(node -> incoming.addAll(node.children));
        for (QuestChain.Node root : chain.nodes.values()) {
            if (incoming.contains(root.id)) continue;
            boolean retakeAllowed = true;
            HashSet<Frame> visited = new HashSet<>();
            ArrayDeque<Frame> stack = new ArrayDeque<>();
            stack.push(new Frame(root, true, -1));
            while (!stack.isEmpty()) {
                Frame frame = stack.pop();
                QuestChain.Node node = frame.node;
                if (!visited.add(frame)) continue;
                if (!node.supportedType || !node.supportedCondition) {
                    retakeAllowed = false;
                    continue;
                }

                int completed = states.getQuestCompletedTimes(node.quest);
                Quest running = active.getByName(node.quest);
                if (running != null) {
                    retakeAllowed = false;
                    if (running.isComplete(player) && subject.equals(node.receiver)) {
                        offers.putIfAbsent(node.quest, new Offer(running, Status.COMPLETE));
                    } else if (subject.equals(node.giver)) {
                        offers.putIfAbsent(node.quest, new Offer(running, Status.ACTIVE));
                    }
                    continue;
                }
                boolean ready = node.allowRetake && frame.priorCount >= 0
                        ? completed < frame.priorCount : completed == 0 && frame.prerequisitesComplete;
                if (ready && subject.equals(node.giver) && node.condition.check(data)) {
                    Quest quest = Mappet.quests.load(node.quest);
                    if (quest != null) {
                        this.offer(offers, quest, node, player, autoAccept);
                        retakeAllowed = false;
                        continue;
                    }
                }
                if (completed == 0) retakeAllowed = false;
                for (int i = node.children.size() - 1; i >= 0; i--) {
                    QuestChain.Node child = chain.nodes.get(node.children.get(i));
                    if (child != null) stack.push(new Frame(child, frame.prerequisitesComplete && completed > 0, completed));
                }
            }

            if (retakeAllowed && root.allowRetake && subject.equals(root.giver) && root.condition.check(data)) {
                Quest quest = Mappet.quests.load(root.quest);
                if (quest != null) this.offer(offers, quest, root, player, autoAccept);
            }
        }
        return List.copyOf(offers.values());
    }

    private void offer(Map<String, Offer> offers, Quest quest, QuestChain.Node node, ServerPlayer player, boolean allowAutoAccept) {
        if (offers.containsKey(quest.getId())) return;
        boolean autoAccepted = allowAutoAccept && node.autoAccept && MappetAttachments.getQuests(player).add(quest, player);
        offers.putIfAbsent(quest.getId(), new Offer(quest, autoAccepted ? Status.ACTIVE : Status.AVAILABLE));
    }

    public enum Status { AVAILABLE, ACTIVE, COMPLETE }
    public record Offer(Quest quest, Status status) {}
    private record Frame(QuestChain.Node node, boolean prerequisitesComplete, int priorCount) {}
}
