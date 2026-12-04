package mchorse.mappet.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Brigadier command tree for `/mp` in Minecraft 1.21.1.
 */
public class MappetCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mp")
                .requires(source -> source.hasPermission(2))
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
                                .then(Commands.argument("key", StringArgumentType.word())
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
