package mchorse.mappet;

import mchorse.mappet.api.events.EventGraph;
import mchorse.mappet.api.events.EventManager;
import mchorse.mappet.api.expressions.ExpressionManager;
import mchorse.mappet.api.scripts.ScriptManager;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReforgedEventGraphTest {
    @BeforeEach
    void start() {
        Mappet.states = new States();
        Mappet.expressions = new ExpressionManager();
        Mappet.scripts = new ScriptManager(null);
    }

    @AfterEach
    void stop() {
        Mappet.states = null;
        Mappet.expressions = null;
        Mappet.scripts = null;
    }

    @Test
    void executesReforgedStateTriggerAfterTimerAndSwitch() {
        CompoundTag entry = node("timer", "10000000-0000-0000-0000-000000000001");
        entry.putInt("Timer", 2);
        CompoundTag choose = node("switch", "10000000-0000-0000-0000-000000000002");
        choose.putString("Expression", "1");
        CompoundTag wrong = state("10000000-0000-0000-0000-000000000003", "wrong");
        CompoundTag right = state("10000000-0000-0000-0000-000000000004", "right");
        link(entry, "Relations", choose);
        link(choose, "Relations", wrong, right);
        EventGraph graph = new EventGraph();
        graph.deserializeNBT(graph("Main", entry, choose, wrong, right));
        EventGraph reloaded = new EventGraph();
        reloaded.deserializeNBT(graph.serializeNBT());

        reloaded.execute(new DataContext((MinecraftServer) null));
        Mappet.scripts.tick();
        assertFalse(Mappet.states.has("branch"));
        Mappet.scripts.tick();
        assertEquals("right", Mappet.states.getString("branch"));
    }

    @Test
    void migratesLegacyEntryWithCoordinatesAndOrderedChildren() {
        CompoundTag entry = node("CONDITION", "start");
        CompoundTag checker = new CompoundTag();
        checker.putString("Mode", "EXPRESSION");
        checker.putString("Expression", "1");
        entry.put("Condition", checker);
        CompoundTag yes = node("CANCEL", "yes");
        CompoundTag no = node("CANCEL", "no");
        link(entry, "Children", yes, no);
        EventGraph graph = new EventGraph();
        graph.deserializeNBT(graph("Entry", entry, yes, no));

        assertTrue(graph.nodes.get("start").binary);
        CompoundTag migrated = graph.serializeNBT();
        assertFalse(migrated.contains("Entry"));
        EventGraph reloaded = new EventGraph();
        reloaded.deserializeNBT(migrated);
        var root = reloaded.nodes.get(reloaded.entryNodeId);
        assertEquals(24, root.x);
        assertEquals(25, root.y);
        assertEquals(2, root.children.size());
        assertEquals("yes", reloaded.nodes.get(root.children.getFirst()).title);
        assertEquals("no", reloaded.nodes.get(root.children.getLast()).title);
        DataContext context = new DataContext((MinecraftServer) null);
        reloaded.execute(context);
        assertTrue(context.isCanceled());
    }

    @Test
    void preservesUnsupportedNodePayloadAndBlocks() {
        CompoundTag entry = node("trigger", "10000000-0000-0000-0000-000000000001");
        CompoundTag block = new CompoundTag();
        block.putString("Type", "unported");
        block.putString("PrivateValue", "keep me");
        ListTag blocks = new ListTag();
        blocks.add(block);
        CompoundTag trigger = new CompoundTag();
        trigger.put("Blocks", blocks);
        entry.put("Trigger", trigger);
        CompoundTag unknown = node("unported_node", "10000000-0000-0000-0000-000000000002");
        unknown.putString("PrivateValue", "keep this too");
        link(entry, "Relations", unknown);

        EventGraph graph = new EventGraph();
        graph.deserializeNBT(graph("Main", entry, unknown));
        graph.nodes.get(entry.getString("Id")).x = 89;
        assertFalse(graph.nodes.get(entry.getString("Id")).supportsPayloadEditing());

        ListTag result = graph.serializeNBT().getList("Nodes", Tag.TAG_COMPOUND);
        assertEquals(trigger, result.getCompound(0).getCompound("Trigger"));
        assertEquals("keep this too", result.getCompound(1).getString("PrivateValue"));
        assertEquals(89, result.getCompound(0).getInt("X"));
    }

    @Test
    void eventManagerKeepsTriggerFrequencyAcrossInvocations(@TempDir Path temp) {
        CompoundTag entry = state("10000000-0000-0000-0000-000000000001", "second");
        entry.getCompound("Trigger").getList("Blocks", Tag.TAG_COMPOUND).getCompound(0).putInt("Frequency", 2);
        EventManager manager = new EventManager(temp.toFile());
        assertTrue(manager.save("count", graph("Main", entry)));
        assertTrue(manager.execute("count", new DataContext((MinecraftServer) null)));
        assertFalse(Mappet.states.has("branch"));
        assertTrue(manager.execute("count", new DataContext((MinecraftServer) null)));
        assertEquals("second", Mappet.states.getString("branch"));
    }

    @Test
    void importsOriginalNumericStateComparisonWithoutRewritingItsPayload() {
        Mappet.states.setNumber("score", 8);
        CompoundTag entry = node("condition", "10000000-0000-0000-0000-000000000001");
        entry.putBoolean("Binary", true);
        CompoundTag block = new CompoundTag();
        block.putString("Type", "state");
        block.putString("Id", "score");
        block.putInt("Target", 0);
        block.putInt("Comparison", 4);
        block.putDouble("Value", 5);
        ListTag blocks = new ListTag();
        blocks.add(block);
        CompoundTag condition = new CompoundTag();
        condition.put("Blocks", blocks);
        CompoundTag checker = new CompoundTag();
        checker.putInt("Mode", 1);
        checker.put("Condition", condition);
        entry.put("Condition", checker);
        CompoundTag yes = state("10000000-0000-0000-0000-000000000002", "yes");
        CompoundTag no = state("10000000-0000-0000-0000-000000000003", "no");
        link(entry, "Relations", yes, no);
        EventGraph graph = new EventGraph();
        graph.deserializeNBT(graph("Main", entry, yes, no));

        assertTrue(graph.nodes.get(graph.entryNodeId).supportsPayloadEditing());
        graph.execute(new DataContext((MinecraftServer) null));
        assertEquals("yes", Mappet.states.getString("branch"));
        Mappet.states.setNumber("score", 2);
        graph.execute(new DataContext((MinecraftServer) null));
        assertEquals("no", Mappet.states.getString("branch"));
        assertEquals(checker, graph.serializeNBT().getList("Nodes", Tag.TAG_COMPOUND)
                .getCompound(0).getCompound("Condition"));
    }

    private static CompoundTag node(String type, String id) {
        CompoundTag node = new CompoundTag();
        node.putString("Type", type);
        node.putString("Id", id);
        node.putString("Title", id);
        return node;
    }

    private static CompoundTag state(String id, String value) {
        CompoundTag node = node("trigger", id);
        CompoundTag block = new CompoundTag();
        block.putString("Type", "state");
        block.putString("State", "branch");
        block.putInt("Mode", 1);
        block.putString("Value", value);
        CompoundTag target = new CompoundTag();
        target.putInt("Target", 0);
        block.put("Target", target);
        ListTag blocks = new ListTag();
        blocks.add(block);
        CompoundTag trigger = new CompoundTag();
        trigger.put("Blocks", blocks);
        node.put("Trigger", trigger);
        return node;
    }

    private static CompoundTag graph(String key, CompoundTag first, CompoundTag... rest) {
        CompoundTag graph = new CompoundTag();
        ListTag nodes = new ListTag();
        nodes.add(first);
        for (CompoundTag node : rest) nodes.add(node);
        graph.put("Nodes", nodes);
        graph.putString(key, first.getString("Id"));
        return graph;
    }

    private static void link(CompoundTag from, String key, CompoundTag... children) {
        ListTag ids = new ListTag();
        for (CompoundTag child : children) ids.add(StringTag.valueOf(child.getString("Id")));
        from.put(key, ids);
    }
}
