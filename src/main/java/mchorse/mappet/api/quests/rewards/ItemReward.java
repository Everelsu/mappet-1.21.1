package mchorse.mappet.api.quests.rewards;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemReward extends AbstractReward {
    public String itemId = "minecraft:emerald";
    public int count = 1;

    @Override
    public void reward(ServerPlayer player) {
        ResourceLocation rl = ResourceLocation.tryParse(this.itemId);
        if (rl == null) return;
        Item item = BuiltInRegistries.ITEM.get(rl);
        ItemStack stack = new ItemStack(item, Math.max(1, this.count));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @Override
    public AbstractReward copy() {
        ItemReward copy = new ItemReward();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Item", this.itemId);
        tag.putInt("Count", this.count);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.itemId = tag.contains("Item") ? tag.getString("Item") : "minecraft:emerald";
        this.count = Math.max(1, tag.contains("Count") ? tag.getInt("Count") : 1);
    }
}
