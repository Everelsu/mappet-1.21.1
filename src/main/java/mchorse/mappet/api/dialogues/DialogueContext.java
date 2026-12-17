package mchorse.mappet.api.dialogues;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.quests.QuestChainManager.Offer;

import java.util.ArrayList;
import java.util.List;

/**
 * Active dialogue session for a player.
 */
public class DialogueContext {
    public final Dialogue dialogue;
    public final DataContext data;
    public DialogueNode currentReaction;
    public int page;
    public List<Offer> questOffers = List.of();
    public final List<DialogueNode> availableReplies = new ArrayList<>();

    public DialogueContext(Dialogue dialogue, DataContext data) {
        this.dialogue = dialogue;
        this.data = data;
    }
}
