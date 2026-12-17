package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class MorphTriggerBlock extends AbstractTriggerBlock {
    public Target target = new Target(TargetMode.NPC);
    public MorphData morph = new MorphData();

    @Override
    protected void execute(DataContext context) {
        Entity entity = this.target.getEntity(context);
        if (entity instanceof EntityNpc npc) {
            NpcState state = npc.getState().copy();
            state.morph = this.morph.copy();
            npc.setState(state);
        }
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
