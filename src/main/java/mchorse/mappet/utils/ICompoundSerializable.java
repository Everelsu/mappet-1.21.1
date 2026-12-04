package mchorse.mappet.utils;

import net.minecraft.nbt.CompoundTag;

/**
 * Simple NBT serialization contract for Mappet data structures.
 */
public interface ICompoundSerializable {
    CompoundTag serializeNBT();

    void deserializeNBT(CompoundTag tag);
}
