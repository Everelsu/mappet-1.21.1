package mchorse.mappet.api.triggers.blocks;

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

public class ItemTriggerBlock extends AbstractTriggerBlock {
    public Target target = new Target(TargetMode.PLAYER);
    public Mode mode = Mode.GIVE;
    public String itemId = "minecraft:diamond";
    public int count = 1;

    @Override
    protected void execute(DataContext context) {
        ServerPlayer player = this.target.getPlayer(context);
        if (player == null || this.itemId.isBlank()) return;
        ResourceLocation rl = ResourceLocation.tryParse(this.itemId);
        if (rl == null) return;
        Item item = BuiltInRegistries.ITEM.get(rl);

        if (this.mode == Mode.GIVE) {
            ItemStack stack = new ItemStack(item, Math.max(1, this.count));
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        } else {
            int remaining = Math.max(1, this.count);
            for (ItemStack s : player.getInventory().items) {
                if (!s.isEmpty() && s.is(item) && remaining > 0) {
                    int take = Math.min(remaining, s.getCount());
                    s.shrink(take);
                    remaining -= take;
                }
            }
        }
    }

    @Override
    public boolean isEmpty() {
        return this.itemId.isBlank();
    }

    @Override
    public String stringify() {
        return this.mode.name().toLowerCase() + " " + this.itemId + " x" + this.count;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Mode", this.mode.name());
        tag.putString("Item", this.itemId);
        tag.putInt("Count", this.count);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.mode = EnumUtils.getValue(tag.getString("Mode"), Mode.values(), Mode.GIVE);
        this.itemId = tag.contains("Item") ? tag.getString("Item") : "minecraft:diamond";
        this.count = Math.max(1, tag.contains("Count") ? tag.getInt("Count") : 1);
    }

    public enum Mode {
        GIVE, TAKE
    }
}
