package mchorse.mappet.api.quests;

import mchorse.mappet.api.quests.objectives.AbstractObjective;
import mchorse.mappet.api.quests.objectives.CollectObjective;
import mchorse.mappet.api.quests.objectives.KillObjective;
import mchorse.mappet.api.quests.objectives.StateObjective;
import mchorse.mappet.api.quests.rewards.AbstractReward;
import mchorse.mappet.api.quests.rewards.CommandReward;
import mchorse.mappet.api.quests.rewards.ItemReward;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.factory.MapFactory;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.utils.Colors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Quest definition with objectives, rewards, and lifecycle triggers.
 */
public class Quest extends AbstractData {
    public static final MapFactory<AbstractObjective> OBJECTIVES = new MapFactory<AbstractObjective>()
            .register("kill", KillObjective.class, KillObjective::new, Colors.NEGATIVE)
            .register("collect", CollectObjective.class, CollectObjective::new, Colors.ITEM)
            .register("state", StateObjective.class, StateObjective::new, Colors.STATE);

    public static final MapFactory<AbstractReward> REWARDS = new MapFactory<AbstractReward>()
            .register("item", ItemReward.class, ItemReward::new, Colors.ITEM)
            .register("command", CommandReward.class, CommandReward::new, Colors.COMMAND);

    public String title = "";
    public String story = "";
    public boolean cancelable = true;
    public boolean instant = false;
    public boolean visible = true;

    public final List<AbstractObjective> objectives = new ArrayList<>();
    public final List<AbstractReward> rewards = new ArrayList<>();

    public Trigger accept = new Trigger();
    public Trigger decline = new Trigger();
    public Trigger complete = new Trigger();

    public String getTitle() {
        return this.title.isEmpty() ? this.getId() : this.title;
    }

    public boolean isComplete(ServerPlayer player) {
        if (this.objectives.isEmpty()) {
            return true;
        }
        for (AbstractObjective obj : this.objectives) {
            if (!obj.isComplete(player)) {
                return false;
            }
        }
        return true;
    }

    public boolean rewardIfComplete(ServerPlayer player) {
        if (!this.isComplete(player)) {
            return false;
        }
        for (AbstractObjective obj : this.objectives) {
            obj.complete(player);
        }
        for (AbstractReward reward : this.rewards) {
            reward.reward(player);
        }
        MappetAttachments.getStates(player).completeQuest(this.getId());
        if (!this.complete.isEmpty()) {
            this.complete.trigger(new DataContext(player));
        }
        return true;
    }

    public Quest copy() {
        Quest copy = new Quest();
        copy.setId(this.getId());
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", this.getId());
        tag.putString("Title", this.title);
        tag.putString("Story", this.story);
        tag.putBoolean("Cancelable", this.cancelable);
        tag.putBoolean("Instant", this.instant);
        tag.putBoolean("Visible", this.visible);

        ListTag objList = new ListTag();
        for (AbstractObjective obj : this.objectives) {
            CompoundTag t = obj.serializeNBT();
            t.putString("Type", OBJECTIVES.getType(obj));
            objList.add(t);
        }
        tag.put("Objectives", objList);

        ListTag rewList = new ListTag();
        for (AbstractReward reward : this.rewards) {
            CompoundTag t = reward.serializeNBT();
            t.putString("Type", REWARDS.getType(reward));
            rewList.add(t);
        }
        tag.put("Rewards", rewList);

        if (!this.accept.isEmpty()) tag.put("Accept", this.accept.serializeNBT());
        if (!this.decline.isEmpty()) tag.put("Decline", this.decline.serializeNBT());
        if (!this.complete.isEmpty()) tag.put("Complete", this.complete.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("Id")) this.setId(tag.getString("Id"));
        this.title = tag.getString("Title");
        this.story = tag.getString("Story");
        this.cancelable = !tag.contains("Cancelable") || tag.getBoolean("Cancelable");
        this.instant = tag.getBoolean("Instant");
        this.visible = !tag.contains("Visible") || tag.getBoolean("Visible");

        this.objectives.clear();
        ListTag objList = tag.getList("Objectives", Tag.TAG_COMPOUND);
        for (int i = 0; i < objList.size(); i++) {
            CompoundTag t = objList.getCompound(i);
            AbstractObjective obj = OBJECTIVES.create(t.getString("Type"));
            if (obj != null) {
                obj.deserializeNBT(t);
                this.objectives.add(obj);
            }
        }

        this.rewards.clear();
        ListTag rewList = tag.getList("Rewards", Tag.TAG_COMPOUND);
        for (int i = 0; i < rewList.size(); i++) {
            CompoundTag t = rewList.getCompound(i);
            AbstractReward rew = REWARDS.create(t.getString("Type"));
            if (rew != null) {
                rew.deserializeNBT(t);
                this.rewards.add(rew);
            }
        }

        if (tag.contains("Accept")) this.accept.deserializeNBT(tag.getCompound("Accept"));
        if (tag.contains("Decline")) this.decline.deserializeNBT(tag.getCompound("Decline"));
        if (tag.contains("Complete")) this.complete.deserializeNBT(tag.getCompound("Complete"));
    }
}
