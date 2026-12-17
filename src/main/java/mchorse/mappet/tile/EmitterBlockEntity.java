package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.blocks.EmitterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;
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

        boolean powered = be.shouldPower(serverLevel, pos, state.getValue(EmitterBlock.POWERED));

        if (state.getValue(EmitterBlock.POWERED) != powered) {
            level.setBlock(pos, state.setValue(EmitterBlock.POWERED, powered), 3);
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }

    private boolean shouldPower(ServerLevel level, BlockPos pos, boolean wasPowered) {
        if (this.checker.isEmpty()) return false;
        DataContext context = new DataContext(level).setPos(pos);
        if (this.radius <= 0) return this.checker.check(context);

        Vec3 center = Vec3.atBottomCenterOf(pos);
        double radiusSquared = (double) this.radius * this.radius;
        List<ServerPlayer> nearby = level.getPlayers(player -> player.distanceToSqr(center) <= radiusSquared);
        if (nearby.isEmpty()) return !this.disable && wasPowered;
        return this.checker.check(context)
                || nearby.stream().anyMatch(player -> this.checker.check(new DataContext(player)));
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
