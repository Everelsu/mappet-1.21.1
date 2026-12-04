package mchorse.mappet.api.quests.objectives;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class KillObjective extends AbstractObjective {
    public String entityId = "minecraft:zombie";
    public int count = 1;
    public int progress = 0;

    public boolean matches(Entity entity) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        return id.equals(this.entityId);
    }

    public boolean recordKill(Entity entity) {
        if (this.progress < this.count && this.matches(entity)) {
            this.progress++;
            return true;
        }
        return false;
    }

    @Override
    public boolean isComplete(ServerPlayer player) {
        return this.progress >= this.count;
    }

    @Override
    public void complete(ServerPlayer player) {}

    @Override
    public String stringify(ServerPlayer player) {
        String label = this.message.isEmpty() ? ("Kill " + this.entityId) : this.message;
        return label + " (" + this.progress + "/" + this.count + ")";
    }

    @Override
    public AbstractObjective copy() {
        KillObjective copy = new KillObjective();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Entity", this.entityId);
        tag.putInt("Count", this.count);
        tag.putInt("Progress", this.progress);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.entityId = tag.contains("Entity") ? tag.getString("Entity") : "minecraft:zombie";
        this.count = Math.max(1, tag.contains("Count") ? tag.getInt("Count") : 1);
        this.progress = tag.getInt("Progress");
    }
}
