package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class DialogueTriggerBlock extends AbstractTriggerBlock {
    public String dialogue = "";

    @Override
    protected void execute(DataContext context) {
        ServerPlayer player = context.getPlayer();
        if (player != null && Mappet.dialogues != null && !this.dialogue.isBlank()) {
            Mappet.dialogues.open(player, this.dialogue, context);
        }
    }

    @Override
    public boolean isEmpty() {
        return this.dialogue.isBlank();
    }

    @Override
    public String stringify() {
        return this.dialogue;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.dialogue);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.dialogue = tag.getString("String");
    }
}
