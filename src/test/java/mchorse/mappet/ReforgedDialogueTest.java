package mchorse.mappet;

import mchorse.mappet.api.dialogues.Dialogue;
import mchorse.mappet.api.dialogues.DialogueNode;
import mchorse.mappet.api.quests.QuestChain;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReforgedDialogueTest {
    @Test
    void readsAndPreservesOrderedRepliesAndUnportedNodeData() throws Exception {
        CompoundTag source = TagParser.parseTag("""
                {Main:"greeting", Closable:0b, Nodes:[
                  {Type:"reaction", Id:"greeting", X:9, Y:23, Read:1b, Marker:"introduction",
                   Message:{Text:"Welcome",Color:16777215}, Relations:["second","first"]},
                  {Type:"reply", Id:"first", Message:{Text:"First"}},
                  {Type:"reply", Id:"second", Message:{Text:"Second"}},
                  {Type:"unported", Id:"custom", Payload:{Foo:2}}
                ]}
                """);
        Dialogue dialogue = new Dialogue();
        dialogue.deserializeNBT(source);

        var root = dialogue.getNode(dialogue.entryNodeId);
        assertFalse(dialogue.closable);
        assertEquals(9, root.x);
        assertEquals(23, root.y);
        assertEquals("introduction", root.marker);
        assertTrue(root.markRead);
        assertEquals(List.of("second", "first"), root.children);
        assertEquals(DialogueNode.NodeType.UNKNOWN, dialogue.getNode("custom").type);
        root.message.text = "Updated greeting";
        CompoundTag saved = dialogue.serializeNBT();
        assertEquals("Updated greeting", saved.getList("Nodes", Tag.TAG_COMPOUND)
                .getCompound(0).getCompound("Message").getString("Text"));
        assertEquals(2, saved.getList("Nodes", Tag.TAG_COMPOUND).getCompound(3).getCompound("Payload").getInt("Foo"));
    }

    @Test
    void readsPreviousNeoForgeDialogueWithMissingLayout() throws Exception {
        var old = TagParser.parseTag("""
                {Entry:"start",Nodes:[
                  {Type:"REACTION",Id:"start",Children:["reply"],Message:{Text:"Hi"}},
                  {Type:"REPLY",Id:"reply",Message:{Text:"Yes"}}
                ]}
                """);
        Dialogue dialogue = new Dialogue();
        dialogue.deserializeNBT(old);
        assertEquals("start", dialogue.entryNodeId);
        assertEquals(List.of("reply"), dialogue.getNode("start").children);
        assertTrue(dialogue.getNode("start").markRead);
        assertNotEquals(dialogue.getNode("start").x, dialogue.getNode("reply").x);
    }

    @Test
    void chainPreservesQuestIdsProvidersReceiversAndConditions() throws Exception {
        var source = TagParser.parseTag("""
                {Nodes:[
                  {Type:"quest",Id:"root",Quest:"intro",Giver:"guide",Receiver:"ranger",AutoAccept:1b,Relations:["next"]},
                  {Type:"quest",Id:"next",Quest:"mission",Giver:"ranger",Receiver:"guide",AllowRetake:1b,
                   Condition:{Mode:0,Expression:"score > 2"}}
                ]}
                """);
        QuestChain chain = new QuestChain();
        chain.deserializeNBT(source);
        var root = chain.nodes.get("root");
        var next = chain.nodes.get("next");
        assertEquals(List.of("next"), root.children);
        assertEquals("ranger", root.receiver);
        assertEquals("guide", root.giver);
        assertTrue(root.autoAccept);
        assertTrue(next.allowRetake);
        assertEquals("score > 2", next.condition.expression);
        assertEquals(source.getList("Nodes", Tag.TAG_COMPOUND).getCompound(1).getCompound("Condition"),
                chain.serializeNBT().getList("Nodes", Tag.TAG_COMPOUND).getCompound(1).getCompound("Condition"));
    }
}
