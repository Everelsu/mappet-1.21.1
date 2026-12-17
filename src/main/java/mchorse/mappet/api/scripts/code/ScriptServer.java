package mchorse.mappet.api.scripts.code;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.states.States;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Script wrapper around MinecraftServer.
 */
public class ScriptServer {
    private final MinecraftServer server;

    public ScriptServer(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getMinecraftServer() {
        return this.server;
    }

    public List<ScriptPlayer> getAllPlayers() {
        List<ScriptPlayer> list = new ArrayList<>();
        if (this.server != null) {
            for (ServerPlayer sp : this.server.getPlayerList().getPlayers()) {
                list.add(new ScriptPlayer(sp));
            }
        }
        return list;
    }

    public ScriptPlayer getPlayer(String name) {
        if (this.server == null || name == null) return null;
        ServerPlayer sp = this.server.getPlayerList().getPlayerByName(name);
        return sp != null ? new ScriptPlayer(sp) : null;
    }

    public void broadcast(String message) {
        if (this.server != null) {
            this.server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
        }
    }

    public States getStates() {
        return Mappet.states;
    }
}
