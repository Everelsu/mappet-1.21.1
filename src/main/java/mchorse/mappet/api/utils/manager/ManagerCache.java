package mchorse.mappet.api.utils.manager;

import net.minecraft.nbt.CompoundTag;

public class ManagerCache {
    public CompoundTag tag;
    public long lastUpdated;
    public long lastUsed;

    public ManagerCache(CompoundTag tag, long lastUpdated) {
        this.tag = tag;
        this.lastUpdated = lastUpdated;
        this.update();
    }

    public void update() {
        this.lastUsed = System.currentTimeMillis();
    }
}
