package mchorse.mappet.api.data;

import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;

public class DataManager extends BaseManager<Data> {
    public DataManager(File folder) {
        super(folder);
    }

    @Override
    protected Data createData(String id, CompoundTag tag) {
        Data data = new Data();
        if (tag != null) {
            data.deserializeNBT(tag);
        }
        return data;
    }

    public boolean apply(String id, ServerPlayer player, MinecraftServer server) {
        Data preset = this.load(id);
        if (preset == null) return false;
        preset.apply(player, server);
        return true;
    }
}
