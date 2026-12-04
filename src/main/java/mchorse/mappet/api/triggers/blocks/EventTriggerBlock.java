package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public class EventTriggerBlock extends AbstractTriggerBlock {
    public String event = "";

    @Override
    protected void execute(DataContext context) {
        if (Mappet.events != null && !this.event.isBlank()) {
            Mappet.events.execute(this.event, context.copy());
        }
    }

    @Override
    public boolean isEmpty() {
        return this.event.isBlank();
    }

    @Override
    public String stringify() {
        return this.event;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.event);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.event = tag.getString("String");
    }
}
