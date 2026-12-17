package mchorse.mappet.api.conditions;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.ReforgedGraphData;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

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
        this.mode = tag.contains("Mode", Tag.TAG_ANY_NUMERIC)
                ? (tag.getInt("Mode") == 0 ? Mode.EXPRESSION : Mode.CONDITION)
                : mchorse.mappet.utils.EnumUtils.getValue(tag.getString("Mode"), Mode.values(), Mode.CONDITION);
        this.expression = tag.getString("Expression");
        this.condition.deserializeNBT(tag.getCompound("Condition"));
    }

    public boolean read(Tag tag) {
        CompoundTag copy = tag instanceof CompoundTag compound ? compound.copy() : new CompoundTag();
        boolean supported = ReforgedGraphData.translateConditions(copy);
        this.deserializeNBT(copy);
        if (tag instanceof StringTag string) {
            this.mode = Mode.EXPRESSION;
            this.expression = string.getAsString();
        }
        return this.mode == Mode.EXPRESSION || (supported && this.condition.blocks.size()
                == copy.getCompound("Condition").getList("Blocks", Tag.TAG_COMPOUND).size());
    }

    public enum Mode {
        CONDITION, EXPRESSION
    }
}
