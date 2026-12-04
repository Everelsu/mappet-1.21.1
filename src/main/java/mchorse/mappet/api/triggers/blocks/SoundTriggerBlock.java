package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.api.utils.DataContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class SoundTriggerBlock extends AbstractTriggerBlock {
    public String sound = "";
    public float volume = 1.0F;
    public float pitch = 1.0F;

    @Override
    protected void execute(DataContext context) {
        if (this.sound.isBlank() || context.world == null) {
            return;
        }
        ResourceLocation rl = ResourceLocation.tryParse(context.process(this.sound));
        if (rl == null) {
            return;
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(rl);
        if (event == null) {
            event = SoundEvent.createVariableRangeEvent(rl);
        }
        Vec3 pos = context.getPosition();
        context.world.playSound(null, pos.x, pos.y, pos.z, event, SoundSource.MASTER, this.volume, this.pitch);
    }

    @Override
    public boolean isEmpty() {
        return this.sound.isBlank();
    }

    @Override
    public String stringify() {
        return this.sound;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.sound);
        tag.putFloat("Volume", this.volume);
        tag.putFloat("Pitch", this.pitch);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.sound = tag.getString("String");
        this.volume = tag.contains("Volume") ? tag.getFloat("Volume") : 1.0F;
        this.pitch = tag.contains("Pitch") ? tag.getFloat("Pitch") : 1.0F;
    }
}
