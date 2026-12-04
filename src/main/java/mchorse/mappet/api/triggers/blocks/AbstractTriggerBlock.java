package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.api.utils.AbstractBlock;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public abstract class AbstractTriggerBlock extends AbstractBlock {
    public int frequency = 1;

    private int counter = 0;

    public void trigger(DataContext context) {
        if (this.frequency > 1) {
            this.counter = (this.counter + 1) % this.frequency;
            if (this.counter != 0) {
                return;
            }
        }
        this.execute(context);
    }

    protected abstract void execute(DataContext context);

    public boolean isEmpty() {
        return false;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (this.frequency > 1) {
            tag.putInt("Frequency", this.frequency);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.frequency = Math.max(1, tag.contains("Frequency") ? tag.getInt("Frequency") : 1);
    }
}
