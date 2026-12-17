package mchorse.mappet.api.utils.manager;

import mchorse.mappet.Mappet;
import mchorse.mappet.MappetConfig;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.CompoundTag;

import java.io.File;

/**
 * Base JSON-like NBT manager for Mappet data types.
 */
public abstract class BaseManager<T extends AbstractData> extends FolderManager<T> {
    public BaseManager(File folder) {
        super(folder);
    }

    @Override
    public final T create(String id, CompoundTag tag) {
        T data = this.createData(id, tag);
        if (data != null) {
            data.setId(id);
        }
        return data;
    }

    protected abstract T createData(String id, CompoundTag tag);

    @Override
    public T load(String id) {
        try {
            CompoundTag tag = this.getCached(id);
            if (tag == null) {
                return null;
            }
            return this.create(id, tag);
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to load Mappet data '{}'", id, e);
            return null;
        }
    }

    public CompoundTag loadDocument(String id) throws Exception {
        CompoundTag tag = this.getCached(id);
        return tag == null ? null : tag.copy();
    }

    protected CompoundTag getCached(String id) throws Exception {
        File file = this.getFile(id);
        if (file == null || !file.exists()) {
            return null;
        }

        CompoundTag tag = null;
        boolean caching = MappetConfig.isDataCachingEnabled();
        long lastUpdated = file.lastModified();

        if (caching) {
            ManagerCache entry = this.cache.get(id);
            if (entry != null) {
                if (entry.lastUpdated < lastUpdated) {
                    this.cache.remove(id);
                } else {
                    tag = entry.tag;
                    entry.update();
                }
                this.doExpirationCheck();
            }
        }

        if (tag == null) {
            tag = NBTToJsonLike.read(file);
            if (caching) {
                this.cache.put(id, new ManagerCache(tag, lastUpdated));
            }
        }

        return tag;
    }

    public boolean save(String id, T data) {
        return this.save(id, data.serializeNBT());
    }

    @Override
    public boolean save(String name, CompoundTag tag) {
        try {
            File file = this.getFile(name);
            if (file == null) {
                return false;
            }
            NBTToJsonLike.write(file, tag);
            this.cache.remove(name);
            return true;
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to save Mappet data '{}'", name, e);
            return false;
        }
    }
}
