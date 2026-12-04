package mchorse.mappet.api.states;

import mchorse.mappet.Mappet;
import mchorse.mappet.utils.ICompoundSerializable;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * States store arbitrary numeric, boolean, and string key-value pairs for the world or entities.
 * Used by dialogues, quests, factions, conditions, expressions, and scripts.
 */
public class States implements ICompoundSerializable {
    public static final String QUEST_PREFIX = "quests.";
    public static final String DIALOGUE_PREFIX = "dialogue.";
    public static final String FACTIONS_PREFIX = "factions.";

    public final Map<String, Object> values = new HashMap<>();

    private File file;

    public States() {}

    public States(File file) {
        this.file = file;
    }

    /* CRUD */

    public void add(String id, double value) {
        Object previous = this.values.get(id);
        if (previous == null || previous instanceof Number) {
            double next = (previous == null ? 0.0 : ((Number) previous).doubleValue()) + value;
            this.values.put(id, next);
        }
    }

    public void setNumber(String id, double value) {
        if (Double.isNaN(value)) {
            return;
        }
        this.values.put(id, value);
    }

    public void setString(String id, String value) {
        this.values.put(id, value == null ? "" : value);
    }

    public void setBoolean(String id, boolean value) {
        this.values.put(id, value);
    }

    public double getNumber(String id) {
        return this.getNumber(id, 0.0);
    }

    public double getNumber(String id, double defaultValue) {
        Object object = this.values.get(id);
        if (object instanceof Number n) {
            return n.doubleValue();
        }
        if (object instanceof Boolean b) {
            return b ? 1.0 : 0.0;
        }
        return defaultValue;
    }

    public boolean isNumber(String id) {
        return this.values.get(id) instanceof Number;
    }

    public String getString(String id) {
        return this.getString(id, "");
    }

    public String getString(String id, String defaultValue) {
        Object object = this.values.get(id);
        return object instanceof String s ? s : defaultValue;
    }

    public boolean isString(String id) {
        return this.values.get(id) instanceof String;
    }

    public boolean getBoolean(String id) {
        return this.getBoolean(id, false);
    }

    public boolean getBoolean(String id, boolean defaultValue) {
        Object object = this.values.get(id);
        if (object instanceof Boolean b) {
            return b;
        }
        if (object instanceof Number n) {
            return n.doubleValue() != 0.0;
        }
        return defaultValue;
    }

    public boolean isBoolean(String id) {
        return this.values.get(id) instanceof Boolean;
    }

    public boolean has(String id) {
        return this.values.containsKey(id);
    }

    public Set<String> keys() {
        return this.values.keySet();
    }

    public boolean reset(String id) {
        return this.values.remove(id) != null;
    }

    public boolean resetMasked(String id) {
        if (id.trim().equals("*")) {
            boolean wasEmpty = this.values.isEmpty();
            if (!wasEmpty) {
                this.clear();
            }
            return !wasEmpty;
        }

        if (id.contains("*")) {
            String regex = "^" + Pattern.quote(id).replace("\\*", "\\E.*\\Q") + "$";
            Pattern pattern = Pattern.compile(regex);
            int size = this.values.size();
            this.values.keySet().removeIf(key -> pattern.matcher(key).matches());
            return this.values.size() != size;
        }

        return this.reset(id);
    }

    public void clear() {
        this.values.clear();
    }

    public void copy(States states) {
        this.values.clear();
        this.values.putAll(states.values);
    }

    /* Quest convenience methods */

    public void completeQuest(String id) {
        this.add(QUEST_PREFIX + id, 1);
    }

    public int getQuestCompletedTimes(String id) {
        return (int) this.getNumber(QUEST_PREFIX + id);
    }

    public boolean wasQuestCompleted(String id) {
        return this.getQuestCompletedTimes(id) > 0;
    }

    /* Faction convenience methods */

    public void addFactionScore(String id, int score, int defaultScore) {
        if (this.hasFaction(id)) {
            this.add(FACTIONS_PREFIX + id, score);
        } else {
            this.setNumber(FACTIONS_PREFIX + id, defaultScore + score);
        }
    }

    public void setFactionScore(String id, int score) {
        this.setNumber(FACTIONS_PREFIX + id, score);
    }

    public int getFactionScore(String id) {
        return (int) this.getNumber(FACTIONS_PREFIX + id);
    }

    public boolean clearFactionScore(String id) {
        return this.reset(FACTIONS_PREFIX + id);
    }

    public void clearAllFactionScores() {
        this.values.keySet().removeIf(key -> key.startsWith(FACTIONS_PREFIX));
    }

    public boolean hasFaction(String id) {
        return this.values.containsKey(FACTIONS_PREFIX + id);
    }

    public Set<String> getFactionNames() {
        Set<String> factionNames = new HashSet<>();
        for (String key : this.values.keySet()) {
            if (key.startsWith(FACTIONS_PREFIX)) {
                factionNames.add(key.substring(FACTIONS_PREFIX.length()));
            }
        }
        return factionNames;
    }

    /* Dialogue convenience methods */

    public void readDialogue(String id, String marker) {
        this.add(this.getDialogueId(id, marker), 1);
    }

    public boolean hasReadDialogue(String id, String marker) {
        return this.getReadDialogueTimes(id, marker) > 0;
    }

    public int getReadDialogueTimes(String id, String marker) {
        return (int) this.getNumber(this.getDialogueId(id, marker));
    }

    private String getDialogueId(String id, String marker) {
        String result = DIALOGUE_PREFIX + id;
        if (marker != null && !marker.isEmpty()) {
            result += ":" + marker;
        }
        return result;
    }

    /* NBT */

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<String, Object> entry : this.values.entrySet()) {
            Object v = entry.getValue();
            if (v instanceof Boolean b) {
                tag.putBoolean(entry.getKey(), b);
            } else if (v instanceof Number n) {
                tag.putDouble(entry.getKey(), n.doubleValue());
            } else if (v instanceof String s) {
                tag.putString(entry.getKey(), s);
            }
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.values.clear();
        for (String key : tag.getAllKeys()) {
            Tag base = tag.get(key);
            if (base instanceof StringTag s) {
                this.values.put(key, s.getAsString());
            } else if (base instanceof ByteTag b) {
                this.values.put(key, b.getAsByte() != 0);
            } else if (base instanceof NumericTag n) {
                this.values.put(key, n.getAsDouble());
            }
        }
    }

    /* Disk I/O */

    public void load() {
        if (this.file == null || !this.file.exists()) {
            return;
        }
        try {
            this.deserializeNBT(NBTToJsonLike.read(this.file));
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to load states from {}", this.file, e);
        }
    }

    public boolean save() {
        if (this.file == null) {
            return false;
        }
        try {
            NBTToJsonLike.write(this.file, this.serializeNBT());
            return true;
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to save states to {}", this.file, e);
            return false;
        }
    }
}
