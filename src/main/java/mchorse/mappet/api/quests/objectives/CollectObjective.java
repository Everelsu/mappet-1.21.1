package mchorse.mappet.api.quests.objectives;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class CollectObjective extends AbstractObjective {
    public String itemId = "minecraft:diamond";
    public int count = 1;
    public boolean consume = true;

    public int countInInventory(ServerPlayer player) {
        if (player == null) return 0;
        ResourceLocation rl = ResourceLocation.tryParse(this.itemId);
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

    @Override
    public boolean isComplete(ServerPlayer player) {
        return this.countInInventory(player) >= this.count;
    }

    @Override
    public void complete(ServerPlayer player) {
        if (!this.consume || player == null) return;
        ResourceLocation rl = ResourceLocation.tryParse(this.itemId);
        if (rl == null) return;
        Item target = BuiltInRegistries.ITEM.get(rl);
        int remaining = this.count;
        for (int i = 0; i < player.getInventory().items.size() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!stack.isEmpty() && stack.is(target)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    @Override
    public String stringify(ServerPlayer player) {
        String label = this.message.isEmpty() ? ("Collect " + this.itemId) : this.message;
        return label + " (" + Math.min(this.count, this.countInInventory(player)) + "/" + this.count + ")";
    }

    @Override
    public AbstractObjective copy() {
        CollectObjective copy = new CollectObjective();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Item", this.itemId);
        tag.putInt("Count", this.count);
        tag.putBoolean("Consume", this.consume);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.itemId = tag.contains("Item") ? tag.getString("Item") : "minecraft:diamond";
        this.count = Math.max(1, tag.contains("Count") ? tag.getInt("Count") : 1);
        this.consume = !tag.contains("Consume") || tag.getBoolean("Consume");
    }
}
