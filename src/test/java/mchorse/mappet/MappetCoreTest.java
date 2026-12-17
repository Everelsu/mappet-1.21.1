package mchorse.mappet;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.conditions.Condition;
import mchorse.mappet.api.conditions.blocks.ExpressionConditionBlock;
import mchorse.mappet.api.conditions.blocks.StateConditionBlock;
import mchorse.mappet.api.dialogues.Dialogue;
import mchorse.mappet.api.dialogues.DialogueNode;
import mchorse.mappet.api.events.EventGraph;
import mchorse.mappet.api.expressions.ExpressionManager;
import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.api.factions.FactionAttitude;
import mchorse.mappet.api.misc.ServerSettings;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.npcs.NpcManager;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.objectives.CollectObjective;
import mchorse.mappet.api.quests.objectives.KillObjective;
import mchorse.mappet.api.quests.objectives.StateObjective;
import mchorse.mappet.api.quests.rewards.CommandReward;
import mchorse.mappet.api.quests.rewards.ItemReward;
import mchorse.mappet.api.scripts.Script;
import mchorse.mappet.api.scripts.ScriptManager;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.triggers.blocks.CommandTriggerBlock;
import mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock;
import mchorse.mappet.api.triggers.blocks.StateTriggerBlock;
import mchorse.mappet.api.ui.UI;
import mchorse.mappet.api.utils.ComparisonMode;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MappetCoreTest {
    @TempDir
    Path tempDir;

    @BeforeEach
    void setup() {
        Mappet.states = new States(tempDir.resolve("states.json").toFile());
        Mappet.expressions = new ExpressionManager();
        Mappet.scripts = new ScriptManager(tempDir.resolve("scripts").toFile());
        Mappet.npcs = new NpcManager(tempDir.resolve("npcs").toFile());
        Mappet.settings = new ServerSettings(tempDir.resolve("settings.json").toFile());
    }

    @AfterEach
    void teardown() {
        Mappet.states = null;
        Mappet.expressions = null;
        Mappet.scripts = null;
        Mappet.npcs = null;
        Mappet.settings = null;
    }

    @Test
    void testDashboardPersistsUnfinishedTrigger() {
        Trigger trigger = Mappet.settings.getTrigger("block_interact");
        CommandTriggerBlock block = new CommandTriggerBlock();
        block.frequency = 4;
        trigger.blocks.add(block);
        assertTrue(trigger.isEmpty());

        Mappet.settings.save();
        ServerSettings reopened = new ServerSettings(tempDir.resolve("settings.json").toFile());
        reopened.load();
        assertInstanceOf(CommandTriggerBlock.class, reopened.getTrigger("block_interact").blocks.getFirst());
        assertEquals(4, reopened.getTrigger("block_interact").blocks.getFirst().frequency);
    }

    @Test
    void testDashboardNamesStayInTheirContentFolder() {
        assertNull(Mappet.scripts.getFile("../script"));
        assertNull(Mappet.scripts.getFile("folder/../script"));
        assertNull(Mappet.scripts.getFile("folder\\script"));
        assertNull(Mappet.scripts.getFile("folder/"));
        assertEquals(tempDir.resolve("scripts/folder/script.js").toFile(), Mappet.scripts.getFile("folder/script"));
    }

    @Test
    void testNbtToJsonLikeRoundTrip() throws Exception {
        CompoundTag root = new CompoundTag();
        root.putString("text", "Hello \"world\"\nline2");
        root.putInt("intVal", 42);
        root.putDouble("dblVal", 3.14159);
        root.putBoolean("flagTrue", true);
        root.putBoolean("flagFalse", false);

        CompoundTag nested = new CompoundTag();
        nested.putString("key", "val");
        root.put("nested", nested);

        ListTag list = new ListTag();
        list.add(StringTag.valueOf("a"));
        list.add(StringTag.valueOf("b"));
        root.put("list", list);

        File file = tempDir.resolve("roundtrip.json").toFile();
        NBTToJsonLike.write(file, root);
        CompoundTag read = NBTToJsonLike.read(file);

        assertEquals("Hello \"world\"\nline2", read.getString("text"));
        assertEquals(42, read.getInt("intVal"));
        assertEquals(3.14159, read.getDouble("dblVal"), 1e-6);
        assertTrue(read.getBoolean("flagTrue"));
        assertFalse(read.getBoolean("flagFalse"));
        assertEquals("val", read.getCompound("nested").getString("key"));
        assertEquals(2, read.getList("list", 8).size());
    }

    @Test
    void testStatesCrudWildcardsAndPersistence() {
        States states = Mappet.states;
        states.setNumber("gold", 100);
        states.add("gold", 25.5);
        states.setString("hero", "Steve");
        states.setBoolean("boss_dead", true);
        states.setNumber("quest.a", 1);
        states.setNumber("quest.b", 2);

        assertEquals(125.5, states.getNumber("gold"), 1e-6);
        assertEquals("Steve", states.getString("hero"));
        assertTrue(states.getBoolean("boss_dead"));
        assertTrue(states.isBoolean("boss_dead"));

        assertTrue(states.save());

        States loaded = new States(tempDir.resolve("states.json").toFile());
        loaded.load();
        assertEquals(125.5, loaded.getNumber("gold"), 1e-6);
        assertEquals("Steve", loaded.getString("hero"));
        assertTrue(loaded.getBoolean("boss_dead"));
        assertTrue(loaded.isBoolean("boss_dead"), "Boolean type must survive disk round-trip");

        assertTrue(loaded.resetMasked("quest.*"));
        assertFalse(loaded.has("quest.a"));
        assertFalse(loaded.has("quest.b"));
        assertTrue(loaded.has("gold"));
    }

    @Test
    void testExpressionManagerMathLogicAndFunctions() {
        DataContext ctx = new DataContext((MinecraftServer) null);
        Mappet.states.setNumber("coins", 50);
        Mappet.states.setString("rank", "vip");

        assertEquals(14.0, Mappet.expressions.evalDouble("2 + 3 * 4", ctx), 1e-6);
        assertEquals(20.0, Mappet.expressions.evalDouble("(2 + 3) * 4", ctx), 1e-6);
        assertEquals(-5.0, Mappet.expressions.evalDouble("-5", ctx), 1e-6);
        assertEquals(8.0, Mappet.expressions.evalDouble("2 ^ 3", ctx), 1e-6);
        assertEquals(0.0, Mappet.expressions.evalDouble("10 / 0", ctx), 1e-6);
        assertTrue(Mappet.expressions.evalBoolean("state(\"coins\") >= 50 && !false", ctx));
        assertTrue(Mappet.expressions.evalBoolean("state('rank') == 'vip'", ctx));
        assertFalse(Mappet.expressions.evalBoolean("state('rank') == 'guest'", ctx));
        assertEquals(5.0, Mappet.expressions.evalDouble("max(min(10, 5), 2)", ctx), 1e-6);
    }

    @Test
    void testNashornScriptingImportsAndScheduler() throws Exception {
        Script lib = new Script();
        lib.setId("utils/math_lib");
        lib.code = "const DOUBLE = (x) => x * 2;\n";
        assertTrue(Mappet.scripts.save("utils/math_lib", lib));

        Script main = new Script();
        main.setId("hello");
        main.code = """
                import "utils/math_lib.js";
                function main(c) {
                    const val = DOUBLE(21);
                    mappet.getStates().setNumber("answer", val);
                    c.scheduleScript(2, function() {
                        mappet.getStates().setBoolean("scheduled_ran", true);
                    });
                    return val;
                }
                """;
        assertTrue(Mappet.scripts.save("hello", main));

        DataContext ctx = new DataContext((MinecraftServer) null);
        Object ret = Mappet.scripts.execute("hello", "main", ctx);
        assertEquals(42.0, ((Number) ret).doubleValue(), 1e-6);
        assertEquals(42.0, Mappet.states.getNumber("answer"), 1e-6);
        assertFalse(Mappet.states.getBoolean("scheduled_ran"));

        Mappet.scripts.tick();
        assertFalse(Mappet.states.getBoolean("scheduled_ran"));
        Mappet.scripts.tick();
        assertTrue(Mappet.states.getBoolean("scheduled_ran"));

        // REPL test
        assertEquals("6", Mappet.scripts.repl("2 + 4", ctx));

        // Circular import must not stack-overflow
        Script a = new Script();
        a.code = "import \"b.js\"; function main(c) { return 1; }";
        Script b = new Script();
        b.code = "import \"a.js\";";
        Mappet.scripts.save("a", a);
        Mappet.scripts.save("b", b);
        assertEquals(1, ((Number) Mappet.scripts.execute("a", "main", ctx)).intValue());
    }

    @Test
    void testConditionsAndTriggers() {
        Mappet.states.setNumber("lvl", 10);
        DataContext ctx = new DataContext((MinecraftServer) null);

        Condition cond = new Condition();
        StateConditionBlock b1 = new StateConditionBlock();
        b1.id = "lvl";
        b1.target.target = TargetMode.GLOBAL;
        b1.comparison.comparison = ComparisonMode.GREATER_THAN;
        b1.comparison.value = 10;
        cond.blocks.add(b1);

        ExpressionConditionBlock b2 = new ExpressionConditionBlock();
        b2.expression = "lvl == 999";
        b2.not = true;
        cond.blocks.add(b2);

        CompoundTag savedCond = cond.serializeNBT();
        Condition loadedCond = new Condition();
        loadedCond.deserializeNBT(savedCond);
        assertTrue(loadedCond.execute(ctx));

        Trigger trigger = new Trigger();
        StateTriggerBlock st = new StateTriggerBlock();
        st.id = "counter";
        st.target.target = TargetMode.GLOBAL;
        st.mode = StateTriggerBlock.Mode.ADD;
        st.value = "5";
        st.frequency = 2; // should fire every 2nd call
        trigger.blocks.add(st);

        ScriptTriggerBlock sc = new ScriptTriggerBlock();
        sc.inline = true;
        sc.code = "mappet.getStates().setString('inline_ok', 'yes');";
        trigger.blocks.add(sc);

        trigger.trigger(ctx);
        assertEquals(0.0, Mappet.states.getNumber("counter"), 1e-6);
        assertEquals("yes", Mappet.states.getString("inline_ok"));

        trigger.trigger(ctx);
        assertEquals(5.0, Mappet.states.getNumber("counter"), 1e-6);
    }

    @Test
    void testEventGraphBranchingCancelAndLoopGuard() {
        DataContext ctx = new DataContext((MinecraftServer) null);
        Mappet.states.setNumber("x", 10);

        EventGraph graph = new EventGraph();
        EventGraph.EventNode start = new EventGraph.EventNode();
        start.id = "start";
        start.type = EventGraph.EventNode.Type.CONDITION;
        start.condition.mode = Checker.Mode.EXPRESSION;
        start.condition.expression = "x > 5";
        start.children.add("yes_node");
        start.children.add("no_node");

        EventGraph.EventNode yes = new EventGraph.EventNode();
        yes.id = "yes_node";
        yes.type = EventGraph.EventNode.Type.TRIGGER;
        StateTriggerBlock stb = new StateTriggerBlock();
        stb.id = "branch";
        stb.target.target = TargetMode.GLOBAL;
        stb.mode = StateTriggerBlock.Mode.SET;
        stb.value = "'taken_yes'";
        yes.trigger.blocks.add(stb);
        yes.children.add("cancel_node");

        EventGraph.EventNode cancel = new EventGraph.EventNode();
        cancel.id = "cancel_node";
        cancel.type = EventGraph.EventNode.Type.CANCEL;

        graph.nodes.put(start.id, start);
        graph.nodes.put(yes.id, yes);
        graph.nodes.put(cancel.id, cancel);

        // Must NOT throw when ModConfigSpec isn't loaded in unit test!
        graph.execute(ctx);
        assertEquals("taken_yes", Mappet.states.getString("branch"));
        assertTrue(ctx.isCanceled());

        // Infinite self-loop must terminate cleanly without StackOverflowError
        EventGraph loopGraph = new EventGraph();
        EventGraph.EventNode loop = new EventGraph.EventNode();
        loop.id = "start";
        loop.type = EventGraph.EventNode.Type.TRIGGER;
        loop.children.add("start");
        loopGraph.nodes.put("start", loop);
        assertDoesNotThrow(() -> loopGraph.execute(new DataContext((MinecraftServer) null)));
    }

    @Test
    void testBrigadierCommandTreeParsesAndExecutesSubcommands() throws Exception {
        var dispatcher = new com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>();
        mchorse.mappet.commands.MappetCommands.register(dispatcher);

        var source = new net.minecraft.commands.CommandSourceStack(
                net.minecraft.commands.CommandSource.NULL,
                net.minecraft.world.phys.Vec3.ZERO,
                net.minecraft.world.phys.Vec2.ZERO,
                null,
                4,
                "Test",
                net.minecraft.network.chat.Component.literal("Test"),
                null,
                null
        );

        String[] commands = {
                "mp state set gold 100",
                "mp state add gold 25",
                "mp state get gold",
                "mp state clear",
                "mp state clear quest.*",
                "mp script eval 2 + 2",
                "mp script exec hello",
                "mp script exec hello main",
                "mp npc summon guard",
                "mp npc summon guard hostile",
                "mp event trigger intro",
                "mp quest accept @p slay_zombies",
                "mp dialogue open @p intro",
                "mp faction set @p guards 20",
                "mp crafting open @p forge"
        };

        for (String cmd : commands) {
            var parse = dispatcher.parse(cmd, source);
            assertTrue(parse.getExceptions().isEmpty(), "Failed to parse command: " + cmd + " -> " + parse.getExceptions());
            assertNotNull(parse.getContext().getCommand(), "No executable command for: " + cmd);
        }

        // Actually execute live /mp state & /mp script eval commands via Brigadier!
        assertEquals(1, dispatcher.execute("mp state set test_gold 250", source));
        assertEquals(1, dispatcher.execute("mp state add test_gold 50", source));
        assertEquals(300.0, Mappet.states.getNumber("test_gold"), 1e-6);
        assertEquals(1, dispatcher.execute("mp script eval mappet.getStates().setNumber('from_cmd', 777)", source));
        assertEquals(777.0, Mappet.states.getNumber("from_cmd"), 1e-6);
    }

    @Test
    void testPortedBbsMathBuilder() throws Exception {
        var builder = new mchorse.mappet.math.MathBuilder();
        var x = new mchorse.mappet.math.Variable("x", 10);
        builder.register(x);

        assertEquals(25.0, builder.parse("x > 5 ? 25 : 0").doubleValue(), 1e-6);
        assertEquals(10.0, builder.parse("clamp(x * 2, 0, 10)").doubleValue(), 1e-6);
        assertEquals(5.0, builder.parse("lerp(0, 10, 0.5)").doubleValue(), 1e-6);
        assertEquals(1.0, builder.parse("sin(PI / 2)").doubleValue(), 1e-6);
    }

    @Test
    void testNewConditionsTriggersDataAndSchematics() {
        // DialogueConditionBlock
        Mappet.states.readDialogue("intro", "met_king");
        var dc = new mchorse.mappet.api.conditions.blocks.DialogueConditionBlock();
        dc.target.target = TargetMode.GLOBAL;
        dc.id = "intro";
        dc.marker = "met_king";
        assertTrue(dc.evaluate(new DataContext((MinecraftServer) null)));

        // Condition & Trigger factory registration check
        assertNotNull(Condition.FACTORY.create("item"));
        assertNotNull(Condition.FACTORY.create("entity"));
        assertNotNull(Condition.FACTORY.create("dialogue"));
        assertNotNull(Condition.FACTORY.create("morph"));
        assertNotNull(Trigger.FACTORY.create("item"));
        assertNotNull(Trigger.FACTORY.create("morph"));
        assertNotNull(Trigger.FACTORY.create("data"));

        // Data preset & DataTriggerBlock
        Mappet.data = new mchorse.mappet.api.data.DataManager(tempDir.resolve("data").toFile());
        var preset = new mchorse.mappet.api.data.Data();
        preset.clearGlobalStates = true;
        Mappet.data.save("reset_all", preset);
        Mappet.states.setNumber("temp_val", 99);
        var dt = new mchorse.mappet.api.triggers.blocks.DataTriggerBlock();
        dt.dataId = "reset_all";
        dt.trigger(new DataContext((MinecraftServer) null));
        assertFalse(Mappet.states.has("temp_val"));
        Mappet.data = null;

        // Schematic serialization round-trip
        var schem = new mchorse.mappet.api.schematics.Schematic();
        schem.width = 2;
        schem.height = 1;
        schem.length = 2;
        CompoundTag stTag = new CompoundTag();
        stTag.putString("Name", "minecraft:stone");
        schem.blocks.add(new mchorse.mappet.api.schematics.Schematic.BlockEntry(0, 0, 0, stTag, null));
        var schem2 = new mchorse.mappet.api.schematics.Schematic();
        schem2.deserializeNBT(schem.serializeNBT());
        assertEquals(2, schem2.width);
        assertEquals(1, schem2.blocks.size());
        assertEquals("minecraft:stone", schem2.blocks.getFirst().stateTag().getString("Name"));
    }

    @Test
    void testNpcRespawnManagerAndCombatFields() {
        NpcState st = new NpcState();
        st.damage = 7.5F;
        st.follow = "Steve";
        st.respawn = true;
        st.respawnDelay = 3;
        NpcState copy = st.copy();
        assertEquals(7.5F, copy.damage, 1e-5F);
        assertEquals("Steve", copy.follow);
        assertTrue(copy.respawn);
        assertEquals(3, copy.respawnDelay);

        var mgr = new mchorse.mappet.entities.NpcRespawnManager();
        mgr.scheduleRaw(net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld"), 0, 64, 0, copy, 2);
        assertEquals(1, mgr.getPendingCount());
        mgr.tick(null);
        assertEquals(1, mgr.getPendingCount());
        mgr.tick(null);
        assertEquals(0, mgr.getPendingCount());

        // Fly & Ranged fields round-trip + Kotlin .kts discovery in ScriptManager
        st.canFly = true;
        st.ranged = true;
        st.rangedDistance = 30.0F;
        st.rangedCooldown = 15;
        NpcState copy2 = st.copy();
        assertTrue(copy2.canFly);
        assertTrue(copy2.ranged);
        assertEquals(30.0F, copy2.rangedDistance, 1e-5F);
        assertEquals(15, copy2.rangedCooldown);

        Script kts = new Script();
        kts.setId("hello_kt.kts");
        kts.code = "val x = 1 + 1";
        assertTrue(Mappet.scripts.save("hello_kt.kts", kts));
        assertTrue(Mappet.scripts.getKeys().contains("hello_kt.kts"));
        assertNotNull(Mappet.scripts.load("hello_kt.kts"));
    }

    @Test
    void testFactionQuestDialogueUiAndNpcSerialization() {
        // Faction
        Faction f = new Faction();
        f.setId("guards");
        f.friendlyThreshold = 15;
        f.aggressiveThreshold = -10;
        assertEquals(FactionAttitude.FRIENDLY, f.get(20));
        assertEquals(FactionAttitude.PASSIVE, f.get(0));
        assertEquals(FactionAttitude.AGGRESSIVE, f.get(-15));

        // Quest
        Quest q = new Quest();
        q.setId("slay_zombies");
        q.title = "Slay Zombies";
        KillObjective ko = new KillObjective();
        ko.entityId = "minecraft:zombie";
        ko.count = 3;
        q.objectives.add(ko);
        q.objectives.add(new CollectObjective());
        q.objectives.add(new StateObjective());
        q.rewards.add(new ItemReward());
        q.rewards.add(new CommandReward());

        Quest qCopy = q.copy();
        assertEquals("Slay Zombies", qCopy.title);
        assertEquals(3, qCopy.objectives.size());
        assertEquals(2, qCopy.rewards.size());

        // Dialogue
        Dialogue d = new Dialogue();
        d.setId("intro");
        DialogueNode n = new DialogueNode();
        n.id = "start";
        n.message.text = "Hello ${hero}";
        d.nodes.put("start", n);
        Dialogue d2 = new Dialogue();
        d2.deserializeNBT(d.serializeNBT());
        assertEquals("Hello ${hero}", d2.getNode("start").message.text);

        // Script UI
        UI ui = new UI().title("Shop").background(true);
        ui.label("Welcome").rxy(10, 10);
        ui.button("Buy").id("buy_btn").rxy(10, 30).wh(80, 20);
        ui.textbox("1").id("amount").rxy(10, 60).wh(80, 20);
        UI ui2 = new UI();
        ui2.deserializeNBT(ui.serializeNBT());
        assertEquals("Shop", ui2.title);
        assertEquals(3, ui2.components.size());

        // NPC & Morph
        Npc npc = new Npc();
        npc.setId("blacksmith");
        NpcState st = npc.getState("default");
        st.name = "Blacksmith";
        st.morph.type = MorphData.MorphType.ENTITY;
        st.morph.entityId = "minecraft:iron_golem";
        st.morph.scale = 1.25F;
        st.patrol.add(new BlockPos(10, 64, -5));
        npc.states.put("default", st);
        assertTrue(Mappet.npcs.save("blacksmith", npc));

        Npc loadedNpc = Mappet.npcs.load("blacksmith");
        assertNotNull(loadedNpc);
        assertEquals("minecraft:iron_golem", loadedNpc.getState("default").morph.entityId);
        assertEquals(1.25F, loadedNpc.getState("default").morph.scale, 1e-5F);
        assertEquals(1, loadedNpc.getState("default").patrol.size());
    }
}
