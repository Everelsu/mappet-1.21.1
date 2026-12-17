package mchorse.mappet.api.scripts.code;

import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.npcs.Npc;
import mchorse.mappet.api.states.States;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Script wrapper around a Minecraft 1.21.1 ServerLevel.
 */
public class ScriptWorld {
    private final ServerLevel level;

    public ScriptWorld(ServerLevel level) {
        this.level = level;
    }

    public ServerLevel getMinecraftWorld() {
        return this.level;
    }

    public String getDimensionId() {
        return this.level.dimension().location().toString();
    }

    public long getTime() {
        return this.level.getDayTime();
    }

    public void setTime(long time) {
        this.level.setDayTime(time);
    }

    public long getTotalTime() {
        return this.level.getGameTime();
    }

    public boolean isDay() {
        return this.level.isDay();
    }

    public boolean isNight() {
        return this.level.isNight();
    }

    public String getBlockId(int x, int y, int z) {
        BlockState state = this.level.getBlockState(new BlockPos(x, y, z));
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    public boolean setBlock(String blockId, int x, int y, int z) {
        ResourceLocation rl = ResourceLocation.tryParse(blockId);
        if (rl == null || !BuiltInRegistries.BLOCK.containsKey(rl)) {
            return false;
        }
        Block block = BuiltInRegistries.BLOCK.get(rl);
        return this.level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
    }

    public ScriptBlockState getBlockState(int x, int y, int z) {
        return new ScriptBlockState(this.level.getBlockState(new BlockPos(x, y, z)));
    }

    public boolean setBlockState(ScriptBlockState state, int x, int y, int z) {
        return state != null && this.level.setBlock(new BlockPos(x, y, z), state.getMinecraftBlockState(), 3);
    }

    public ScriptTileEntity getTileEntity(int x, int y, int z) {
        var be = this.level.getBlockEntity(new BlockPos(x, y, z));
        return be != null ? new ScriptTileEntity(be) : null;
    }

    public boolean placeSchematic(String id, int x, int y, int z) {
        return Mappet.schematics != null && Mappet.schematics.placeInWorld(id, this.level, new BlockPos(x, y, z), true);
    }

    public void playSound(String soundId, double x, double y, double z, float volume, float pitch) {
        ResourceLocation rl = ResourceLocation.tryParse(soundId);
        if (rl == null) {
            return;
        }
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(rl);
        if (sound == null) {
            sound = SoundEvent.createVariableRangeEvent(rl);
        }
        this.level.playSound(null, x, y, z, sound, SoundSource.MASTER, volume, pitch);
    }

    public List<ScriptEntity> getEntities(double x1, double y1, double z1, double x2, double y2, double z2) {
        AABB box = new AABB(x1, y1, z1, x2, y2, z2);
        List<ScriptEntity> result = new ArrayList<>();
        for (Entity entity : this.level.getEntities((Entity) null, box, e -> true)) {
            result.add(wrap(entity));
        }
        return result;
    }

    public ScriptNpc spawnNpc(String id, String stateName, double x, double y, double z) {
        EntityNpc npc = MappetRegistries.NPC_ENTITY.get().create(this.level);
        if (npc == null) return null;
        Npc preset = Mappet.npcs != null ? Mappet.npcs.load(id) : null;
        if (preset != null) {
            npc.setState(preset.getState(stateName == null || stateName.isBlank() ? "default" : stateName));
        } else {
            npc.getState().id = id;
            npc.getState().name = id;
            npc.setState(npc.getState());
        }
        npc.moveTo(x, y, z, 0.0F, 0.0F);
        this.level.addFreshEntity(npc);
        return new ScriptNpc(npc);
    }

    public States getStates() {
        return Mappet.states;
    }

    public static ScriptEntity wrap(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof ServerPlayer sp) {
            return new ScriptPlayer(sp);
        }
        if (entity instanceof EntityNpc npc) {
            return new ScriptNpc(npc);
        }
        return new ScriptEntity(entity);
    }
}
