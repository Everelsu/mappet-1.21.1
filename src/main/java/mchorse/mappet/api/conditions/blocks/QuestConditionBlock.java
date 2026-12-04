package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.Quests;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class QuestConditionBlock extends AbstractConditionBlock {
    public String id = "";
    public Target target = new Target(TargetMode.PLAYER);
    public Check check = Check.COMPLETED;

    @Override
    protected boolean evaluateBlock(DataContext context) {
        ServerPlayer player = this.target.getPlayer(context);
        if (player == null || this.id.isBlank()) {
            return false;
        }
        Quests quests = MappetAttachments.getQuests(player);
        return switch (this.check) {
            case ABSENT -> !quests.has(this.id) && !MappetAttachments.getStates(player).wasQuestCompleted(this.id);
            case PRESENT -> quests.has(this.id);
            case COMPLETED -> MappetAttachments.getStates(player).wasQuestCompleted(this.id);
            case IS_COMPLETABLE -> {
                Quest q = quests.getByName(this.id);
                yield q != null && q.isComplete(player);
            }
        };
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Id", this.id);
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Check", this.check.name());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.id = tag.getString("Id");
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.check = EnumUtils.getValue(tag.getString("Check"), Check.values(), Check.COMPLETED);
    }

    public enum Check {
        ABSENT, PRESENT, COMPLETED, IS_COMPLETABLE
    }
}
