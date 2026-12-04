package mchorse.mappet.api.crafting;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Mappet crafting recipe with ingredient list, outputs, condition checker, and craft trigger.
 */
public class CraftingRecipe implements ICompoundSerializable {
    public String title = "";
    public String description = "";
    public final List<ItemEntry> inputs = new ArrayList<>();
    public final List<ItemEntry> outputs = new ArrayList<>();
    public final Checker visible = new Checker();
    public final Trigger trigger = new Trigger();

    public boolean isPlayerHasAll(ServerPlayer player) {
        for (ItemEntry entry : this.inputs) {
            if (countItem(player, entry.itemId) < entry.count) {
                return false;
            }
        }
        return true;
    }

    public boolean craft(ServerPlayer player) {
        if (!this.isPlayerHasAll(player)) {
            return false;
        }
        for (ItemEntry entry : this.inputs) {
            consumeItem(player, entry.itemId, entry.count);
        }
        for (ItemEntry entry : this.outputs) {
            ResourceLocation rl = ResourceLocation.tryParse(entry.itemId);
            if (rl != null) {
                Item item = BuiltInRegistries.ITEM.get(rl);
                ItemStack stack = new ItemStack(item, Math.max(1, entry.count));
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
        if (!this.trigger.isEmpty()) {
            this.trigger.trigger(new DataContext(player));
        }
        return true;
    }

    private static int countItem(ServerPlayer player, String itemId) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return 0;
        Item target = BuiltInRegistries.ITEM.get(rl);
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(target)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeItem(ServerPlayer player, String itemId, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return;
        Item target = BuiltInRegistries.ITEM.get(rl);
        int remaining = count;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(target) && remaining > 0) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Title", this.title);
        tag.putString("Description", this.description);
        tag.put("Inputs", serializeEntries(this.inputs));
        tag.put("Outputs", serializeEntries(this.outputs));
        if (!this.visible.isEmpty()) tag.put("Visible", this.visible.serializeNBT());
        if (!this.trigger.isEmpty()) tag.put("Trigger", this.trigger.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.title = tag.getString("Title");
        this.description = tag.getString("Description");
        deserializeEntries(tag.getList("Inputs", Tag.TAG_COMPOUND), this.inputs);
        deserializeEntries(tag.getList("Outputs", Tag.TAG_COMPOUND), this.outputs);
        if (tag.contains("Visible")) this.visible.deserializeNBT(tag.getCompound("Visible"));
        if (tag.contains("Trigger")) this.trigger.deserializeNBT(tag.getCompound("Trigger"));
    }

    private static ListTag serializeEntries(List<ItemEntry> list) {
        ListTag out = new ListTag();
        for (ItemEntry e : list) {
            CompoundTag t = new CompoundTag();
            t.putString("Item", e.itemId);
            t.putInt("Count", e.count);
            out.add(t);
        }
        return out;
    }

    private static void deserializeEntries(ListTag list, List<ItemEntry> target) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            target.add(new ItemEntry(t.getString("Item"), Math.max(1, t.getInt("Count"))));
        }
    }

    public record ItemEntry(String itemId, int count) {}
}
