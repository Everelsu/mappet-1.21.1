package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.triggers.Trigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TriggerBlockEntity extends BlockEntity {
    public final Trigger leftClick = new Trigger();
    public final Trigger rightClick = new Trigger();
    public boolean collidable = true;
    private VoxelShape bounds = Shapes.block();

    public TriggerBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.TRIGGER_BE.get(), pos, state);
    }

    public VoxelShape bounds() { return this.bounds; }

    private Vec3 corner1 = Vec3.ZERO;
    private Vec3 corner2 = new Vec3(1, 1, 1);

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("LeftClick", this.leftClick.serializeNBT());
        tag.put("RightClick", this.rightClick.serializeNBT());
        tag.putBoolean("Collidable", this.collidable);
        tag.put("BoundingBoxPos1", writeCorner(this.corner1));
        tag.put("BoundingBoxPos2", writeCorner(this.corner2));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LeftClick")) this.leftClick.deserializeNBT(tag.getCompound("LeftClick"));
        if (tag.contains("RightClick")) this.rightClick.deserializeNBT(tag.getCompound("RightClick"));
        this.collidable = !tag.contains("Collidable") || tag.getBoolean("Collidable");
        this.corner1 = readCorner(tag, "BoundingBoxPos1", 0);
        this.corner2 = readCorner(tag, "BoundingBoxPos2", 1);
        this.bounds = this.corner1.equals(this.corner2) ? Shapes.block()
                : Shapes.create(new net.minecraft.world.phys.AABB(this.corner1, this.corner2));
    }

    private static Vec3 readCorner(CompoundTag tag, String key, double fallback) {
        var values = tag.getList(key, Tag.TAG_DOUBLE);
        return new Vec3(axis(values, 0, fallback), axis(values, 1, fallback), axis(values, 2, fallback));
    }

    private static double axis(ListTag values, int index, double fallback) {
        if (index >= values.size()) return fallback;
        double value = values.getDouble(index);
        return Double.isFinite(value) ? Math.clamp(value, 0, 1) : fallback;
    }

    private static ListTag writeCorner(Vec3 corner) {
        var values = new ListTag();
        values.add(DoubleTag.valueOf(corner.x));
        values.add(DoubleTag.valueOf(corner.y));
        values.add(DoubleTag.valueOf(corner.z));
        return values;
    }
}
