package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.morphs.MorphData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ConditionModelBlockEntity extends BlockEntity {
    public final Checker checker = new Checker();
    public final MorphData morph = new MorphData();
    public boolean isGlobal = false;

    public ConditionModelBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.CONDITION_MODEL_BE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Checker", this.checker.serializeNBT());
        tag.put("Morph", this.morph.serializeNBT());
        tag.putBoolean("Global", this.isGlobal);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Checker")) this.checker.deserializeNBT(tag.getCompound("Checker"));
        if (tag.contains("Morph")) this.morph.deserializeNBT(tag.getCompound("Morph"));
        this.isGlobal = tag.getBoolean("Global");
    }
}
