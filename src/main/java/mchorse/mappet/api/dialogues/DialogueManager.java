package mchorse.mappet.api.dialogues;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.quests.QuestChainManager.Offer;
import mchorse.mappet.api.quests.QuestChainManager.Status;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DialogueManager extends BaseManager<Dialogue> {
    private final Map<UUID, DialogueContext> activeContexts = new HashMap<>();
    private int nextPage;

    public DialogueManager(File folder) {
        super(folder);
    }

    @Override
    protected Dialogue createData(String id, CompoundTag tag) {
        Dialogue dialogue = new Dialogue();
        if (tag != null) dialogue.deserializeNBT(tag);
        return dialogue;
    }

    public boolean open(ServerPlayer player, String dialogueId, DataContext context) {
        Dialogue dialogue = this.load(dialogueId);
        if (dialogue == null || player == null) return false;
        DialogueContext ctx = new DialogueContext(dialogue, context != null ? context : new DataContext(player));
        DialogueNode start = dialogue.getNode(dialogue.entryNodeId);
        if (!isAvailable(ctx, start)) return false;
        DialogueContext previous = this.activeContexts.put(player.getUUID(), ctx);
        if (previous != null) this.finish(player, previous);
        if (this.activeContexts.get(player.getUUID()) != ctx) return true;
        this.executeNode(player, ctx, start);
        return true;
    }

    public void pickReply(ServerPlayer player, int page, int index) {
        DialogueContext ctx = this.activeContexts.get(player.getUUID());
        if (ctx == null || page != ctx.page) return;
        if (index == -1) {
            if (ctx.dialogue.closable || ctx.availableReplies.isEmpty() && ctx.questOffers.isEmpty()) this.close(player);
            return;
        }
        if (!ctx.questOffers.isEmpty()) {
            if (index == ctx.questOffers.size()) this.close(player);
            else if (index >= 0 && index < ctx.questOffers.size()) this.pickQuest(player, ctx, ctx.questOffers.get(index));
            return;
        }
        if (index < 0 || index >= ctx.availableReplies.size()) return;

        DialogueNode reply = ctx.availableReplies.get(index);
        if (!isAvailable(ctx, reply)) {
            this.showPage(player, ctx, ctx.currentReaction);
            return;
        }
        this.executeNode(player, ctx, reply);
    }

    public void close(ServerPlayer player) {
        DialogueContext ctx = this.activeContexts.remove(player.getUUID());
        if (ctx != null) this.finish(player, ctx);
    }

    public void forget(ServerPlayer player) {
        this.activeContexts.remove(player.getUUID());
    }

    private void finish(ServerPlayer player, DialogueContext ctx) {
        if (ctx.page != 0) PacketDistributor.sendToPlayer(player, new MappetNetwork.CloseDialoguePayload(ctx.page));
        if (ctx.dialogue.supportsCloseTrigger() && !ctx.dialogue.onClose.isEmpty()) ctx.dialogue.onClose.trigger(ctx.data);
    }

    private void executeNode(ServerPlayer player, DialogueContext ctx, DialogueNode start) {
        HashSet<String> visited = new HashSet<>();
        for (DialogueNode node = start; node != null && visited.add(node.id);
             node = this.findNext(ctx, node.children)) {
            if (ctx.data.isCanceled()) break;
            if (node.supportsTrigger() && !node.trigger.isEmpty()) node.trigger.trigger(ctx.data);
            if (this.activeContexts.get(player.getUUID()) != ctx) return;
            if (ctx.data.isCanceled()) break;

            if (node.type == DialogueNode.NodeType.REACTION) {
                if (node.markRead || !node.marker.isEmpty()) {
                    MappetAttachments.getStates(player).readDialogue(ctx.dialogue.getId(), node.marker);
                }
                this.playSound(player, ctx.data.process(node.sound));
                this.showPage(player, ctx, node);
                return;
            }
            if (node.type == DialogueNode.NodeType.QUEST || node.type == DialogueNode.NodeType.QUEST_CHAIN) {
                if (node.type == DialogueNode.NodeType.QUEST && node.skipIfCompleted
                        && MappetAttachments.getStates(player).wasQuestCompleted(node.quest)) continue;
                this.showQuestPage(player, ctx, node);
                return;
            }
            if (node.type == DialogueNode.NodeType.CRAFTING) {
                String id = ctx.data.process(node.craftingTable);
                var table = Mappet.crafting == null ? null : Mappet.crafting.load(id);
                this.close(player);
                if (table != null && !this.activeContexts.containsKey(player.getUUID())) {
                    PacketDistributor.sendToPlayer(player, new MappetNetwork.OpenCraftingPayload(id, table.serializeNBT()));
                }
                return;
            }
        }
        this.close(player);
    }

    private void showPage(ServerPlayer player, DialogueContext ctx, DialogueNode node) {
        ctx.currentReaction = node;
        ctx.questOffers = List.of();
        ctx.availableReplies.clear();
        List<String> replyTexts = new ArrayList<>();
        DialogueNode continuation = null;
        for (String id : node.children) {
            DialogueNode child = ctx.dialogue.getNode(id);
            if (!isAvailable(ctx, child)) continue;
            if (child.type == DialogueNode.NodeType.REPLY) {
                ctx.availableReplies.add(child);
                replyTexts.add(child.message.getProcessedText(ctx.data));
            } else if (continuation == null) {
                continuation = child;
            }
        }
        if (replyTexts.isEmpty() && continuation != null) {
            ctx.availableReplies.add(continuation);
            replyTexts.add("");
        }

        this.sendPage(player, ctx, node.message.getProcessedText(ctx.data), node.message.color, replyTexts);
    }

    private List<Offer> questOffers(ServerPlayer player, DialogueContext ctx, DialogueNode node, boolean autoAccept) {
        if (node.type == DialogueNode.NodeType.QUEST_CHAIN) {
            return Mappet.chains == null ? List.of()
                    : Mappet.chains.evaluate(node.chain, ctx.data.process(node.subject), player, autoAccept);
        }
        if (Mappet.quests == null) return List.of();
        var active = MappetAttachments.getQuests(player).getByName(node.quest);
        if (active != null) return List.of(new Offer(active, active.isComplete(player) ? Status.COMPLETE : Status.ACTIVE));
        var quest = Mappet.quests.load(node.quest);
        return quest == null ? List.of() : List.of(new Offer(quest, Status.AVAILABLE));
    }

    private void showQuestPage(ServerPlayer player, DialogueContext ctx, DialogueNode node) {
        ctx.currentReaction = node;
        ctx.availableReplies.clear();
        ctx.questOffers = this.questOffers(player, ctx, node, true);
        if (this.activeContexts.get(player.getUUID()) != ctx) return;
        if (ctx.questOffers.isEmpty()) {
            DialogueNode next = this.findNext(ctx, node.children);
            // Empty quest lists terminate here. Only explicit replies or actions can resume a quest page.
            this.sendPage(player, ctx, node.message.getProcessedText(ctx.data), node.message.color,
                    next == null ? List.of() : List.of(""));
            if (next != null) ctx.availableReplies.add(next);
            return;
        }
        List<String> options = new ArrayList<>();
        for (Offer offer : ctx.questOffers) {
            String prefix = switch (offer.status()) {
                case AVAILABLE -> "+ ";
                case ACTIVE -> "… ";
                case COMPLETE -> "✓ ";
            };
            options.add(prefix + offer.quest().getTitle());
        }
        options.add("");
        String text = node.message.getProcessedText(ctx.data);
        if (text.isBlank() && ctx.questOffers.size() == 1) text = ctx.questOffers.getFirst().quest().story;
        this.sendPage(player, ctx, text, node.message.color, options);
    }

    private void pickQuest(ServerPlayer player, DialogueContext ctx, Offer choice) {
        DialogueNode node = ctx.currentReaction;
        String id = choice.quest().getId();
        Offer current = this.questOffers(player, ctx, node, false).stream()
                .filter(offer -> offer.quest().getId().equals(id) && offer.status() == choice.status())
                .findFirst().orElse(null);
        var active = MappetAttachments.getQuests(player);
        boolean changed = current != null && switch (current.status()) {
            case AVAILABLE -> active.add(current.quest(), player);
            case COMPLETE -> active.complete(id, player);
            case ACTIVE -> false;
        };
        if (this.activeContexts.get(player.getUUID()) != ctx) return;
        if (!changed) {
            this.showQuestPage(player, ctx, node);
            return;
        }
        DialogueNode next = this.findNext(ctx, node.children);
        if (next == null) this.close(player);
        else this.executeNode(player, ctx, next);
    }

    private void sendPage(ServerPlayer player, DialogueContext ctx, String text, int color, List<String> replies) {
        ctx.page = ++this.nextPage;
        if (ctx.page == 0) ctx.page = ++this.nextPage;
        String speaker = ctx.data.getNpc() != null ? ctx.data.getNpc().getName().getString() : ctx.dialogue.getId();
        PacketDistributor.sendToPlayer(player, new MappetNetwork.OpenDialoguePayload(ctx.page, speaker, text,
                color, ctx.dialogue.closable, replies));
    }

    private void playSound(ServerPlayer player, String id) {
        ResourceLocation soundId = ResourceLocation.tryParse(id);
        if (soundId == null) return;
        BuiltInRegistries.SOUND_EVENT.getOptional(soundId).ifPresent(sound ->
                player.playNotifySound(sound, SoundSource.VOICE, 1, 1));
    }

    private DialogueNode findNext(DialogueContext ctx, List<String> childIds) {
        for (String id : childIds) {
            DialogueNode child = ctx.dialogue.getNode(id);
            if (isAvailable(ctx, child)) return child;
        }
        return null;
    }

    private static boolean isAvailable(DialogueContext ctx, DialogueNode node) {
        return node != null && node.type != DialogueNode.NodeType.UNKNOWN && node.type != DialogueNode.NodeType.COMMENT
                && node.supportsCondition() && node.supportsTrigger()
                && (node.condition.isEmpty() || node.condition.check(ctx.data));
    }
}
