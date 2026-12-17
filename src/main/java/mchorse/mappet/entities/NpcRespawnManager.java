package mchorse.mappet.entities;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.npcs.NpcState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Tracks dead EntityNpcs configured with `respawn = true` and respawns them after `respawnDelay` ticks.
 */
public class NpcRespawnManager {
    private final List<PendingRespawn> queue = new ArrayList<>();

    public void scheduleRespawn(EntityNpc npc) {
        NpcState state = npc.getState();
        if (!state.respawn || npc.level().isClientSide) {
            return;
        }
        NpcState copy = state.copy();
        copy.health = copy.maxHealth;
        double rx = state.respawnSaveUUID ? npc.getX() : (state.hasPost ? state.postPosition.getX() + 0.5 : npc.getX());
        double ry = state.respawnSaveUUID ? npc.getY() : (state.hasPost ? state.postPosition.getY() : npc.getY());
        double rz = state.respawnSaveUUID ? npc.getZ() : (state.hasPost ? state.postPosition.getZ() + 0.5 : npc.getZ());
        this.queue.add(new PendingRespawn(
                npc.level().dimension().location(),
                rx, ry, rz,
                npc.getYRot(),
                copy,
                Math.max(1, state.respawnDelay)
        ));
    }

    public void scheduleRaw(ResourceLocation dim, double x, double y, double z, NpcState state, int delayTicks) {
        this.queue.add(new PendingRespawn(dim, x, y, z, 0.0F, state.copy(), Math.max(1, delayTicks)));
    }

    public int getPendingCount() {
        return this.queue.size();
    }

    public void tick(MinecraftServer server) {
        if (this.queue.isEmpty()) return;
        Iterator<PendingRespawn> it = this.queue.iterator();
        while (it.hasNext()) {
            PendingRespawn entry = it.next();
            entry.ticksLeft--;
            if (entry.ticksLeft <= 0) {
                if (server != null) {
                    ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, entry.dimension);
                    ServerLevel level = server.getLevel(key);
                    if (level != null) {
                        EntityNpc spawned = MappetRegistries.NPC_ENTITY.get().create(level);
                        if (spawned != null) {
                            spawned.setState(entry.state);
                            spawned.moveTo(entry.x, entry.y, entry.z, entry.yaw, 0.0F);
                            level.addFreshEntity(spawned);
                        }
                    }
                }
                it.remove();
            }
        }
    }

    public void clear() {
        this.queue.clear();
    }

    private static class PendingRespawn {
        final ResourceLocation dimension;
        final double x, y, z;
        final float yaw;
        final NpcState state;
        int ticksLeft;

        PendingRespawn(ResourceLocation dimension, double x, double y, double z, float yaw, NpcState state, int ticksLeft) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.state = state;
            this.ticksLeft = ticksLeft;
        }
    }
}
