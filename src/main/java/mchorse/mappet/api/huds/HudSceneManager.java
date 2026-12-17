package mchorse.mappet.api.huds;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.util.List;

public final class HudSceneManager extends BaseManager<HudScene> {
    public HudSceneManager(File path) { super(path); }

    @Override protected HudScene createData(String id, CompoundTag tag) {
        HudScene scene = new HudScene();
        if (tag != null) scene.deserializeNBT(tag);
        return scene;
    }

    public boolean setup(ServerPlayer player, String id, boolean preview) {
        HudScene scene = this.load(id);
        if (scene == null) return false;
        for (ServerPlayer target : this.audience(player, scene.global && !preview)) {
            HudScene resolved = this.create(id, scene.serializeNBT());
            DataContext data = new DataContext(target);
            resolved.layers.forEach(layer -> layer.text = data.process(layer.text));
            this.send(target, "setup", id, -1, resolved.serializeNBT());
        }
        return true;
    }

    public void close(ServerPlayer player, String id) {
        HudScene scene = id.equals("*") ? null : this.load(id);
        for (ServerPlayer target : this.audience(player, scene != null && scene.global)) {
            this.send(target, "close", id, -1, new CompoundTag());
        }
    }

    public boolean changeMorph(ServerPlayer player, String id, int index, CompoundTag morph) {
        HudScene scene = this.load(id);
        if (scene == null || index < 0 || index >= scene.layers.size()) return false;
        for (ServerPlayer target : this.audience(player, scene.global)) this.send(target, "morph", id, index, morph);
        return true;
    }

    private List<ServerPlayer> audience(ServerPlayer player, boolean global) {
        return global ? player.serverLevel().players() : List.of(player);
    }

    private void send(ServerPlayer player, String action, String id, int index, CompoundTag data) {
        PacketDistributor.sendToPlayer(player, new MappetNetwork.HudScenePayload(action, id, index, data));
    }
}
