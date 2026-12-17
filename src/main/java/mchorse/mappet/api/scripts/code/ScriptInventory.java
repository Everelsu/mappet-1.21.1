package mchorse.mappet.api.scripts.code;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Script wrapper around a Minecraft Container (player inventory, chest, etc.).
 */
public class ScriptInventory {
    private final Container container;

    public ScriptInventory(Container container) {
        this.container = container;
    }

    public Container getMinecraftInventory() {
        return this.container;
    }

    public int size() {
        return this.container.getContainerSize();
    }

    public ScriptItemStack getStack(int index) {
        if (index < 0 || index >= this.size()) return new ScriptItemStack(ItemStack.EMPTY);
        return new ScriptItemStack(this.container.getItem(index));
    }

    public void setStack(int index, ScriptItemStack stack) {
        if (index < 0 || index >= this.size()) return;
        this.container.setItem(index, stack == null ? ItemStack.EMPTY : stack.getMinecraftItemStack().copy());
        this.container.setChanged();
    }

    public void clear() {
        this.container.clearContent();
        this.container.setChanged();
    }

    public int count(String itemId) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return 0;
        Item target = BuiltInRegistries.ITEM.get(rl);
        int total = 0;
        for (int i = 0; i < this.size(); i++) {
            ItemStack s = this.container.getItem(i);
            if (!s.isEmpty() && s.is(target)) {
                total += s.getCount();
            }
        }
        return total;
    }

    public boolean has(String itemId, int count) {
        return this.count(itemId) >= count;
    }

    public int remove(String itemId, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null || count <= 0) return 0;
        Item target = BuiltInRegistries.ITEM.get(rl);
        int remaining = count;
        for (int i = 0; i < this.size() && remaining > 0; i++) {
            ItemStack s = this.container.getItem(i);
            if (!s.isEmpty() && s.is(target)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        this.container.setChanged();
        return count - remaining;
    }
}
