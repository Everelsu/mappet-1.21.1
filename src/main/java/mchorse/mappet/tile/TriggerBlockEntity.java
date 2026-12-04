package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.triggers.Trigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TriggerBlockEntity extends BlockEntity {
    public final Trigger leftClick = new Trigger();
    public final Trigger rightClick = new Trigger();
    public boolean collidable = true;

    public TriggerBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.TRIGGER_BE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("LeftClick", this.leftClick.serializeNBT());
        tag.put("RightClick", this.rightClick.serializeNBT());
        tag.putBoolean("Collidable", this.collidable);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LeftClick")) this.leftClick.deserializeNBT(tag.getCompound("LeftClick"));
        if (tag.contains("RightClick")) this.rightClick.deserializeNBT(tag.getCompound("RightClick"));
        this.collidable = !tag.contains("Collidable") || tag.getBoolean("Collidable");
    }
}
