package mchorse.mappet.api.quests;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-player active quests container attached via NeoForge Data Attachments.
 */
public class Quests implements ICompoundSerializable {
    public final Map<String, Quest> quests = new LinkedHashMap<>();

    public boolean add(Quest quest, ServerPlayer player) {
        if (quest == null || this.quests.containsKey(quest.getId())) {
            return false;
        }
        Quest copy = quest.copy();
        this.quests.put(copy.getId(), copy);
        if (player != null && !copy.accept.isEmpty()) {
            copy.accept.trigger(new DataContext(player));
        }
        return true;
    }

    public boolean has(String id) {
        return this.quests.containsKey(id);
    }

    public Quest getByName(String id) {
        return this.quests.get(id);
    }

    public boolean complete(String id, ServerPlayer player) {
        Quest quest = this.quests.get(id);
        if (quest != null && quest.rewardIfComplete(player)) {
            this.quests.remove(id);
            return true;
        }
        return false;
    }

    public boolean decline(String id, ServerPlayer player) {
        Quest quest = this.quests.remove(id);
        if (quest != null) {
            if (player != null && !quest.decline.isEmpty()) {
                quest.decline.trigger(new DataContext(player));
            }
            return true;
        }
        return false;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<String, Quest> entry : this.quests.entrySet()) {
            tag.put(entry.getKey(), entry.getValue().serializeNBT());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.quests.clear();
        for (String key : tag.getAllKeys()) {
            Quest quest = new Quest();
            quest.setId(key);
            quest.deserializeNBT(tag.getCompound(key));
            this.quests.put(key, quest);
        }
    }
}
