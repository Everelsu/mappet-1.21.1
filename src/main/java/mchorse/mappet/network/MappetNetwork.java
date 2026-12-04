package mchorse.mappet.network;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.scripts.Script;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.client.MappetClientHandlers;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.loading.FMLEnvironment;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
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

        registrar.playToServer(
                RequestDashboardPayload.TYPE,
                RequestDashboardPayload.STREAM_CODEC,
                MappetNetwork::handleRequestDashboard
        );
        registrar.playToClient(
                OpenDashboardPayload.TYPE,
                OpenDashboardPayload.STREAM_CODEC,
                MappetNetwork::handleOpenDashboard
        );
        registrar.playToServer(
                ScriptActionPayload.TYPE,
                ScriptActionPayload.STREAM_CODEC,
                MappetNetwork::handleScriptAction
        );
        registrar.playToClient(
                ScriptContentPayload.TYPE,
                ScriptContentPayload.STREAM_CODEC,
                MappetNetwork::handleScriptContent
        );
    }

    /* Handlers */

    private static void handleRequestDashboard(RequestDashboardPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) {
                return;
            }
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

    private static void handleScriptAction(ScriptActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !player.hasPermissions(2) || Mappet.scripts == null) {
                return;
            }
            String id = payload.scriptId();
            switch (payload.action()) {
                case "load" -> {
                    Script s = Mappet.scripts.load(id);
                    String code = s != null ? s.code : "function main(c) {\n    c.send(\"Hello from Mappet 1.21.1!\");\n}\n";
                    PacketDistributor.sendToPlayer(player, new ScriptContentPayload(id, code));
                }
                case "save" -> {
                    Script s = new Script();
                    s.setId(id);
                    s.code = payload.code();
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
        });
    }

    private static void handleScriptContent(ScriptContentPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.receiveScriptContent(payload.scriptId(), payload.code());
            }
        });
    }

    /* Payload Records */

    public record RequestDashboardPayload() implements CustomPacketPayload {
        public static final Type<RequestDashboardPayload> TYPE = new Type<>(Mappet.id("request_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, RequestDashboardPayload> STREAM_CODEC =
                StreamCodec.unit(new RequestDashboardPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OpenDashboardPayload(List<String> scripts, CompoundTag states) implements CustomPacketPayload {
        public static final Type<OpenDashboardPayload> TYPE = new Type<>(Mappet.id("open_dashboard"));
        public static final StreamCodec<FriendlyByteBuf, OpenDashboardPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), OpenDashboardPayload::scripts,
                ByteBufCodecs.COMPOUND_TAG, OpenDashboardPayload::states,
                OpenDashboardPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ScriptActionPayload(String action, String scriptId, String code) implements CustomPacketPayload {
        public static final Type<ScriptActionPayload> TYPE = new Type<>(Mappet.id("script_action"));
        public static final StreamCodec<FriendlyByteBuf, ScriptActionPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ScriptActionPayload::action,
                ByteBufCodecs.STRING_UTF8, ScriptActionPayload::scriptId,
                ByteBufCodecs.STRING_UTF8, ScriptActionPayload::code,
                ScriptActionPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ScriptContentPayload(String scriptId, String code) implements CustomPacketPayload {
        public static final Type<ScriptContentPayload> TYPE = new Type<>(Mappet.id("script_content"));
        public static final StreamCodec<FriendlyByteBuf, ScriptContentPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ScriptContentPayload::scriptId,
                ByteBufCodecs.STRING_UTF8, ScriptContentPayload::code,
                ScriptContentPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
