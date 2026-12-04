package mchorse.mappet.api.factions;

import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;

/**
 * Faction definition with player attitude thresholds and inter-faction relations.
 */
public class Faction extends AbstractData {
    public String title = "";
    public int color = 0x0088ff;
    public int score = 0;
    public int friendlyThreshold = 20;
    public int aggressiveThreshold = -20;
    public boolean visible = true;
    public FactionAttitude playerAttitude = FactionAttitude.PASSIVE;
    public FactionAttitude othersAttitude = FactionAttitude.PASSIVE;
    public final Map<String, FactionAttitude> relations = new HashMap<>();

    public String getTitle() {
        return this.title.isEmpty() ? this.getId() : this.title;
    }

    public FactionAttitude get(int score) {
        if (score >= this.friendlyThreshold) {
            return FactionAttitude.FRIENDLY;
        }
        if (score <= this.aggressiveThreshold) {
            return FactionAttitude.AGGRESSIVE;
        }
        return FactionAttitude.PASSIVE;
    }

    public FactionAttitude getRelation(String otherFactionId) {
        if (otherFactionId == null || otherFactionId.isEmpty()) {
            return this.othersAttitude;
        }
        if (otherFactionId.equals(this.getId())) {
            return FactionAttitude.FRIENDLY;
        }
        return this.relations.getOrDefault(otherFactionId, this.othersAttitude);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Title", this.title);
        tag.putInt("Color", this.color);
        tag.putInt("Score", this.score);
        tag.putInt("FriendlyThreshold", this.friendlyThreshold);
        tag.putInt("AggressiveThreshold", this.aggressiveThreshold);
        tag.putBoolean("Visible", this.visible);
        tag.putString("PlayerAttitude", this.playerAttitude.name());
        tag.putString("OthersAttitude", this.othersAttitude.name());

        CompoundTag relTag = new CompoundTag();
        for (Map.Entry<String, FactionAttitude> entry : this.relations.entrySet()) {
            relTag.putString(entry.getKey(), entry.getValue().name());
        }
        tag.put("Relations", relTag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.title = tag.getString("Title");
        this.color = tag.contains("Color") ? tag.getInt("Color") : 0x0088ff;
        this.score = tag.getInt("Score");
        this.friendlyThreshold = tag.contains("FriendlyThreshold") ? tag.getInt("FriendlyThreshold") : 20;
        this.aggressiveThreshold = tag.contains("AggressiveThreshold") ? tag.getInt("AggressiveThreshold") : -20;
        this.visible = !tag.contains("Visible") || tag.getBoolean("Visible");
        this.playerAttitude = EnumUtils.getValue(tag.getString("PlayerAttitude"), FactionAttitude.values(), FactionAttitude.PASSIVE);
        this.othersAttitude = EnumUtils.getValue(tag.getString("OthersAttitude"), FactionAttitude.values(), FactionAttitude.PASSIVE);

        this.relations.clear();
        CompoundTag relTag = tag.getCompound("Relations");
        for (String key : relTag.getAllKeys()) {
            this.relations.put(key, EnumUtils.getValue(relTag.getString(key), FactionAttitude.values(), FactionAttitude.PASSIVE));
        }
    }
}
