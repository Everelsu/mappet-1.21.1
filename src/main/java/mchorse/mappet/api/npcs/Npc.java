package mchorse.mappet.api.npcs;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NPC preset holding named NpcState variants (e.g. "default", "hostile", "quest_done").
 */
public class Npc extends AbstractData {
    public final Map<String, NpcState> states = new LinkedHashMap<>();

    public Npc() {
        this.states.put("default", new NpcState());
    }

    public NpcState getState(String stateName) {
        NpcState state = this.states.get(stateName);
        if (state == null) {
            state = this.states.get("default");
        }
        if (state == null) {
            state = new NpcState();
            this.states.put("default", state);
        }
        NpcState copy = state.copy();
        copy.id = this.getId();
        copy.stateName = stateName;
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        CompoundTag statesTag = new CompoundTag();
        for (Map.Entry<String, NpcState> entry : this.states.entrySet()) {
            statesTag.put(entry.getKey(), entry.getValue().serializeNBT());
        }
        tag.put("States", statesTag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.states.clear();
        CompoundTag statesTag = tag.getCompound("States");
        for (String key : statesTag.getAllKeys()) {
            NpcState state = new NpcState();
            state.deserializeNBT(statesTag.getCompound(key));
            state.stateName = key;
            this.states.put(key, state);
        }
        if (this.states.isEmpty()) {
            this.states.put("default", new NpcState());
        }
    }
}
