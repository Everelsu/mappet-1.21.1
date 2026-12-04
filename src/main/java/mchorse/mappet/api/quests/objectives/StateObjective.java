package mchorse.mappet.api.quests.objectives;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class StateObjective extends AbstractObjective {
    public String expression = "";

    @Override
    public boolean isComplete(ServerPlayer player) {
        if (this.expression.isBlank() || Mappet.expressions == null) {
            return false;
        }
        return Mappet.expressions.evalBoolean(this.expression, new DataContext(player));
    }

    @Override
    public void complete(ServerPlayer player) {}

    @Override
    public String stringify(ServerPlayer player) {
        return this.message.isEmpty() ? this.expression : this.message;
    }

    @Override
    public AbstractObjective copy() {
        StateObjective copy = new StateObjective();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Expression", this.expression);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.expression = tag.getString("Expression");
    }
}
