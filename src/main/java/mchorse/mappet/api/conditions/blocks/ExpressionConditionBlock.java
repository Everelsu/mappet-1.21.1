package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public class ExpressionConditionBlock extends AbstractConditionBlock {
    public String expression = "";

    @Override
    protected boolean evaluateBlock(DataContext context) {
        if (this.expression.isBlank()) {
            return false;
        }
        return Mappet.expressions.evalBoolean(this.expression, context);
    }

    @Override
    public String stringify() {
        return this.expression;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Expression", this.expression);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.expression = tag.getString("Expression");
    }
}
