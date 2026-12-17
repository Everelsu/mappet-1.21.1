package mchorse.mappet.api.schematics;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact 1.21.1 Schematic structure storing relative block states and optional BlockEntity NBT.
 */
public class Schematic extends AbstractData {
    public int width;
    public int height;
    public int length;
    public final List<BlockEntry> blocks = new ArrayList<>();

    public void loadFromWorld(ServerLevel level, BlockPos pos1, BlockPos pos2) {
        this.blocks.clear();
        int minX = Math.min(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int maxY = Math.max(pos1.getY(), pos2.getY());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        this.width = maxX - minX + 1;
        this.height = maxY - minY + 1;
        this.length = maxZ - minZ + 1;

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(p);
                    CompoundTag stateTag = NbtUtils.writeBlockState(state);
                    BlockEntity be = level.getBlockEntity(p);
                    CompoundTag beTag = be != null ? be.saveWithoutMetadata(level.registryAccess()) : null;
                    this.blocks.add(new BlockEntry(x - minX, y - minY, z - minZ, stateTag, beTag));
                }
            }
        }
    }

    public void placeInWorld(ServerLevel level, BlockPos origin, boolean placeAir) {
        for (BlockEntry entry : this.blocks) {
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry.stateTag);
            if (!placeAir && state.isAir()) continue;
            BlockPos target = origin.offset(entry.dx, entry.dy, entry.dz);
            level.setBlock(target, state, Block.UPDATE_ALL);
            if (entry.beTag != null && !entry.beTag.isEmpty()) {
                BlockEntity be = level.getBlockEntity(target);
                if (be != null) {
                    be.loadWithComponents(entry.beTag.copy(), level.registryAccess());
                    be.setChanged();
                }
            }
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", this.width);
        tag.putInt("Height", this.height);
        tag.putInt("Length", this.length);
        ListTag list = new ListTag();
        for (BlockEntry b : this.blocks) {
            CompoundTag bt = new CompoundTag();
            bt.putInt("X", b.dx);
            bt.putInt("Y", b.dy);
            bt.putInt("Z", b.dz);
            bt.put("State", b.stateTag.copy());
            if (b.beTag != null && !b.beTag.isEmpty()) {
                bt.put("Tile", b.beTag.copy());
            }
            list.add(bt);
        }
        tag.put("Blocks", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.width = tag.getInt("Width");
        this.height = tag.getInt("Height");
        this.length = tag.getInt("Length");
        this.blocks.clear();
        ListTag list = tag.getList("Blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag bt = list.getCompound(i);
            CompoundTag tile = bt.contains("Tile") ? bt.getCompound("Tile").copy() : null;
            this.blocks.add(new BlockEntry(bt.getInt("X"), bt.getInt("Y"), bt.getInt("Z"), bt.getCompound("State").copy(), tile));
        }
    }

    public record BlockEntry(int dx, int dy, int dz, CompoundTag stateTag, CompoundTag beTag) {}
}
