package mchorse.mappet.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import mchorse.mappet.Mappet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class HudCommands {
    private HudCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("hud")
                .then(Commands.literal("setup").then(Commands.argument("target", EntityArgument.players())
                        .then(Commands.argument("id", StringArgumentType.string()).executes(context -> {
                            String id = StringArgumentType.getString(context, "id");
                            int shown = 0;
                            for (ServerPlayer player : EntityArgument.getPlayers(context, "target")) {
                                if (Mappet.huds.setup(player, id, false)) shown++;
                            }
                            if (shown == 0) context.getSource().sendFailure(Component.translatable("mappet.error.hud.missing", id));
                            return shown;
                        }))))
                .then(Commands.literal("close").then(Commands.argument("target", EntityArgument.players())
                        .executes(context -> close(EntityArgument.getPlayers(context, "target"), "*"))
                        .then(Commands.argument("id", StringArgumentType.string())
                                .executes(context -> close(EntityArgument.getPlayers(context, "target"),
                                        StringArgumentType.getString(context, "id"))))))
                .then(Commands.literal("morph").then(Commands.argument("target", EntityArgument.players())
                        .then(Commands.argument("id", StringArgumentType.string())
                                .then(Commands.argument("index", IntegerArgumentType.integer(0))
                                        .then(Commands.argument("nbt", CompoundTagArgument.compoundTag()).executes(context -> {
                                            int changed = 0;
                                            for (ServerPlayer player : EntityArgument.getPlayers(context, "target")) {
                                                if (Mappet.huds.changeMorph(player, StringArgumentType.getString(context, "id"),
                                                        IntegerArgumentType.getInteger(context, "index"),
                                                        CompoundTagArgument.getCompoundTag(context, "nbt"))) changed++;
                                            }
                                            return changed;
                                        }))))));
    }

    private static int close(java.util.Collection<ServerPlayer> targets, String id) {
        targets.forEach(player -> Mappet.huds.close(player, id));
        return targets.size();
    }
}
