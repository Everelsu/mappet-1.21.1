package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public class WorldTimeConditionBlock extends AbstractConditionBlock {
    public Check check = Check.DAY;
    public int min = 0;
    public int max = 12000;

    @Override
    protected boolean evaluateBlock(DataContext context) {
        if (context.world == null) {
            return false;
        }
        long time = context.world.getDayTime() % 24000L;
        return switch (this.check) {
            case DAY -> context.world.isDay();
            case NIGHT -> context.world.isNight();
            case RANGE -> time >= this.min && time <= this.max;
        };
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Check", this.check.name());
        tag.putInt("Min", this.min);
        tag.putInt("Max", this.max);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        try {
            this.check = Check.valueOf(tag.getString("Check"));
        } catch (Exception ignored) {
            this.check = Check.DAY;
        }
        this.min = tag.getInt("Min");
        this.max = tag.getInt("Max");
    }

    public enum Check {
        DAY, NIGHT, RANGE
    }
}
