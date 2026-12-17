package mchorse.mappet.api.events;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.nbt.CompoundTag;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class EventManager extends BaseManager<EventGraph> {
    private static final int MAX_IMMEDIATE_NESTING = 64;
    private final Map<String, RunningEvent> runningEvents = new HashMap<>();
    private int depth;

    public EventManager(File folder) {
        super(folder);
    }

    @Override
    protected EventGraph createData(String id, CompoundTag tag) {
        EventGraph graph = new EventGraph();
        if (tag != null) {
            graph.deserializeNBT(tag);
        }
        return graph;
    }

    public boolean execute(String id, DataContext context) {
        if (this.depth >= MAX_IMMEDIATE_NESTING) {
            Mappet.LOGGER.warn("Mappet event '{}' exceeded the immediate nesting limit", id);
            return false;
        }
        try {
            CompoundTag tag = this.getCached(id);
            if (tag == null) {
                this.runningEvents.remove(id);
                return false;
            }
            RunningEvent event = this.runningEvents.get(id);
            if (event == null || !event.tag.equals(tag)) {
                event = new RunningEvent(tag, this.create(id, tag));
                this.runningEvents.put(id, event);
            }
            this.depth++;
            try {
                event.graph.execute(context);
                return true;
            } finally {
                this.depth--;
            }
        } catch (Exception exception) {
            if (Mappet.mapLog != null) Mappet.mapLog.error("Event " + id + ": " + exception.getMessage());
            Mappet.LOGGER.error("Failed to execute Mappet event '{}'", id, exception);
            return false;
        }
    }

    @Override
    public boolean delete(String id) {
        if (!super.delete(id)) return false;
        this.runningEvents.remove(id);
        return true;
    }

    @Override
    public boolean rename(String id, String newId) {
        if (!super.rename(id, newId)) return false;
        this.runningEvents.remove(id);
        this.runningEvents.remove(newId);
        return true;
    }

    private record RunningEvent(CompoundTag tag, EventGraph graph) {}
}
