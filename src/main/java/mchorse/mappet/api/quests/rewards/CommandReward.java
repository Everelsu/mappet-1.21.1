package mchorse.mappet.api.quests.rewards;

import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class CommandReward extends AbstractReward {
    public String command = "";

    @Override
    public void reward(ServerPlayer player) {
        if (!this.command.isBlank()) {
            new DataContext(player).execute(this.command);
        }
    }

    @Override
    public AbstractReward copy() {
        CommandReward copy = new CommandReward();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Command", this.command);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.command = tag.getString("Command");
    }
}
