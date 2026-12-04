package mchorse.mappet.network;

import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.crafting.CraftingRecipe;
import mchorse.mappet.api.crafting.CraftingTable;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.scripts.Script;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.client.MappetClientHandlers;
import mchorse.mappet.entities.EntityNpc;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.CompoundTag;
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
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(RequestDashboardPayload.TYPE, RequestDashboardPayload.STREAM_CODEC, MappetNetwork::handleRequestDashboard);
        registrar.playToClient(OpenDashboardPayload.TYPE, OpenDashboardPayload.STREAM_CODEC, MappetNetwork::handleOpenDashboard);

        registrar.playToServer(ContentActionPayload.TYPE, ContentActionPayload.STREAM_CODEC, MappetNetwork::handleContentAction);
        registrar.playToClient(ContentListPayload.TYPE, ContentListPayload.STREAM_CODEC, MappetNetwork::handleContentList);
        registrar.playToClient(ContentDataPayload.TYPE, ContentDataPayload.STREAM_CODEC, MappetNetwork::handleContentData);

        registrar.playToClient(OpenNpcEditorPayload.TYPE, OpenNpcEditorPayload.STREAM_CODEC, MappetNetwork::handleOpenNpcEditor);
        registrar.playToServer(SaveNpcEditorPayload.TYPE, SaveNpcEditorPayload.STREAM_CODEC, MappetNetwork::handleSaveNpcEditor);

        registrar.playToClient(OpenDialoguePayload.TYPE, OpenDialoguePayload.STREAM_CODEC, MappetNetwork::handleOpenDialogue);
        registrar.playToServer(DialogueReplyPayload.TYPE, DialogueReplyPayload.STREAM_CODEC, MappetNetwork::handleDialogueReply);

        registrar.playToClient(OpenScriptUIPayload.TYPE, OpenScriptUIPayload.STREAM_CODEC, MappetNetwork::handleOpenScriptUI);
        registrar.playToServer(ScriptUIActionPayload.TYPE, ScriptUIActionPayload.STREAM_CODEC, MappetNetwork::handleScriptUIAction);
        registrar.playToClient(CloseScreenPayload.TYPE, CloseScreenPayload.STREAM_CODEC, MappetNetwork::handleCloseScreen);

        registrar.playToServer(RequestQuestsPayload.TYPE, RequestQuestsPayload.STREAM_CODEC, MappetNetwork::handleRequestQuests);
        registrar.playToClient(OpenQuestsPayload.TYPE, OpenQuestsPayload.STREAM_CODEC, MappetNetwork::handleOpenQuests);

        registrar.playToClient(OpenCraftingPayload.TYPE, OpenCraftingPayload.STREAM_CODEC, MappetNetwork::handleOpenCrafting);
        registrar.playToServer(CraftRecipePayload.TYPE, CraftRecipePayload.STREAM_CODEC, MappetNetwork::handleCraftRecipe);

        registrar.playToClient(HudOverlayPayload.TYPE, HudOverlayPayload.STREAM_CODEC, MappetNetwork::handleHudOverlay);
    }

    /* Handlers */

    private static void handleRequestDashboard(RequestDashboardPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) return;
            List<String> scripts = Mappet.scripts != null ? new ArrayList<>(Mappet.scripts.getKeys()) : List.of();
            scripts.sort(String::compareToIgnoreCase);
            CompoundTag statesTag = Mappet.states != null ? Mappet.states.serializeNBT() : new CompoundTag();
            PacketDistributor.sendToPlayer(player, new OpenDashboardPayload(scripts, statesTag));
        });
    }

    private static void handleOpenDashboard(OpenDashboardPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.openDashboard(payload.scripts(), payload.states());
            }
        });
    }

    private static BaseManager<? extends AbstractData> getManagerForTab(String tab) {
        return switch (tab) {
            case "npcs" -> Mappet.npcs;
            case "quests" -> Mappet.quests;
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

            if ("scripts".equals(tab) && Mappet.scripts != null) {
                switch (payload.action()) {
                    case "list" -> {
                        List<String> list = new ArrayList<>(Mappet.scripts.getKeys());
                        list.sort(String::compareToIgnoreCase);
                        PacketDistributor.sendToPlayer(player, new ContentListPayload(tab, list));
                    }
                    case "load" -> {
                        Script s = Mappet.scripts.load(id);
                        String code = s != null ? s.code : "function main(c) {\n    c.send(\"Hello from Mappet 1.21.1!\");\n}\n";
                        PacketDistributor.sendToPlayer(player, new ContentDataPayload(tab, id, code));
                    }
                    case "save" -> {
                        Script s = new Script();
                        s.setId(id);
                        s.code = payload.content();
                        Mappet.scripts.save(id, s);
                        player.displayClientMessage(Component.literal("Saved script: " + id), true);
                    }
                    case "delete" -> {
                        Mappet.scripts.delete(id);
                        player.displayClientMessage(Component.literal("Deleted script: " + id), true);
                    }
                    case "exec" -> {
                        try {
                            Mappet.scripts.execute(id, "main", new DataContext(player));
                        } catch (Exception e) {
                            player.sendSystemMessage(Component.literal("Script error: " + e.getMessage()));
                        }
                    }
                }
                return;
            }

            BaseManager<? extends AbstractData> manager = getManagerForTab(tab);
            if (manager == null) return;

            switch (payload.action()) {
                case "list" -> {
                    List<String> list = new ArrayList<>(manager.getKeys());
                    list.sort(String::compareToIgnoreCase);
                    PacketDistributor.sendToPlayer(player, new ContentListPayload(tab, list));
                }
                case "load" -> {
                    AbstractData data = manager.load(id);
                    CompoundTag tag = data != null ? data.serializeNBT() : manager.create(id, new CompoundTag()).serializeNBT();
                    PacketDistributor.sendToPlayer(player, new ContentDataPayload(tab, id, NBTToJsonLike.toJsonLike(tag)));
                }
                case "save" -> {
                    try {
                        CompoundTag tag = NBTToJsonLike.parse(payload.content());
                        manager.save(id, tag);
                        player.displayClientMessage(Component.literal("Saved " + tab + ": " + id), true);
                    } catch (Exception e) {
                        player.sendSystemMessage(Component.literal("Parse error: " + e.getMessage()));
                    }
                }
                case "delete" -> {
                    manager.delete(id);
                    player.displayClientMessage(Component.literal("Deleted " + tab + ": " + id), true);
                }
                case "exec" -> {
                    if ("events".equals(tab) && Mappet.events != null) {
                        Mappet.events.execute(id, new DataContext(player));
                    } else if ("npcs".equals(tab) && Mappet.npcs != null) {
                        EntityNpc npcEntity = MappetRegistries.NPC_ENTITY.get().create(player.serverLevel());
                        if (npcEntity != null) {
                            Npc preset = Mappet.npcs.load(id);
                            if (preset != null) npcEntity.setState(preset.getState("default"));
                            npcEntity.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
                            player.serverLevel().addFreshEntity(npcEntity);
                        }
                    }
                }
            }
        });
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
                MappetClientHandlers.openDialogue(payload.speaker(), payload.text(), payload.color(), payload.closable(), payload.replies());
            }
        });
    }

    private static void handleDialogueReply(DialogueReplyPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && Mappet.dialogues != null) {
                if (payload.index() < 0) Mappet.dialogues.close(player);
                else Mappet.dialogues.pickReply(player, payload.index());
            }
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

    public record RequestDashboardPayload() implements CustomPacketPayload {
        public static final Type<RequestDashboardPayload> TYPE = new Type<>(Mappet.id("request_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, RequestDashboardPayload> STREAM_CODEC = StreamCodec.unit(new RequestDashboardPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenDashboardPayload(List<String> scripts, CompoundTag states) implements CustomPacketPayload {
        public static final Type<OpenDashboardPayload> TYPE = new Type<>(Mappet.id("open_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, OpenDashboardPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenDashboardPayload::scripts,
                ByteBufCodecs.COMPOUND_TAG, OpenDashboardPayload::states,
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

    public record OpenDialoguePayload(String dialogueId, String speaker, String text, int color, boolean closable, List<String> replies) implements CustomPacketPayload {
        public static final Type<OpenDialoguePayload> TYPE = new Type<>(Mappet.id("open_dialogue"));
        public static final StreamCodec<FriendlyByteBuf, OpenDialoguePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, OpenDialoguePayload::dialogueId,
                ByteBufCodecs.STRING_UTF8, OpenDialoguePayload::speaker,
                ByteBufCodecs.STRING_UTF8, OpenDialoguePayload::text,
                ByteBufCodecs.INT, OpenDialoguePayload::color,
                ByteBufCodecs.BOOL, OpenDialoguePayload::closable,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenDialoguePayload::replies,
                OpenDialoguePayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record DialogueReplyPayload(int index) implements CustomPacketPayload {
        public static final Type<DialogueReplyPayload> TYPE = new Type<>(Mappet.id("dialogue_reply"));
        public static final StreamCodec<FriendlyByteBuf, DialogueReplyPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, DialogueReplyPayload::index,
                DialogueReplyPayload::new
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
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
