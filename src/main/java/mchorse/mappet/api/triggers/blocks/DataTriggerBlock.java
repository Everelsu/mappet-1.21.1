package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class DataTriggerBlock extends AbstractTriggerBlock {
    public String dataId = "";

    @Override
    protected void execute(DataContext context) {
        if (Mappet.data == null || this.dataId.isBlank()) return;
        ServerPlayer player = context.getPlayer();
        Mappet.data.apply(this.dataId, player, context.server);
    }

    @Override
    public boolean isEmpty() {
        return this.dataId.isBlank();
    }

    @Override
    public String stringify() {
        return this.dataId;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.dataId);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.dataId = tag.getString("String");
    }
}
