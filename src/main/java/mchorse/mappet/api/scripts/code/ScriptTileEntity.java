package mchorse.mappet.api.scripts.code;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Script wrapper around Minecraft 1.21.1 BlockEntity.
 */
public class ScriptTileEntity {
    private final BlockEntity be;

    public ScriptTileEntity(BlockEntity be) {
        this.be = be;
    }

    public BlockEntity getMinecraftBlockEntity() {
        return this.be;
    }

    public String getId() {
        var key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(this.be.getType());
        return key != null ? key.toString() : "";
    }

    public ScriptVector getPosition() {
        var p = this.be.getBlockPos();
        return new ScriptVector(p.getX(), p.getY(), p.getZ());
    }

    public CompoundTag getData() {
        if (this.be.getLevel() == null) return new CompoundTag();
        return this.be.saveWithFullMetadata(this.be.getLevel().registryAccess());
    }

    public void setData(CompoundTag tag) {
        if (this.be.getLevel() == null || tag == null) return;
        this.be.loadWithComponents(tag, this.be.getLevel().registryAccess());
        this.be.setChanged();
    }

    public ScriptInventory getInventory() {
        return this.be instanceof Container c ? new ScriptInventory(c) : null;
    }
}
