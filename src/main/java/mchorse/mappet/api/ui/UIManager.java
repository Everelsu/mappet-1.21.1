package mchorse.mappet.api.ui;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks active Script UI sessions on the server and dispatches UI interaction callbacks.
 */
public class UIManager {
    private final Map<UUID, UI> openUis = new HashMap<>();

    public void track(ServerPlayer player, UI ui) {
        this.openUis.put(player.getUUID(), ui);
    }

    public UI get(ServerPlayer player) {
        return this.openUis.get(player.getUUID());
    }

    public void close(ServerPlayer player) {
        this.openUis.remove(player.getUUID());
    }

    public void handleInteraction(ServerPlayer player, String componentId, CompoundTag data) {
        UI ui = this.openUis.get(player.getUUID());
        if (ui == null || ui.handlerScript.isBlank() || Mappet.scripts == null) {
            return;
        }
        DataContext ctx = new DataContext(player);
        ctx.set("ui_id", ui.uiId);
        ctx.set("component", componentId);
        ctx.set("ui_data", data);
        for (String key : data.getAllKeys()) {
            ctx.set(key, data.getString(key));
        }
        try {
            String fn = ui.handlerFunction.isBlank() ? "handler" : ui.handlerFunction;
            Mappet.scripts.execute(ui.handlerScript, fn, ctx);
        } catch (Exception e) {
            Mappet.LOGGER.error("Error in Script UI handler '{}::{}'", ui.handlerScript, ui.handlerFunction, e);
        }
    }
}
