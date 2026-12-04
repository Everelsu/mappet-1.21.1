package mchorse.mappet.api.crafting;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

public class CraftingTable extends AbstractData {
    public String title = "";
    public String action = "Craft";
    public final List<CraftingRecipe> recipes = new ArrayList<>();

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Title", this.title);
        tag.putString("Action", this.action);
        ListTag list = new ListTag();
        for (CraftingRecipe r : this.recipes) {
            list.add(r.serializeNBT());
        }
        tag.put("Recipes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.title = tag.getString("Title");
        this.action = tag.contains("Action") ? tag.getString("Action") : "Craft";
        this.recipes.clear();
        ListTag list = tag.getList("Recipes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CraftingRecipe r = new CraftingRecipe();
            r.deserializeNBT(list.getCompound(i));
            this.recipes.add(r);
        }
    }
}
