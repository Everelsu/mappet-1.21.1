package mchorse.mappet.api.triggers;

import mchorse.mappet.api.triggers.blocks.AbstractTriggerBlock;
import mchorse.mappet.api.triggers.blocks.CommandTriggerBlock;
import mchorse.mappet.api.triggers.blocks.DataTriggerBlock;
import mchorse.mappet.api.triggers.blocks.DialogueTriggerBlock;
import mchorse.mappet.api.triggers.blocks.EventTriggerBlock;
import mchorse.mappet.api.triggers.blocks.ItemTriggerBlock;
import mchorse.mappet.api.triggers.blocks.MorphTriggerBlock;
import mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock;
import mchorse.mappet.api.triggers.blocks.SoundTriggerBlock;
import mchorse.mappet.api.triggers.blocks.StateTriggerBlock;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.factory.MapFactory;
import mchorse.mappet.utils.Colors;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * A Trigger holds an ordered list of trigger blocks executed when an event fires.
 */
public class Trigger implements ICompoundSerializable {
    public static final MapFactory<AbstractTriggerBlock> FACTORY = new MapFactory<AbstractTriggerBlock>()
            .register("command", CommandTriggerBlock.class, CommandTriggerBlock::new, Colors.COMMAND)
            .register("sound", SoundTriggerBlock.class, SoundTriggerBlock::new, Colors.SOUND)
            .register("script", ScriptTriggerBlock.class, ScriptTriggerBlock::new, Colors.SCRIPT)
            .register("state", StateTriggerBlock.class, StateTriggerBlock::new, Colors.STATE)
            .register("dialogue", DialogueTriggerBlock.class, DialogueTriggerBlock::new, Colors.DIALOGUE)
            .register("event", EventTriggerBlock.class, EventTriggerBlock::new, Colors.EVENT)
            .register("item", ItemTriggerBlock.class, ItemTriggerBlock::new, Colors.ITEM)
            .register("morph", MorphTriggerBlock.class, MorphTriggerBlock::new, Colors.MORPH)
            .register("data", DataTriggerBlock.class, DataTriggerBlock::new, Colors.ACTIVE);

    public final List<AbstractTriggerBlock> blocks = new ArrayList<>();

    public void trigger(DataContext context) {
        for (AbstractTriggerBlock block : this.blocks) {
            block.trigger(context);
        }
    }

    public boolean isEmpty() {
        if (this.blocks.isEmpty()) {
            return true;
        }
        for (AbstractTriggerBlock block : this.blocks) {
            if (!block.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (AbstractTriggerBlock block : this.blocks) {
            CompoundTag blockTag = block.serializeNBT();
            blockTag.putString("Type", FACTORY.getType(block));
            list.add(blockTag);
        }
        tag.put("Blocks", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.blocks.clear();
        ListTag list = tag.getList("Blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag blockTag = list.getCompound(i);
            AbstractTriggerBlock block = FACTORY.create(blockTag.getString("Type"));
            if (block != null) {
                block.deserializeNBT(blockTag);
                this.blocks.add(block);
            }
        }
    }
}
