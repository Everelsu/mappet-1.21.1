package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RegionBlockEntity extends BlockEntity {
    public final Trigger onEnter = new Trigger();
    public final Trigger onExit = new Trigger();
    public double radiusX = 3.0;
    public double radiusY = 3.0;
    public double radiusZ = 3.0;
    public int update = 5;

    private final Set<UUID> insidePlayers = new HashSet<>();
    private int tickCounter = 0;

    public RegionBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.REGION_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RegionBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.tickCounter++;
        if (be.tickCounter < Math.max(1, be.update)) {
            return;
        }
        be.tickCounter = 0;

        AABB box = new AABB(
                pos.getX() + 0.5 - be.radiusX, pos.getY() + 0.5 - be.radiusY, pos.getZ() + 0.5 - be.radiusZ,
                pos.getX() + 0.5 + be.radiusX, pos.getY() + 0.5 + be.radiusY, pos.getZ() + 0.5 + be.radiusZ
        );

        List<ServerPlayer> current = serverLevel.getEntitiesOfClass(ServerPlayer.class, box);
        Set<UUID> currentIds = new HashSet<>();

        for (ServerPlayer player : current) {
            currentIds.add(player.getUUID());
            if (be.insidePlayers.add(player.getUUID()) && !be.onEnter.isEmpty()) {
                be.onEnter.trigger(new DataContext(player).setPos(pos));
            }
        }

        be.insidePlayers.removeIf(uuid -> {
            if (!currentIds.contains(uuid)) {
                if (!be.onExit.isEmpty()) {
                    ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(uuid);
                    if (player != null) {
                        be.onExit.trigger(new DataContext(player).setPos(pos));
                    }
                }
                return true;
            }
            return false;
        });
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("OnEnter", this.onEnter.serializeNBT());
        tag.put("OnExit", this.onExit.serializeNBT());
        tag.putDouble("RadiusX", this.radiusX);
        tag.putDouble("RadiusY", this.radiusY);
        tag.putDouble("RadiusZ", this.radiusZ);
        tag.putInt("Update", this.update);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("OnEnter")) this.onEnter.deserializeNBT(tag.getCompound("OnEnter"));
        if (tag.contains("OnExit")) this.onExit.deserializeNBT(tag.getCompound("OnExit"));
        this.radiusX = tag.contains("RadiusX") ? tag.getDouble("RadiusX") : 3.0;
        this.radiusY = tag.contains("RadiusY") ? tag.getDouble("RadiusY") : 3.0;
        this.radiusZ = tag.contains("RadiusZ") ? tag.getDouble("RadiusZ") : 3.0;
        this.update = tag.contains("Update") ? tag.getInt("Update") : 5;
    }
}
