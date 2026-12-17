package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class MorphConditionBlock extends AbstractConditionBlock {
    public Target target = new Target(TargetMode.NPC);
    public MorphData morph = new MorphData();

    @Override
    protected boolean evaluateBlock(DataContext context) {
        Entity entity = this.target.getEntity(context);
        if (!(entity instanceof EntityNpc npc)) return false;
        MorphData actual = npc.getState().morph;
        if (actual == null || actual.type != this.morph.type) return false;
        return switch (this.morph.type) {
            case ENTITY -> actual.entityId.equals(this.morph.entityId);
            case PLAYER -> this.morph.skin.isEmpty() || actual.skin.equals(this.morph.skin);
            case GECKOLIB -> actual.geoModel.equals(this.morph.geoModel);
        };
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.put("Target", this.target.serializeNBT());
        tag.put("Morph", this.morph.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        if (tag.contains("Morph")) this.morph.deserializeNBT(tag.getCompound("Morph"));
    }
}
