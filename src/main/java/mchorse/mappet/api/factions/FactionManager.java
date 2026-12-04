package mchorse.mappet.api.factions;

import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.nbt.CompoundTag;

import java.io.File;

public class FactionManager extends BaseManager<Faction> {
    public FactionManager(File folder) {
        super(folder);
    }

    @Override
    protected Faction createData(String id, CompoundTag tag) {
        Faction faction = new Faction();
        if (tag != null) {
            faction.deserializeNBT(tag);
        }
        return faction;
    }
}
