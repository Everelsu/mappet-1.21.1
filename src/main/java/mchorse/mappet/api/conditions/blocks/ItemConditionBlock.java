package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemConditionBlock extends AbstractConditionBlock {
    public Target target = new Target(TargetMode.PLAYER);
    public ItemCheck check = ItemCheck.INVENTORY;
    public String itemId = "minecraft:diamond";
    public int count = 1;

    @Override
    protected boolean evaluateBlock(DataContext context) {
        ServerPlayer player = this.target.getPlayer(context);
        if (player == null || this.itemId.isBlank()) return false;
        ResourceLocation rl = ResourceLocation.tryParse(this.itemId);
        if (rl == null) return false;
        Item item = BuiltInRegistries.ITEM.get(rl);

        return switch (this.check) {
            case HOLDS -> matchesStack(player.getMainHandItem(), item, this.count)
                    || matchesStack(player.getOffhandItem(), item, this.count);
            case EQUIPMENT -> {
                for (ItemStack armor : player.getInventory().armor) {
                    if (matchesStack(armor, item, this.count)) yield true;
                }
                yield false;
            }
            case INVENTORY -> {
                int total = 0;
                for (ItemStack s : player.getInventory().items) {
                    if (!s.isEmpty() && s.is(item)) total += s.getCount();
                }
                yield total >= this.count;
            }
        };
    }

    private static boolean matchesStack(ItemStack stack, Item item, int count) {
        return !stack.isEmpty() && stack.is(item) && stack.getCount() >= count;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Check", this.check.name());
        tag.putString("Item", this.itemId);
        tag.putInt("Count", this.count);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.check = EnumUtils.getValue(tag.getString("Check"), ItemCheck.values(), ItemCheck.INVENTORY);
        this.itemId = tag.contains("Item") ? tag.getString("Item") : "minecraft:diamond";
        this.count = Math.max(1, tag.contains("Count") ? tag.getInt("Count") : 1);
    }

    public enum ItemCheck {
        HOLDS, EQUIPMENT, INVENTORY
    }
}
