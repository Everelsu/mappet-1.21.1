package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import net.minecraft.nbt.CompoundTag;

public class DialogueConditionBlock extends AbstractConditionBlock {
    public Target target = new Target(TargetMode.PLAYER);
    public String id = "";
    public String marker = "";

    @Override
    protected boolean evaluateBlock(DataContext context) {
        States states = this.target.getStates(context);
        return states != null && !this.id.isBlank() && states.hasReadDialogue(this.id, this.marker);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Id", this.id);
        if (!this.marker.isEmpty()) tag.putString("Marker", this.marker);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.id = tag.getString("Id");
        this.marker = tag.getString("Marker");
    }
}
