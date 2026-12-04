package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.blocks.EmitterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class EmitterBlockEntity extends BlockEntity {
    public final Checker checker = new Checker();
    public float radius = 0.0F;
    public int update = 5;
    public boolean disable = false;

    private int tickCounter = 0;

    public EmitterBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.EMITTER_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EmitterBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.tickCounter++;
        if (be.tickCounter < Math.max(1, be.update)) {
            return;
        }
        be.tickCounter = 0;

        DataContext context = new DataContext(serverLevel).setPos(pos);
        boolean powered = !be.checker.isEmpty() && be.checker.check(context);

        if (state.getValue(EmitterBlock.POWERED) != powered) {
            level.setBlock(pos, state.setValue(EmitterBlock.POWERED, powered), 3);
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Checker", this.checker.serializeNBT());
        tag.putFloat("Radius", this.radius);
        tag.putInt("Update", this.update);
        tag.putBoolean("Disable", this.disable);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Checker")) {
            this.checker.deserializeNBT(tag.getCompound("Checker"));
        }
        this.radius = tag.getFloat("Radius");
        this.update = tag.contains("Update") ? tag.getInt("Update") : 5;
        this.disable = tag.getBoolean("Disable");
    }
}
