package mchorse.mappet.api.conditions;

import mchorse.mappet.api.conditions.blocks.AbstractConditionBlock;
import mchorse.mappet.api.conditions.blocks.DialogueConditionBlock;
import mchorse.mappet.api.conditions.blocks.EntityConditionBlock;
import mchorse.mappet.api.conditions.blocks.ExpressionConditionBlock;
import mchorse.mappet.api.conditions.blocks.FactionConditionBlock;
import mchorse.mappet.api.conditions.blocks.ItemConditionBlock;
import mchorse.mappet.api.conditions.blocks.MorphConditionBlock;
import mchorse.mappet.api.conditions.blocks.QuestConditionBlock;
import mchorse.mappet.api.conditions.blocks.StateConditionBlock;
import mchorse.mappet.api.conditions.blocks.WorldTimeConditionBlock;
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
 * Evaluates a chain of condition blocks combined with AND/OR logic.
 */
public class Condition implements ICompoundSerializable {
    public static final MapFactory<AbstractConditionBlock> FACTORY = new MapFactory<AbstractConditionBlock>()
            .register("state", StateConditionBlock.class, StateConditionBlock::new, Colors.STATE)
            .register("expression", ExpressionConditionBlock.class, ExpressionConditionBlock::new, Colors.CONDITION)
            .register("world_time", WorldTimeConditionBlock.class, WorldTimeConditionBlock::new, Colors.ACTIVE)
            .register("quest", QuestConditionBlock.class, QuestConditionBlock::new, Colors.QUEST)
            .register("faction", FactionConditionBlock.class, FactionConditionBlock::new, Colors.FACTION)
            .register("item", ItemConditionBlock.class, ItemConditionBlock::new, Colors.ITEM)
            .register("entity", EntityConditionBlock.class, EntityConditionBlock::new, Colors.ENTITY)
            .register("dialogue", DialogueConditionBlock.class, DialogueConditionBlock::new, Colors.DIALOGUE)
            .register("morph", MorphConditionBlock.class, MorphConditionBlock::new, Colors.MORPH);

    public final List<AbstractConditionBlock> blocks = new ArrayList<>();

    public boolean execute(DataContext context) {
        if (this.blocks.isEmpty()) {
            return true;
        }

        boolean value = this.blocks.getFirst().evaluate(context);

        for (int i = 1; i < this.blocks.size(); i++) {
            AbstractConditionBlock block = this.blocks.get(i);
            if (block.or) {
                value = value || block.evaluate(context);
            } else {
                value = value && block.evaluate(context);
            }
        }

        return value;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (AbstractConditionBlock block : this.blocks) {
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
            AbstractConditionBlock block = FACTORY.create(blockTag.getString("Type"));
            if (block != null) {
                block.deserializeNBT(blockTag);
                this.blocks.add(block);
            }
        }
    }
}
