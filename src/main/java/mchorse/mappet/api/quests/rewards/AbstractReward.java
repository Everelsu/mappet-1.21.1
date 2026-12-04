package mchorse.mappet.api.quests.rewards;

import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.server.level.ServerPlayer;

public abstract class AbstractReward implements ICompoundSerializable {
    public abstract void reward(ServerPlayer player);

    public abstract AbstractReward copy();
}
