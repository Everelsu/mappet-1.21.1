package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.nbt.CompoundTag;

public class StateTriggerBlock extends AbstractTriggerBlock {
    public String id = "";
    public Target target = new Target(TargetMode.GLOBAL);
    public Mode mode = Mode.SET;
    public String value = "";

    @Override
    protected void execute(DataContext context) {
        if (this.id.isBlank()) {
            return;
        }
        States states = this.target.getStates(context);
        if (states == null) {
            return;
        }
        switch (this.mode) {
            case ADD -> states.add(this.id, Mappet.expressions.evalDouble(this.value, context));
            case SET -> {
                Object eval = Mappet.expressions.eval(this.value, context);
                if (eval instanceof String s) {
                    states.setString(this.id, s);
                } else {
                    states.setNumber(this.id, Mappet.expressions.evalDouble(this.value, context));
                }
            }
            case REMOVE -> states.reset(this.id);
        }
    }

    @Override
    public boolean isEmpty() {
        return this.id.isBlank();
    }

    @Override
    public String stringify() {
        return this.id + " (" + this.mode.name().toLowerCase() + " " + this.value + ")";
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Id", this.id);
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Mode", this.mode.name());
        tag.putString("Value", this.value);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.id = tag.getString("Id");
        if (tag.contains("Target")) {
            this.target.deserializeNBT(tag.getCompound("Target"));
        }
        this.mode = EnumUtils.getValue(tag.getString("Mode"), Mode.values(), Mode.SET);
        this.value = tag.getString("Value");
    }

    public enum Mode {
        ADD, SET, REMOVE
    }
}
