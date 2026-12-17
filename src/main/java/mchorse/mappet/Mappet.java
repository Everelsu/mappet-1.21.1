package mchorse.mappet;

import com.mojang.logging.LogUtils;
import mchorse.mappet.api.crafting.CraftingManager;
import mchorse.mappet.api.dialogues.DialogueManager;
import mchorse.mappet.api.events.EventManager;
import mchorse.mappet.api.expressions.ExpressionManager;
import mchorse.mappet.api.factions.FactionManager;
import mchorse.mappet.api.misc.ServerSettings;
import mchorse.mappet.api.logs.MapLog;
import mchorse.mappet.api.huds.HudSceneManager;
import mchorse.mappet.api.npcs.NpcManager;
import mchorse.mappet.api.quests.QuestManager;
import mchorse.mappet.api.quests.QuestChainManager;
import mchorse.mappet.api.scripts.ScriptManager;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.ui.UIManager;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.commands.MappetCommands;
import mchorse.mappet.events.MappetEventHandler;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.io.File;

/**
 * Mappet mod entrypoint for Minecraft 1.21.1 (NeoForge).
 */
@Mod(Mappet.MOD_ID)
public class Mappet {
    public static final String MOD_ID = "mappet";
    public static final Logger LOGGER = LogUtils.getLogger();

    /* World-scoped runtime managers */
    public static States states;
    public static ExpressionManager expressions;
    public static ScriptManager scripts;
    public static NpcManager npcs;
    public static FactionManager factions;
    public static QuestManager quests;
    public static QuestChainManager chains;
    public static DialogueManager dialogues;
    public static CraftingManager crafting;
    public static EventManager events;
    public static UIManager uis;
    public static ServerSettings settings;
    public static MapLog mapLog;
    public static HudSceneManager huds;
    public static mchorse.mappet.api.data.DataManager data;
    public static mchorse.mappet.api.schematics.SchematicManager schematics;
    public static mchorse.mappet.entities.NpcRespawnManager npcRespawns;

    public Mappet(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Initializing Mappet for NeoForge 1.21.1");

        modContainer.registerConfig(ModConfig.Type.COMMON, MappetConfig.SPEC);
        MappetAttachments.ATTACHMENTS.register(modEventBus);
        MappetRegistries.register(modEventBus);
        MappetNetwork.register(modEventBus);

        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.register(new MappetEventHandler());
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        File worldDir = event.getServer().getWorldPath(LevelResource.ROOT).toFile();
        File mappetDir = new File(worldDir, MOD_ID);
        mappetDir.mkdirs();

        mapLog = new MapLog();
        states = new States(new File(mappetDir, "states.json"));
        states.load();

        expressions = new ExpressionManager();
        scripts = new ScriptManager(new File(mappetDir, "scripts"));
        npcs = new NpcManager(new File(mappetDir, "npcs"));
        factions = new FactionManager(new File(mappetDir, "factions"));
        quests = new QuestManager(new File(mappetDir, "quests"));
        chains = new QuestChainManager(new File(mappetDir, "chains"));
        huds = new HudSceneManager(new File(mappetDir, "huds"));
        dialogues = new DialogueManager(new File(mappetDir, "dialogues"));
        crafting = new CraftingManager(new File(mappetDir, "crafting"));
        events = new EventManager(new File(mappetDir, "events"));
        data = new mchorse.mappet.api.data.DataManager(new File(mappetDir, "data"));
        schematics = new mchorse.mappet.api.schematics.SchematicManager(new File(mappetDir, "schematics"));
        npcRespawns = new mchorse.mappet.entities.NpcRespawnManager();
        uis = new UIManager();
        settings = new ServerSettings(new File(mappetDir, "settings.json"));
        settings.load();
        settings.getTrigger("server_load").trigger(new DataContext(event.getServer()));

        LOGGER.info("Loaded Mappet world data from {}", mappetDir.getAbsolutePath());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        if (states != null) {
            states.save();
        }
        if (settings != null) {
            settings.save();
        }
        if (scripts != null) {
            scripts.clearScheduled();
        }

        states = null;
        expressions = null;
        scripts = null;
        npcs = null;
        factions = null;
        quests = null;
        chains = null;
        dialogues = null;
        crafting = null;
        events = null;
        data = null;
        schematics = null;
        uis = null;
        settings = null;
        mapLog = null;
        huds = null;
    }

    private void onServerTick(ServerTickEvent.Post event) {
        if (scripts != null) {
            scripts.tick();
        }
        if (npcRespawns != null) {
            npcRespawns.tick(event.getServer());
        }
        if (settings != null) {
            Trigger trigger = settings.getTrigger("server_tick");
            if (!trigger.isEmpty()) trigger.trigger(new DataContext(event.getServer()));
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MappetCommands.register(event.getDispatcher());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
