package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public class CommandTriggerBlock extends AbstractTriggerBlock {
    public String command = "";

    @Override
    protected void execute(DataContext context) {
        if (!this.command.isBlank()) {
            context.execute(this.command);
        }
    }

    @Override
    public boolean isEmpty() {
        return this.command.isBlank();
    }

    @Override
    public String stringify() {
        return this.command;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.command);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.command = tag.getString("String");
    }
}
