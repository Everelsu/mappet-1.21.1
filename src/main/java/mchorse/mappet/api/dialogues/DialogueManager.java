package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages Mappet dialogues and active player dialogue sessions.
 */
public class DialogueManager extends BaseManager<Dialogue> {
    private final Map<UUID, DialogueContext> activeContexts = new HashMap<>();

    public DialogueManager(File folder) {
        super(folder);
    }

    @Override
    protected Dialogue createData(String id, CompoundTag tag) {
        Dialogue dialogue = new Dialogue();
        if (tag != null) {
            dialogue.deserializeNBT(tag);
        }
        return dialogue;
    }

    public boolean open(ServerPlayer player, String dialogueId, DataContext context) {
        Dialogue dialogue = this.load(dialogueId);
        if (dialogue == null || player == null) {
            return false;
        }
        DialogueContext ctx = new DialogueContext(dialogue, context != null ? context : new DataContext(player));
        this.activeContexts.put(player.getUUID(), ctx);
        DialogueNode start = dialogue.getNode(dialogue.entryNodeId);
        if (start == null) {
            this.close(player);
            return false;
        }
        this.executeNode(player, ctx, start);
        return true;
    }

    public void pickReply(ServerPlayer player, int index) {
        DialogueContext ctx = this.activeContexts.get(player.getUUID());
        if (ctx == null || index < 0 || index >= ctx.availableReplies.size()) {
            this.close(player);
            return;
        }
        DialogueNode reply = ctx.availableReplies.get(index);
        if (!reply.trigger.isEmpty()) {
            reply.trigger.trigger(ctx.data);
        }
        DialogueNode next = this.findNextValidNode(ctx, reply.children);
        if (next != null) {
            this.executeNode(player, ctx, next);
        } else {
            this.close(player);
        }
    }

    public void close(ServerPlayer player) {
        DialogueContext ctx = this.activeContexts.remove(player.getUUID());
        if (ctx != null && !ctx.dialogue.onClose.isEmpty()) {
            ctx.dialogue.onClose.trigger(ctx.data);
        }
    }

    private void executeNode(ServerPlayer player, DialogueContext ctx, DialogueNode node) {
        if (!node.trigger.isEmpty()) {
            node.trigger.trigger(ctx.data);
        }
        if (!node.marker.isEmpty()) {
            MappetAttachments.getStates(player).readDialogue(ctx.dialogue.getId(), node.marker);
        } else {
            MappetAttachments.getStates(player).readDialogue(ctx.dialogue.getId(), "");
        }

        if (node.type == DialogueNode.NodeType.TRIGGER) {
            DialogueNode next = this.findNextValidNode(ctx, node.children);
            if (next != null) {
                this.executeNode(player, ctx, next);
            } else {
                this.close(player);
            }
            return;
        }

        ctx.currentReaction = node;
        ctx.availableReplies.clear();
        List<String> replyTexts = new ArrayList<>();
        for (String childId : node.children) {
            DialogueNode child = ctx.dialogue.getNode(childId);
            if (child != null && (child.condition.isEmpty() || child.condition.check(ctx.data))) {
                ctx.availableReplies.add(child);
                replyTexts.add(child.message.getProcessedText(ctx.data));
            }
        }

        String reactionText = node.message.getProcessedText(ctx.data);
        String speaker = ctx.data.getNpc() != null ? ctx.data.getNpc().getName().getString() : ctx.dialogue.getId();
        PacketDistributor.sendToPlayer(player, new MappetNetwork.OpenDialoguePayload(
                ctx.dialogue.getId(),
                speaker,
                reactionText,
                node.message.color,
                ctx.dialogue.closable,
                replyTexts
        ));
    }

    private DialogueNode findNextValidNode(DialogueContext ctx, List<String> childIds) {
        for (String id : childIds) {
            DialogueNode child = ctx.dialogue.getNode(id);
            if (child != null && (child.condition.isEmpty() || child.condition.check(ctx.data))) {
                return child;
            }
        }
        return null;
    }
}
