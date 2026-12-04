package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.utils.AbstractBlock;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public abstract class AbstractConditionBlock extends AbstractBlock {
    public boolean not = false;
    public boolean or = false;

    public boolean evaluate(DataContext context) {
        boolean result = this.evaluateBlock(context);
        return this.not != result;
    }

    protected abstract boolean evaluateBlock(DataContext context);

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (this.not) {
            tag.putBoolean("Not", true);
        }
        if (this.or) {
            tag.putBoolean("Or", true);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.not = tag.getBoolean("Not");
        this.or = tag.getBoolean("Or");
    }
}
