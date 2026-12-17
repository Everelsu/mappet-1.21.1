package mchorse.mappet.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Full Brigadier command tree for `/mp` in Minecraft 1.21.1.
 */
public class MappetCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mappet").executes(context ->
                mchorse.mappet.network.MappetNetwork.openDashboard(context.getSource().getPlayerOrException())));
        dispatcher.register(Commands.literal("mp")
                .requires(source -> source.hasPermission(2))
                .then(HudCommands.root())
                .then(Commands.literal("state")
                        .then(Commands.literal("set")
                                .then(Commands.argument("key", StringArgumentType.word())
                                        .then(Commands.argument("value", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    String key = StringArgumentType.getString(ctx, "key");
                                                    String raw = StringArgumentType.getString(ctx, "value");
                                                    if ("true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw)) {
                                                        Mappet.states.setBoolean(key, Boolean.parseBoolean(raw));
                                                    } else {
                                                        try {
                                                            Mappet.states.setNumber(key, Double.parseDouble(raw));
                                                        } catch (NumberFormatException e) {
                                                            Mappet.states.setString(key, raw);
                                                        }
                                                    }
                                                    ctx.getSource().sendSuccess(() -> Component.literal("Set state '" + key + "' = " + raw), false);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("add")
                                .then(Commands.argument("key", StringArgumentType.word())
                                        .then(Commands.argument("delta", DoubleArgumentType.doubleArg())
                                                .executes(ctx -> {
                                                    String key = StringArgumentType.getString(ctx, "key");
                                                    double delta = DoubleArgumentType.getDouble(ctx, "delta");
                                                    Mappet.states.add(key, delta);
                                                    ctx.getSource().sendSuccess(() -> Component.literal("State '" + key + "' is now " + Mappet.states.getNumber(key)), false);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("get")
                                .then(Commands.argument("key", StringArgumentType.word())
                                        .executes(ctx -> {
                                            String key = StringArgumentType.getString(ctx, "key");
                                            Object val = Mappet.states.values.get(key);
                                            ctx.getSource().sendSuccess(() -> Component.literal("State '" + key + "' = " + val), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("clear")
                                .executes(ctx -> {
                                    Mappet.states.clear();
                                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared all global Mappet states"), false);
                                    return 1;
                                })
                                .then(Commands.argument("key", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String key = StringArgumentType.getString(ctx, "key");
                                            boolean removed = Mappet.states.resetMasked(key);
                                            ctx.getSource().sendSuccess(() -> Component.literal(removed ? "Cleared state '" + key + "'" : "State not found: " + key), false);
                                            return removed ? 1 : 0;
                                        }))))
                .then(Commands.literal("script")
                        .then(Commands.literal("eval")
                                .then(Commands.argument("code", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String code = StringArgumentType.getString(ctx, "code");
                                            DataContext data = createContext(ctx.getSource());
                                            String result = Mappet.scripts.repl(code, data);
                                            ctx.getSource().sendSuccess(() -> Component.literal(result), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("exec")
                                .then(Commands.argument("script", StringArgumentType.string())
                                        .executes(ctx -> execScript(ctx.getSource(), StringArgumentType.getString(ctx, "script"), "main"))
                                        .then(Commands.argument("function", StringArgumentType.word())
                                                .executes(ctx -> execScript(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "script"),
                                                        StringArgumentType.getString(ctx, "function")))))))
                .then(Commands.literal("npc")
                        .then(Commands.literal("summon")
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .executes(ctx -> summonNpc(ctx.getSource(), StringArgumentType.getString(ctx, "id"), "default"))
                                        .then(Commands.argument("state", StringArgumentType.word())
                                                .executes(ctx -> summonNpc(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        StringArgumentType.getString(ctx, "state")))))))
                .then(Commands.literal("quest")
                        .then(Commands.literal("accept")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    Quest q = Mappet.quests != null ? Mappet.quests.load(id) : null;
                                                    boolean ok = q != null && MappetAttachments.getQuests(player).add(q, player);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Accepted quest: " + id : "Failed to accept quest: " + id), false);
                                                    return ok ? 1 : 0;
                                                }))))
                        .then(Commands.literal("complete")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    boolean ok = MappetAttachments.getQuests(player).complete(id, player);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Completed quest: " + id : "Quest not completable: " + id), false);
                                                    return ok ? 1 : 0;
                                                }))))
                        .then(Commands.literal("decline")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    boolean ok = MappetAttachments.getQuests(player).decline(id, player);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Declined quest: " + id : "Quest not active: " + id), false);
                                                    return ok ? 1 : 0;
                                                })))))
                .then(Commands.literal("dialogue")
                        .then(Commands.literal("open")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    boolean ok = Mappet.dialogues != null && Mappet.dialogues.open(player, id, new DataContext(player));
                                                    return ok ? 1 : 0;
                                                })))))
                .then(Commands.literal("faction")
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .then(Commands.argument("score", IntegerArgumentType.integer())
                                                        .executes(ctx -> {
                                                            ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                            String id = StringArgumentType.getString(ctx, "id");
                                                            int score = IntegerArgumentType.getInteger(ctx, "score");
                                                            MappetAttachments.getStates(player).setFactionScore(id, score);
                                                            ctx.getSource().sendSuccess(() -> Component.literal("Set faction '" + id + "' = " + score), false);
                                                            return 1;
                                                        })))))
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .then(Commands.argument("delta", IntegerArgumentType.integer())
                                                        .executes(ctx -> {
                                                            ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                            String id = StringArgumentType.getString(ctx, "id");
                                                            int delta = IntegerArgumentType.getInteger(ctx, "delta");
                                                            Faction f = Mappet.factions != null ? Mappet.factions.load(id) : null;
                                                            MappetAttachments.getStates(player).addFactionScore(id, delta, f != null ? f.score : 0);
                                                            ctx.getSource().sendSuccess(() -> Component.literal("Faction '" + id + "' is now " + MappetAttachments.getStates(player).getFactionScore(id)), false);
                                                            return 1;
                                                        }))))))
                .then(Commands.literal("event")
                        .then(Commands.literal("trigger")
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String id = StringArgumentType.getString(ctx, "id");
                                            boolean ok = Mappet.events != null && Mappet.events.execute(id, createContext(ctx.getSource()));
                                            return ok ? 1 : 0;
                                        }))))
                .then(Commands.literal("crafting")
                        .then(Commands.literal("open")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("id", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    var table = Mappet.crafting != null ? Mappet.crafting.load(id) : null;
                                                    if (table == null) return 0;
                                                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                                                            player, new mchorse.mappet.network.MappetNetwork.OpenCraftingPayload(id, table.serializeNBT()));
                                                    return 1;
                                                })))))
                .then(Commands.literal("data")
                        .then(Commands.literal("load")
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String id = StringArgumentType.getString(ctx, "id");
                                            ServerPlayer p = ctx.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;
                                            return (Mappet.data != null && Mappet.data.apply(id, p, ctx.getSource().getServer())) ? 1 : 0;
                                        })
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> {
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                                    return (Mappet.data != null && Mappet.data.apply(id, p, ctx.getSource().getServer())) ? 1 : 0;
                                                })))))
                .then(Commands.literal("schematic")
                        .then(Commands.literal("save")
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .then(Commands.argument("from", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                                .then(Commands.argument("to", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                                        .executes(ctx -> {
                                                            String id = StringArgumentType.getString(ctx, "id");
                                                            var from = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(ctx, "from");
                                                            var to = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(ctx, "to");
                                                            boolean ok = Mappet.schematics != null && Mappet.schematics.saveFromWorld(id, ctx.getSource().getLevel(), from, to);
                                                            ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Saved schematic: " + id : "Failed to save schematic: " + id), false);
                                                            return ok ? 1 : 0;
                                                        })))))
                        .then(Commands.literal("place")
                                .then(Commands.argument("id", StringArgumentType.string())
                                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                                                .executes(ctx -> {
                                                    String id = StringArgumentType.getString(ctx, "id");
                                                    var pos = net.minecraft.commands.arguments.coordinates.BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                                                    boolean ok = Mappet.schematics != null && Mappet.schematics.placeInWorld(id, ctx.getSource().getLevel(), pos, true);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Placed schematic: " + id : "Schematic not found: " + id), false);
                                                    return ok ? 1 : 0;
                                                })))))
        );
    }

    private static DataContext createContext(CommandSourceStack source) {
        DataContext data = source.getEntity() != null
                ? new DataContext(source.getEntity())
                : new DataContext(source.getLevel());
        data.pos = source.getPosition();
        return data;
    }

    private static int execScript(CommandSourceStack source, String scriptId, String function) {
        try {
            Mappet.scripts.execute(scriptId, function, createContext(source));
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("Script error: " + e.getMessage()));
            return 0;
        }
    }

    private static int summonNpc(CommandSourceStack source, String id, String stateName) {
        ServerLevel level = source.getLevel();
        EntityNpc npcEntity = MappetRegistries.NPC_ENTITY.get().create(level);
        if (npcEntity == null) {
            return 0;
        }
        Npc preset = Mappet.npcs != null ? Mappet.npcs.load(id) : null;
        if (preset != null) {
            npcEntity.setState(preset.getState(stateName));
        } else {
            npcEntity.getState().id = id;
            npcEntity.getState().name = id;
            npcEntity.setState(npcEntity.getState());
        }
        Vec3 pos = source.getPosition();
        npcEntity.moveTo(pos.x, pos.y, pos.z, source.getRotation().y, 0.0F);
        level.addFreshEntity(npcEntity);
        source.sendSuccess(() -> Component.literal("Summoned Mappet NPC '" + id + "' (" + stateName + ")"), false);
        return 1;
    }
}
