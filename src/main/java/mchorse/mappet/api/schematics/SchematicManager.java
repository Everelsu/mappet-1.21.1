package mchorse.mappet.api.schematics;

import mchorse.mappet.api.utils.manager.BaseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.io.File;

public class SchematicManager extends BaseManager<Schematic> {
    public SchematicManager(File folder) {
        super(folder);
    }

    @Override
    protected Schematic createData(String id, CompoundTag tag) {
        Schematic s = new Schematic();
        if (tag != null) {
            s.deserializeNBT(tag);
        }
        return s;
    }

    public boolean saveFromWorld(String id, ServerLevel level, BlockPos pos1, BlockPos pos2) {
        Schematic s = new Schematic();
        s.setId(id);
        s.loadFromWorld(level, pos1, pos2);
        return this.save(id, s);
    }

    public boolean placeInWorld(String id, ServerLevel level, BlockPos origin, boolean placeAir) {
        Schematic s = this.load(id);
        if (s == null) return false;
        s.placeInWorld(level, origin, placeAir);
        return true;
    }
}
