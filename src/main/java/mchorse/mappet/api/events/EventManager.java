package mchorse.mappet.api.events;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.nbt.CompoundTag;

import java.io.File;

public class EventManager extends BaseManager<EventGraph> {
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
        EventGraph graph = this.load(id);
        if (graph == null) {
            return false;
        }
        graph.execute(context);
        return true;
    }
}
