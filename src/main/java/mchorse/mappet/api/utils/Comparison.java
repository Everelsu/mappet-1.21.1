package mchorse.mappet.api.utils;

import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;

public class Comparison implements ICompoundSerializable {
    public ComparisonMode comparison = ComparisonMode.EQUALS;
    public double value = 0;
    public String expression = "";

    public boolean compare(double a) {
        return this.comparison.compare(a, this.value);
    }

    public boolean compareString(String a) {
        return this.comparison.compareString(a, this.expression);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Comparison", this.comparison.name());
        tag.putDouble("Value", this.value);
        if (!this.expression.isEmpty()) {
            tag.putString("Expression", this.expression);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("Comparison")) {
            this.comparison = EnumUtils.getValue(tag.getString("Comparison"), ComparisonMode.values(), ComparisonMode.EQUALS);
        }
        if (tag.contains("Value")) {
            this.value = tag.getDouble("Value");
        }
        if (tag.contains("Expression")) {
            this.expression = tag.getString("Expression");
        }
    }
}
