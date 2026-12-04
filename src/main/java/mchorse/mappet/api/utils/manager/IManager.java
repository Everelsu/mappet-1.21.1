package mchorse.mappet.api.utils.manager;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;

import java.util.Collection;

public interface IManager<T extends AbstractData> {
    T create(String id, CompoundTag tag);

    T load(String id);

    boolean save(String id, CompoundTag tag);

    boolean rename(String id, String newId);

    boolean delete(String name);

    boolean exists(String name);

    Collection<String> getKeys();
}
