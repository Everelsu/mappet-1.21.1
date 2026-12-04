package mchorse.mappet.api.crafting;

import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.nbt.CompoundTag;

import java.io.File;

public class CraftingManager extends BaseManager<CraftingTable> {
    public CraftingManager(File folder) {
        super(folder);
    }

    @Override
    protected CraftingTable createData(String id, CompoundTag tag) {
        CraftingTable table = new CraftingTable();
        if (tag != null) {
            table.deserializeNBT(tag);
        }
        return table;
    }
}
