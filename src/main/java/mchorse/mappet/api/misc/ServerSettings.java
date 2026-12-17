package mchorse.mappet.api.misc;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.utils.ICompoundSerializable;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.CompoundTag;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global server-wide triggers stored in <world>/mappet/settings.json.
 */
public class ServerSettings implements ICompoundSerializable {
    public final Map<String, Trigger> triggers = new LinkedHashMap<>();
    private final File file;
    public static final java.util.List<String> GLOBAL_TRIGGERS = java.util.List.of(
            "player_login", "player_logout", "player_respawn", "player_chat", "block_break", "block_place",
            "block_interact", "block_click", "entity_death", "player_death",
            "player_entity_interact", "player_item_interact", "player_journal", "server_load", "server_tick");

    public ServerSettings(File file) {
        this.file = file;
        this.registerDefaultTriggers();
    }

    private void registerDefaultTriggers() {
        for (String key : GLOBAL_TRIGGERS) {
            this.triggers.put(key, new Trigger());
        }
    }

    public Trigger getTrigger(String key) {
        return this.triggers.computeIfAbsent(key, k -> new Trigger());
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        CompoundTag triggersTag = new CompoundTag();
        for (Map.Entry<String, Trigger> entry : this.triggers.entrySet()) {
            if (!entry.getValue().blocks.isEmpty()) {
                triggersTag.put(entry.getKey(), entry.getValue().serializeNBT());
            }
        }
        tag.put("Triggers", triggersTag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        CompoundTag triggersTag = tag.getCompound("Triggers");
        for (String key : triggersTag.getAllKeys()) {
            Trigger t = this.getTrigger(key);
            t.deserializeNBT(triggersTag.getCompound(key));
        }
    }

    public void load() {
        if (this.file == null || !this.file.exists()) {
            return;
        }
        try {
            this.deserializeNBT(NBTToJsonLike.read(this.file));
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to load server settings from {}", this.file, e);
        }
    }

    public void save() {
        if (this.file == null) {
            return;
        }
        try {
            NBTToJsonLike.write(this.file, this.serializeNBT());
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to save server settings to {}", this.file, e);
        }
    }
}
