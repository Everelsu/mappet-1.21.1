package mchorse.mappet.api.utils.manager;

import mchorse.mappet.MappetConfig;
import mchorse.mappet.api.utils.AbstractData;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Folder-based data manager for Mappet world data.
 */
public abstract class FolderManager<T extends AbstractData> implements IManager<T> {
    protected final Map<String, ManagerCache> cache = new HashMap<>();
    protected File folder;
    protected long lastCheck;

    public FolderManager(File folder) {
        if (folder != null) {
            this.folder = folder;
            this.folder.mkdirs();
        }
    }

    protected void doExpirationCheck() {
        final long threshold = 30_000L;
        long current = System.currentTimeMillis();

        if (current - this.lastCheck > threshold) {
            this.cache.values().removeIf(entry -> current - entry.lastUsed > threshold);
            this.lastCheck = current;
        }
    }

    @Override
    public boolean exists(String name) {
        File file = this.getFile(name);
        return file != null && file.exists();
    }

    @Override
    public boolean rename(String id, String newId) {
        File file = this.getFile(id);
        File target = this.getFile(newId);

        if (file != null && target != null && file.exists()) {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (file.renameTo(target)) {
                if (MappetConfig.isDataCachingEnabled()) {
                    ManagerCache removed = this.cache.remove(id);
                    if (removed != null) {
                        this.cache.put(newId, removed);
                    }
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean delete(String name) {
        File file = this.getFile(name);

        if (file != null && file.delete()) {
            this.cache.remove(name);
            return true;
        }
        return false;
    }

    @Override
    public Collection<String> getKeys() {
        Set<String> set = new HashSet<>();

        if (this.folder == null || !this.folder.exists()) {
            return set;
        }

        this.recursiveFind(set, this.folder, "");
        return set;
    }

    protected void recursiveFind(Set<String> set, File folder, String prefix) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }

        String ext = this.getExtension();
        for (File file : files) {
            String name = file.getName();

            if (file.isFile() && name.endsWith(ext)) {
                set.add(prefix + name.substring(0, name.length() - ext.length()));
            } else if (file.isDirectory()) {
                File[] children = file.listFiles();
                if (children != null && children.length > 0) {
                    this.recursiveFind(set, file, prefix + name + "/");
                } else {
                    set.add(prefix + name + "/");
                }
            }
        }
    }

    public File getFile(String name) {
        if (this.folder == null || name == null || name.isBlank()) return null;
        for (String part : name.split("/", -1)) {
            if (part.isBlank() || part.equals(".") || part.equals("..") || part.indexOf('\\') >= 0
                    || part.indexOf(':') >= 0 || part.indexOf(0) >= 0) return null;
        }
        File file = new File(this.folder, name + this.getExtension());
        try {
            return file.getCanonicalFile().toPath().startsWith(this.folder.getCanonicalFile().toPath()) ? file : null;
        } catch (java.io.IOException | java.nio.file.InvalidPathException exception) {
            return null;
        }
    }

    public File getFolder() {
        return this.folder;
    }

    protected String getExtension() {
        return ".json";
    }
}
