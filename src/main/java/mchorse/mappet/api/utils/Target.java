package mchorse.mappet.api.utils;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.states.States;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class Target implements ICompoundSerializable {
    public TargetMode target = TargetMode.SUBJECT;
    public String selector = "";

    public Target() {}

    public Target(TargetMode target) {
        this.target = target;
    }

    public Entity getEntity(DataContext context) {
        return switch (this.target) {
            case SUBJECT -> context.subject;
            case OBJECT -> context.object;
            case PLAYER -> context.getPlayer();
            case NPC -> context.getNpc();
            case SELECTOR -> context.resolveSelector(this.selector);
            case GLOBAL -> null;
        };
    }

    public ServerPlayer getPlayer(DataContext context) {
        Entity entity = this.getEntity(context);
        return entity instanceof ServerPlayer sp ? sp : context.getPlayer();
    }

    public States getStates(DataContext context) {
        if (this.target == TargetMode.GLOBAL) {
            return Mappet.states;
        }
        Entity entity = this.getEntity(context);
        if (entity != null) {
            return MappetAttachments.getStates(entity);
        }
        return Mappet.states;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Target", this.target.name());
        if (!this.selector.isEmpty()) {
            tag.putString("Selector", this.selector);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("Target")) {
            this.target = EnumUtils.getValue(tag.getString("Target"), TargetMode.values(), TargetMode.SUBJECT);
        }
        if (tag.contains("Selector")) {
            this.selector = tag.getString("Selector");
        }
    }
}
