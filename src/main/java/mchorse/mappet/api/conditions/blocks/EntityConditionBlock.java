package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.utils.Comparison;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class EntityConditionBlock extends AbstractConditionBlock {
    public Target target = new Target(TargetMode.SUBJECT);
    public Property property = Property.HEALTH;
    public Comparison comparison = new Comparison();

    @Override
    protected boolean evaluateBlock(DataContext context) {
        Entity entity = this.target.getEntity(context);
        if (entity == null) return false;
        return switch (this.property) {
            case HEALTH -> entity instanceof LivingEntity l && this.comparison.compare(l.getHealth());
            case SNEAKING -> entity.isShiftKeyDown();
            case SPRINTING -> entity.isSprinting();
            case ON_GROUND -> entity.onGround();
            case ALIVE -> entity.isAlive();
            case ENTITY_TYPE -> this.comparison.compareString(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        };
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Property", this.property.name());
        tag.put("Comparison", this.comparison.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.property = EnumUtils.getValue(tag.getString("Property"), Property.values(), Property.HEALTH);
        if (tag.contains("Comparison")) this.comparison.deserializeNBT(tag.getCompound("Comparison"));
    }

    public enum Property {
        HEALTH, SNEAKING, SPRINTING, ON_GROUND, ALIVE, ENTITY_TYPE
    }
}
