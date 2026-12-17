package mchorse.mappet.network;

import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.crafting.CraftingRecipe;
import mchorse.mappet.api.crafting.CraftingTable;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.scripts.Script;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.manager.FolderManager;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.client.MappetClientHandlers;
import mchorse.mappet.entities.EntityNpc;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge 1.21.1 CustomPacketPayload networking layer for Mappet.
 */
public class MappetNetwork {
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(MappetNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("6");

        BlockEditorNetwork.register(registrar);
        registrar.playToServer(RequestMapLogPayload.TYPE, RequestMapLogPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.hasPermissions(2) && Mappet.mapLog != null) {
                PacketDistributor.sendToPlayer(player, new MapLogPayload(Mappet.mapLog.snapshot()));
            }
        });
        registrar.playToClient(MapLogPayload.TYPE, MapLogPayload.CODEC, (payload, context) -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.receiveMapLog(payload.tag());
        });
        registrar.playToServer(RequestDashboardPayload.TYPE, RequestDashboardPayload.STREAM_CODEC, MappetNetwork::handleRequestDashboard);
        registrar.playToClient(OpenDashboardPayload.TYPE, OpenDashboardPayload.STREAM_CODEC, MappetNetwork::handleOpenDashboard);

        registrar.playToServer(ContentActionPayload.TYPE, ContentActionPayload.STREAM_CODEC, MappetNetwork::handleContentAction);
        registrar.playToClient(ContentListPayload.TYPE, ContentListPayload.STREAM_CODEC, MappetNetwork::handleContentList);
        registrar.playToClient(ContentDataPayload.TYPE, ContentDataPayload.STREAM_CODEC, MappetNetwork::handleContentData);

        registrar.playToClient(OpenNpcEditorPayload.TYPE, OpenNpcEditorPayload.STREAM_CODEC, MappetNetwork::handleOpenNpcEditor);
        registrar.playToServer(SaveNpcEditorPayload.TYPE, SaveNpcEditorPayload.STREAM_CODEC, MappetNetwork::handleSaveNpcEditor);

        registrar.playToClient(OpenDialoguePayload.TYPE, OpenDialoguePayload.STREAM_CODEC, MappetNetwork::handleOpenDialogue);
        registrar.playToServer(DialogueReplyPayload.TYPE, DialogueReplyPayload.STREAM_CODEC, MappetNetwork::handleDialogueReply);
        registrar.playToClient(CloseDialoguePayload.TYPE, CloseDialoguePayload.STREAM_CODEC, MappetNetwork::handleCloseDialogue);

        registrar.playToClient(OpenScriptUIPayload.TYPE, OpenScriptUIPayload.STREAM_CODEC, MappetNetwork::handleOpenScriptUI);
        registrar.playToServer(ScriptUIActionPayload.TYPE, ScriptUIActionPayload.STREAM_CODEC, MappetNetwork::handleScriptUIAction);
        registrar.playToClient(CloseScreenPayload.TYPE, CloseScreenPayload.STREAM_CODEC, MappetNetwork::handleCloseScreen);

        registrar.playToServer(RequestQuestsPayload.TYPE, RequestQuestsPayload.STREAM_CODEC, MappetNetwork::handleRequestQuests);
        registrar.playToClient(OpenQuestsPayload.TYPE, OpenQuestsPayload.STREAM_CODEC, MappetNetwork::handleOpenQuests);

        registrar.playToClient(OpenCraftingPayload.TYPE, OpenCraftingPayload.STREAM_CODEC, MappetNetwork::handleOpenCrafting);
        registrar.playToServer(CraftRecipePayload.TYPE, CraftRecipePayload.STREAM_CODEC, MappetNetwork::handleCraftRecipe);

        registrar.playToClient(ModelSelectionPayload.TYPE, ModelSelectionPayload.CODEC, (payload, context) -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.receiveModelSelection(payload);
        });
        registrar.playToClient(HudScenePayload.TYPE, HudScenePayload.CODEC, (payload, context) -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.receiveHudScene(payload);
        });
        registrar.playToClient(HudOverlayPayload.TYPE, HudOverlayPayload.STREAM_CODEC, MappetNetwork::handleHudOverlay);
    }

    /* Handlers */

    private static void handleRequestDashboard(RequestDashboardPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) openDashboard(player);
        });
    }

    public static int openDashboard(ServerPlayer player) {
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("mappet.editor.permission"), true);
            return 0;
        }
        CompoundTag statesTag = Mappet.states != null ? Mappet.states.serializeNBT() : new CompoundTag();
        CompoundTag triggers = Mappet.settings != null
                ? Mappet.settings.serializeNBT().getCompound("Triggers") : new CompoundTag();
        PacketDistributor.sendToPlayer(player, new OpenDashboardPayload(statesTag, triggers));
        return 1;
    }

    private static void handleOpenDashboard(OpenDashboardPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.openDashboard(payload.states(), payload.triggers());
            }
        });
    }

    private static BaseManager<? extends AbstractData> getManagerForTab(String tab) {
        return switch (tab) {
            case "npcs" -> Mappet.npcs;
            case "quests" -> Mappet.quests;
            case "chains" -> Mappet.chains;
            case "huds" -> Mappet.huds;
            case "dialogues" -> Mappet.dialogues;
            case "factions" -> Mappet.factions;
            case "events" -> Mappet.events;
            case "crafting" -> Mappet.crafting;
            default -> null;
        };
    }

    private static void handleContentAction(ContentActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) return;
            String tab = payload.tab();
            String id = payload.id();

            try {
                switch (tab) {
                    case "states" -> handleStates(player, payload);
                    case "settings" -> handleSettings(player, payload);
                    case "regions", "condition_models" -> BlockEditorNetwork.handleDirectory(player, tab, payload.action(), id);
                    default -> handleDashboardContent(player, payload);
                }
            } catch (Exception exception) {
                Mappet.LOGGER.warn("Mappet dashboard action failed: {}", exception.getMessage());
                if (Mappet.mapLog != null) Mappet.mapLog.warning("Editor: " + exception.getMessage());
                player.sendSystemMessage(Component.translatable("mappet.dashboard.error", exception.getMessage()));
            }
        });
    }

    private static void handleStates(ServerPlayer player, ContentActionPayload payload) throws Exception {
        States states = Mappet.states;
        if (!payload.id().equals("~")) {
            ServerPlayer target = player.getServer().getPlayerList().getPlayerByName(payload.id());
            states = target == null ? null : MappetAttachments.getStates(target);
        }
        if (states == null) return;

        CompoundTag response = new CompoundTag();
        if (payload.action().equals("save")) {
            CompoundTag change = NBTToJsonLike.parse(payload.content());
            String previous = change.getString("Previous");
            String key = change.getString("Key");
            if (!key.isEmpty()) {
                Tag value = change.get("Value");
                if (!(value instanceof NumericTag || value instanceof StringTag)) {
                    throw new IllegalArgumentException("Expected a numeric, boolean or string state");
                }
                if (!key.equals(previous) && states.has(key)) {
                    throw new IllegalArgumentException("State already exists");
                }
                States entry = new States();
                CompoundTag tag = new CompoundTag();
                tag.put(key, value);
                entry.deserializeNBT(tag);
                states.values.putAll(entry.values);
            }
            if (!previous.equals(key) && !previous.isEmpty()) states.reset(previous);
            if (payload.id().equals("~")) states.save();
            response.putString("Selected", key);
        } else if (!payload.action().equals("load")) return;

        response.put("Values", states.serializeNBT());
        sendContent(player, "states", payload.id(), response);
    }

    private static void handleSettings(ServerPlayer player, ContentActionPayload payload) throws Exception {
        if (Mappet.settings == null) return;
        if (payload.action().equals("save")) {
            Trigger destination = Mappet.settings.triggers.get(payload.id());
            if (destination == null) return;
            CompoundTag tag = NBTToJsonLike.parse(payload.content());
            if (!(tag.get("Blocks") instanceof ListTag)) throw new IllegalArgumentException("Expected trigger blocks");
            // Decode into a temporary trigger before replacing the one used by gameplay events.
            Trigger replacement = new Trigger();
            replacement.deserializeNBT(tag);
            if (replacement.blocks.size() != tag.getList("Blocks", Tag.TAG_COMPOUND).size()) {
                throw new IllegalArgumentException("Unknown trigger block");
            }
            Mappet.settings.triggers.put(payload.id(), replacement);
            Mappet.settings.save();
        } else if (!payload.action().equals("load")) return;

        sendContent(player, "settings", "", Mappet.settings.serializeNBT().getCompound("Triggers"));
    }

    private static void handleDashboardContent(ServerPlayer player, ContentActionPayload payload) throws Exception {
        String tab = payload.tab();
        boolean script = tab.equals("scripts");
        BaseManager<? extends AbstractData> manager = getManagerForTab(tab);
        FolderManager<?> folder = script ? Mappet.scripts : manager;
        if (folder == null) return;

        String id = payload.id();
        if (!payload.action().equals("list") && folder.getFile(id) == null) {
            throw new IllegalArgumentException("Invalid content name");
        }
        switch (payload.action()) {
            case "list" -> sendContentList(player, tab, folder);
            case "load" -> sendDocument(player, tab, id, script, manager);
            case "new", "create", "save" -> {
                boolean creating = !payload.action().equals("save");
                if (creating && folder.exists(id)) throw new IllegalArgumentException("Content already exists: " + id);
                boolean defaults = payload.action().equals("new");
                boolean saved;
                if (script) {
                    Script data = new Script();
                    data.setId(id);
                    data.code = defaults ? DEFAULT_SCRIPT : payload.content();
                    saved = Mappet.scripts.save(id, data);
                } else {
                    CompoundTag tag = defaults ? manager.create(id, new CompoundTag()).serializeNBT()
                            : NBTToJsonLike.parse(payload.content());
                    saved = manager.save(id, tag);
                }
                if (!saved) throw new IllegalStateException("Could not save " + id);
                sendContentList(player, tab, folder);
                if (creating) sendDocument(player, tab, id, script, manager);
            }
            case "rename" -> {
                String name = payload.content();
                if (folder.getFile(name) == null || folder.exists(name) || !folder.rename(id, name)) {
                    throw new IllegalArgumentException("Could not rename " + id + " to " + name);
                }
                sendContentList(player, tab, folder);
                sendDocument(player, tab, name, script, manager);
            }
            case "delete" -> {
                if (!folder.delete(id)) throw new IllegalStateException("Could not delete " + id);
                sendContentList(player, tab, folder);
            }
            case "exec" -> {
                if (script) {
                    Mappet.scripts.execute(id, "main", new DataContext(player));
                } else if (tab.equals("events")) {
                    Mappet.events.execute(id, new DataContext(player));
                } else if (tab.equals("huds")) {
                    Mappet.huds.setup(player, id, true);
                } else if (tab.equals("dialogues")) {
                    Mappet.dialogues.open(player, id, new DataContext(player));
                } else if (tab.equals("crafting")) {
                    CraftingTable table = Mappet.crafting.load(id);
                    if (table != null) PacketDistributor.sendToPlayer(player, new OpenCraftingPayload(id, table.serializeNBT()));
                } else if (tab.equals("quests")) {
                    MappetAttachments.getQuests(player).add(Mappet.quests.load(id), player);
                } else if (tab.equals("npcs")) {
                    Npc preset = Mappet.npcs.load(id);
                    if (preset == null) return;
                    EntityNpc npc = MappetRegistries.NPC_ENTITY.get().create(player.serverLevel());
                    if (npc != null) {
                        npc.setState(preset.getState("default"));
                        npc.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
                        player.serverLevel().addFreshEntity(npc);
                    }
                }
            }
        }
    }

    private static final String DEFAULT_SCRIPT = "function main(c)\n{\n    // Code...\n    var s = c.getSubject();\n}";

    private static void sendContentList(ServerPlayer player, String tab, FolderManager<?> folder) {
        List<String> list = new ArrayList<>(folder.getKeys());
        list.sort(String::compareToIgnoreCase);
        PacketDistributor.sendToPlayer(player, new ContentListPayload(tab, list));
    }

    private static void sendContent(ServerPlayer player, String tab, String id, CompoundTag tag) {
        PacketDistributor.sendToPlayer(player, new ContentDataPayload(tab, id, NBTToJsonLike.toJsonLike(tag)));
    }

    private static void sendDocument(ServerPlayer player, String tab, String id, boolean script,
                                     BaseManager<? extends AbstractData> manager) throws Exception {
        if (script) {
            Script data = Mappet.scripts.load(id);
            PacketDistributor.sendToPlayer(player, new ContentDataPayload(tab, id, data == null ? DEFAULT_SCRIPT : data.code));
        } else {
            CompoundTag data = manager.loadDocument(id);
            sendContent(player, tab, id, data == null ? manager.create(id, new CompoundTag()).serializeNBT() : data);
        }
    }

    private static void handleContentList(ContentListPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.receiveContentList(payload.tab(), payload.list());
            }
        });
    }

    private static void handleContentData(ContentDataPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.receiveContentData(payload.tab(), payload.id(), payload.content());
            }
        });
    }

    private static void handleOpenNpcEditor(OpenNpcEditorPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.openNpcEditor(payload.entityId(), payload.stateTag());
            }
        });
    }

    private static void handleSaveNpcEditor(SaveNpcEditorPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) return;
            Entity entity = player.serverLevel().getEntity(payload.entityId());
            if (entity instanceof EntityNpc npc) {
                NpcState state = new NpcState();
                state.deserializeNBT(payload.stateTag());
                npc.setState(state);
                player.displayClientMessage(Component.literal("Updated NPC #" + payload.entityId()), true);
            }
        });
    }

    private static void handleOpenDialogue(OpenDialoguePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.openDialogue(payload.page(), payload.speaker(), payload.text(), payload.color(), payload.closable(), payload.replies());
            }
        });
    }

    private static void handleDialogueReply(DialogueReplyPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && Mappet.dialogues != null) {
                Mappet.dialogues.pickReply(player, payload.page(), payload.index());
            }
        });
    }

    private static void handleCloseDialogue(CloseDialoguePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.closeDialogue(payload.page());
        });
    }

    private static void handleOpenScriptUI(OpenScriptUIPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.openScriptUI(payload.uiTag());
        });
    }

    private static void handleScriptUIAction(ScriptUIActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && Mappet.uis != null) {
                Mappet.uis.handleInteraction(player, payload.componentId(), payload.data());
            }
        });
    }

    private static void handleCloseScreen(CloseScreenPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.closeScreen();
        });
    }

    private static void handleRequestQuests(RequestQuestsPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                DataContext context = new DataContext(player);
                if (Mappet.settings != null) Mappet.settings.getTrigger("player_journal").trigger(context);
                if (context.isCanceled()) return;
                PacketDistributor.sendToPlayer(player, new OpenQuestsPayload(MappetAttachments.getQuests(player).serializeNBT()));
            }
        });
    }

    private static void handleOpenQuests(OpenQuestsPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.openQuests(payload.questsTag());
        });
    }

    private static void handleOpenCrafting(OpenCraftingPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) MappetClientHandlers.openCrafting(payload.tableId(), payload.tableTag());
        });
    }

    private static void handleCraftRecipe(CraftRecipePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || Mappet.crafting == null) return;
            CraftingTable table = Mappet.crafting.load(payload.tableId());
            if (table != null && payload.index() >= 0 && payload.index() < table.recipes.size()) {
                CraftingRecipe recipe = table.recipes.get(payload.index());
                if (recipe.craft(player)) {
                    player.displayClientMessage(Component.literal("Crafted: " + recipe.title), true);
                } else {
                    player.displayClientMessage(Component.literal("Missing ingredients!"), true);
                }
            }
        });
    }

    private static void handleHudOverlay(HudOverlayPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.updateHud(payload.remove(), payload.id(), payload.text(), payload.x(), payload.y(), payload.color(), payload.background());
            }
        });
    }

    /* Payload Records */

    public record RequestMapLogPayload() implements CustomPacketPayload {
        static final Type<RequestMapLogPayload> TYPE = new Type<>(Mappet.id("request_map_log"));
        static final StreamCodec<FriendlyByteBuf, RequestMapLogPayload> CODEC = StreamCodec.unit(new RequestMapLogPayload());
        @Override public Type<RequestMapLogPayload> type() { return TYPE; }
    }

    public record MapLogPayload(CompoundTag tag) implements CustomPacketPayload {
        static final Type<MapLogPayload> TYPE = new Type<>(Mappet.id("map_log"));
        static final StreamCodec<FriendlyByteBuf, MapLogPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, MapLogPayload::tag, MapLogPayload::new);
        @Override public Type<MapLogPayload> type() { return TYPE; }
    }

    public record RequestDashboardPayload() implements CustomPacketPayload {
        public static final Type<RequestDashboardPayload> TYPE = new Type<>(Mappet.id("request_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, RequestDashboardPayload> STREAM_CODEC = StreamCodec.unit(new RequestDashboardPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenDashboardPayload(CompoundTag states, CompoundTag triggers) implements CustomPacketPayload {
        public static final Type<OpenDashboardPayload> TYPE = new Type<>(Mappet.id("open_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, OpenDashboardPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, OpenDashboardPayload::states,
                ByteBufCodecs.COMPOUND_TAG, OpenDashboardPayload::triggers,
                OpenDashboardPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ContentActionPayload(String tab, String action, String id, String content) implements CustomPacketPayload {
        public static final Type<ContentActionPayload> TYPE = new Type<>(Mappet.id("content_action"));
        public static final StreamCodec<FriendlyByteBuf, ContentActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ContentActionPayload::tab,
                ByteBufCodecs.STRING_UTF8, ContentActionPayload::action,
                ByteBufCodecs.STRING_UTF8, ContentActionPayload::id,
                ByteBufCodecs.STRING_UTF8, ContentActionPayload::content,
                ContentActionPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ContentListPayload(String tab, List<String> list) implements CustomPacketPayload {
        public static final Type<ContentListPayload> TYPE = new Type<>(Mappet.id("content_list"));
        public static final StreamCodec<FriendlyByteBuf, ContentListPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ContentListPayload::tab,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ContentListPayload::list,
                ContentListPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ContentDataPayload(String tab, String id, String content) implements CustomPacketPayload {
        public static final Type<ContentDataPayload> TYPE = new Type<>(Mappet.id("content_data"));
        public static final StreamCodec<FriendlyByteBuf, ContentDataPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ContentDataPayload::tab,
                ByteBufCodecs.STRING_UTF8, ContentDataPayload::id,
                ByteBufCodecs.STRING_UTF8, ContentDataPayload::content,
                ContentDataPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenNpcEditorPayload(int entityId, CompoundTag stateTag) implements CustomPacketPayload {
        public static final Type<OpenNpcEditorPayload> TYPE = new Type<>(Mappet.id("open_npc_editor"));
        public static final StreamCodec<FriendlyByteBuf, OpenNpcEditorPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, OpenNpcEditorPayload::entityId,
                ByteBufCodecs.COMPOUND_TAG, OpenNpcEditorPayload::stateTag,
                OpenNpcEditorPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SaveNpcEditorPayload(int entityId, CompoundTag stateTag) implements CustomPacketPayload {
        public static final Type<SaveNpcEditorPayload> TYPE = new Type<>(Mappet.id("save_npc_editor"));
        public static final StreamCodec<FriendlyByteBuf, SaveNpcEditorPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, SaveNpcEditorPayload::entityId,
                ByteBufCodecs.COMPOUND_TAG, SaveNpcEditorPayload::stateTag,
                SaveNpcEditorPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenDialoguePayload(int page, String speaker, String text, int color, boolean closable, List<String> replies) implements CustomPacketPayload {
        public static final Type<OpenDialoguePayload> TYPE = new Type<>(Mappet.id("open_dialogue"));
        public static final StreamCodec<FriendlyByteBuf, OpenDialoguePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, OpenDialoguePayload::page,
                ByteBufCodecs.STRING_UTF8, OpenDialoguePayload::speaker,
                ByteBufCodecs.STRING_UTF8, OpenDialoguePayload::text,
                ByteBufCodecs.INT, OpenDialoguePayload::color,
                ByteBufCodecs.BOOL, OpenDialoguePayload::closable,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenDialoguePayload::replies,
                OpenDialoguePayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record DialogueReplyPayload(int page, int index) implements CustomPacketPayload {
        public static final Type<DialogueReplyPayload> TYPE = new Type<>(Mappet.id("dialogue_reply"));
        public static final StreamCodec<FriendlyByteBuf, DialogueReplyPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, DialogueReplyPayload::page,
                ByteBufCodecs.INT, DialogueReplyPayload::index,
                DialogueReplyPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CloseDialoguePayload(int page) implements CustomPacketPayload {
        public static final Type<CloseDialoguePayload> TYPE = new Type<>(Mappet.id("close_dialogue"));
        public static final StreamCodec<FriendlyByteBuf, CloseDialoguePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, CloseDialoguePayload::page, CloseDialoguePayload::new);

        @Override public Type<CloseDialoguePayload> type() { return TYPE; }
    }

    public record OpenScriptUIPayload(CompoundTag uiTag) implements CustomPacketPayload {
        public static final Type<OpenScriptUIPayload> TYPE = new Type<>(Mappet.id("open_script_ui"));
        public static final StreamCodec<FriendlyByteBuf, OpenScriptUIPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, OpenScriptUIPayload::uiTag,
                OpenScriptUIPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ScriptUIActionPayload(String componentId, CompoundTag data) implements CustomPacketPayload {
        public static final Type<ScriptUIActionPayload> TYPE = new Type<>(Mappet.id("script_ui_action"));
        public static final StreamCodec<FriendlyByteBuf, ScriptUIActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ScriptUIActionPayload::componentId,
                ByteBufCodecs.COMPOUND_TAG, ScriptUIActionPayload::data,
                ScriptUIActionPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CloseScreenPayload() implements CustomPacketPayload {
        public static final Type<CloseScreenPayload> TYPE = new Type<>(Mappet.id("close_screen"));
        public static final StreamCodec<FriendlyByteBuf, CloseScreenPayload> STREAM_CODEC = StreamCodec.unit(new CloseScreenPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RequestQuestsPayload() implements CustomPacketPayload {
        public static final Type<RequestQuestsPayload> TYPE = new Type<>(Mappet.id("request_quests"));
        public static final StreamCodec<FriendlyByteBuf, RequestQuestsPayload> STREAM_CODEC = StreamCodec.unit(new RequestQuestsPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenQuestsPayload(CompoundTag questsTag) implements CustomPacketPayload {
        public static final Type<OpenQuestsPayload> TYPE = new Type<>(Mappet.id("open_quests"));
        public static final StreamCodec<FriendlyByteBuf, OpenQuestsPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, OpenQuestsPayload::questsTag,
                OpenQuestsPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenCraftingPayload(String tableId, CompoundTag tableTag) implements CustomPacketPayload {
        public static final Type<OpenCraftingPayload> TYPE = new Type<>(Mappet.id("open_crafting"));
        public static final StreamCodec<FriendlyByteBuf, OpenCraftingPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, OpenCraftingPayload::tableId,
                ByteBufCodecs.COMPOUND_TAG, OpenCraftingPayload::tableTag,
                OpenCraftingPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CraftRecipePayload(String tableId, int index) implements CustomPacketPayload {
        public static final Type<CraftRecipePayload> TYPE = new Type<>(Mappet.id("craft_recipe"));
        public static final StreamCodec<FriendlyByteBuf, CraftRecipePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, CraftRecipePayload::tableId,
                ByteBufCodecs.INT, CraftRecipePayload::index,
                CraftRecipePayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ModelSelectionPayload(ResourceLocation dimension, BlockPos pos, int selected) implements CustomPacketPayload {
        static final Type<ModelSelectionPayload> TYPE = new Type<>(Mappet.id("model_selection"));
        static final StreamCodec<FriendlyByteBuf, ModelSelectionPayload> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, ModelSelectionPayload::dimension, BlockPos.STREAM_CODEC, ModelSelectionPayload::pos,
                ByteBufCodecs.VAR_INT, ModelSelectionPayload::selected, ModelSelectionPayload::new);
        @Override public Type<ModelSelectionPayload> type() { return TYPE; }
    }

    public record HudScenePayload(String action, String id, int index, CompoundTag data) implements CustomPacketPayload {
        static final Type<HudScenePayload> TYPE = new Type<>(Mappet.id("hud_scene"));
        static final StreamCodec<FriendlyByteBuf, HudScenePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, HudScenePayload::action, ByteBufCodecs.STRING_UTF8, HudScenePayload::id,
                ByteBufCodecs.INT, HudScenePayload::index, ByteBufCodecs.COMPOUND_TAG, HudScenePayload::data, HudScenePayload::new);
        @Override public Type<HudScenePayload> type() { return TYPE; }
    }

    public record HudOverlayPayload(boolean remove, String id, String text, int x, int y, int color, int background) implements CustomPacketPayload {
        public static final Type<HudOverlayPayload> TYPE = new Type<>(Mappet.id("hud_overlay"));
        public static final StreamCodec<FriendlyByteBuf, HudOverlayPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBoolean(p.remove());
                    buf.writeUtf(p.id());
                    buf.writeUtf(p.text());
                    buf.writeInt(p.x());
                    buf.writeInt(p.y());
                    buf.writeInt(p.color());
                    buf.writeInt(p.background());
                },
                buf -> new HudOverlayPayload(
                        buf.readBoolean(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt(),
                        buf.readInt()
                )
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
