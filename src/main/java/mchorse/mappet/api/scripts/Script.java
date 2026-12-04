package mchorse.mappet.api.scripts;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Mappet JavaScript file stored in <world>/mappet/scripts/.
 */
public class Script extends AbstractData {
    public String code = "";
    public boolean unique = false;
    public final List<String> libraries = new ArrayList<>();

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Code", this.code);
        tag.putBoolean("Unique", this.unique);
        ListTag libs = new ListTag();
        for (String lib : this.libraries) {
            libs.add(StringTag.valueOf(lib));
        }
        tag.put("Libraries", libs);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.code = tag.getString("Code");
        this.unique = tag.getBoolean("Unique");
        this.libraries.clear();
        ListTag libs = tag.getList("Libraries", Tag.TAG_STRING);
        for (int i = 0; i < libs.size(); i++) {
            this.libraries.add(libs.getString(i));
        }
    }
}
