package mchorse.mappet.api.quests.objectives;

import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public abstract class AbstractObjective implements ICompoundSerializable {
    public String message = "";

    public abstract boolean isComplete(ServerPlayer player);

    public abstract void complete(ServerPlayer player);

    public abstract String stringify(ServerPlayer player);

    public abstract AbstractObjective copy();

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (!this.message.isEmpty()) {
            tag.putString("Message", this.message);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.message = tag.getString("Message");
    }
}
