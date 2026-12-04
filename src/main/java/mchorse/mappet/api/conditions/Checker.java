package mchorse.mappet.api.conditions;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;

/**
 * Convenience wrapper allowing either an inline expression or a full Condition block chain.
 */
public class Checker implements ICompoundSerializable {
    public String expression = "";
    public Condition condition = new Condition();
    public Mode mode = Mode.CONDITION;

    public boolean check(DataContext context) {
        if (this.mode == Mode.EXPRESSION) {
            return this.expression.isBlank() || Mappet.expressions.evalBoolean(this.expression, context);
        }
        return this.condition.execute(context);
    }

    public boolean isEmpty() {
        if (this.mode == Mode.EXPRESSION) {
            return this.expression.isBlank();
        }
        return this.condition.blocks.isEmpty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Mode", this.mode.name());
        if (!this.expression.isEmpty()) {
            tag.putString("Expression", this.expression);
        }
        if (!this.condition.blocks.isEmpty()) {
            tag.put("Condition", this.condition.serializeNBT());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        try {
            this.mode = Mode.valueOf(tag.getString("Mode"));
        } catch (Exception ignored) {
            this.mode = Mode.CONDITION;
        }
        this.expression = tag.getString("Expression");
        if (tag.contains("Condition")) {
            this.condition.deserializeNBT(tag.getCompound("Condition"));
        }
    }

    public enum Mode {
        CONDITION, EXPRESSION
    }
}
