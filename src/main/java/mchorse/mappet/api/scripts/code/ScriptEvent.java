package mchorse.mappet.api.scripts.code;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Primary event object (`c`) passed into Mappet script functions: `function main(c) { ... }`.
 */
public class ScriptEvent {
    private final DataContext context;
    private final String script;
    private final String function;

    public ScriptEvent(DataContext context, String script, String function) {
        this.context = context;
        this.script = script;
        this.function = function;
    }

    public DataContext getContext() {
        return this.context;
    }

    public String getScript() {
        return this.script;
    }

    public String getFunction() {
        return this.function;
    }

    public ScriptWorld getWorld() {
        return this.context.world != null ? new ScriptWorld(this.context.world) : null;
    }

    public ScriptEntity getSubject() {
        return ScriptWorld.wrap(this.context.subject);
    }

    public ScriptEntity getObject() {
        return ScriptWorld.wrap(this.context.object);
    }

    public ScriptPlayer getPlayer() {
        ServerPlayer sp = this.context.getPlayer();
        return sp != null ? new ScriptPlayer(sp) : null;
    }

    public ScriptNpc getNpc() {
        if (this.context.getNpc() instanceof mchorse.mappet.entities.EntityNpc npc) {
            return new ScriptNpc(npc);
        }
        return null;
    }

    public MinecraftServer getServer() {
        return this.context.server;
    }

    public ScriptServer getServerWrapper() {
        return this.context.server != null ? new ScriptServer(this.context.server) : null;
    }

    public Object getValue(String key) {
        return this.context.getValue(key);
    }

    public void setValue(String key, Object value) {
        this.context.set(key, value);
    }

    public Map<String, Object> getValues() {
        return this.context.getValues();
    }

    public void send(String message) {
        ServerPlayer player = this.context.getPlayer();
        if (player != null) {
            player.sendSystemMessage(Component.literal(message));
        } else if (this.context.server != null) {
            this.context.server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
        }
    }

    public int executeCommand(String command) {
        return this.context.execute(command);
    }

    public void scheduleScript(int delayTicks, String scriptId, String functionName) {
        if (Mappet.scripts != null) {
            Mappet.scripts.schedule(delayTicks, scriptId, functionName, this.context.copy());
        }
    }

    public void scheduleScript(int delayTicks, Runnable callback) {
        if (Mappet.scripts != null) {
            Mappet.scripts.scheduleRunnable(delayTicks, callback);
        }
    }

    public void cancel() {
        this.context.cancel();
    }

    public boolean isCanceled() {
        return this.context.isCanceled();
    }
}
