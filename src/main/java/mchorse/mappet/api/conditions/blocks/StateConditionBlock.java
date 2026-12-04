package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.Comparison;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import net.minecraft.nbt.CompoundTag;

public class StateConditionBlock extends AbstractConditionBlock {
    public String id = "";
    public Target target = new Target(TargetMode.GLOBAL);
    public Comparison comparison = new Comparison();

    @Override
    protected boolean evaluateBlock(DataContext context) {
        States states = this.target.getStates(context);
        if (states == null || this.id.isEmpty()) {
            return false;
        }
        if (states.isString(this.id)) {
            return this.comparison.compareString(states.getString(this.id));
        }
        return this.comparison.compare(states.getNumber(this.id));
    }

    @Override
    public String stringify() {
        return this.id + " " + this.comparison.comparison.symbol + " " + this.comparison.value;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Id", this.id);
        tag.put("Target", this.target.serializeNBT());
        tag.put("Comparison", this.comparison.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.id = tag.getString("Id");
        if (tag.contains("Target")) {
            this.target.deserializeNBT(tag.getCompound("Target"));
        }
        if (tag.contains("Comparison")) {
            this.comparison.deserializeNBT(tag.getCompound("Comparison"));
        }
    }
}
