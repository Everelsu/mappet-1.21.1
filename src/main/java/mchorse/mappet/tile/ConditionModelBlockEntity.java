package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.morphs.ConditionModelVariant;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ConditionModelBlockEntity extends BlockEntity {
    public final Checker checker = new Checker();
    public final MorphData morph = new MorphData();
    public boolean isGlobal = false;
    private int clientVariant = -1;
    private int frequency = 5;
    private final ArrayList<ConditionModelVariant> variants = new ArrayList<>();
    private final Map<UUID, Integer> lastSelection = new HashMap<>();
    private CompoundTag legacySettings = new CompoundTag();
    private boolean shadow;

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConditionModelBlockEntity model) {
        if (!(level instanceof ServerLevel serverLevel) || (model.variants.isEmpty() && model.checker.isEmpty())) return;
        long tick = level.getGameTime() + pos.asLong();
        if (Math.floorMod(tick, model.frequency) != 0) return;
        var watchers = serverLevel.getChunkSource().chunkMap.getPlayers(new ChunkPos(pos), false);
        if (watchers.isEmpty()) {
            model.lastSelection.clear();
            return;
        }
        Integer global = model.isGlobal ? model.select(new DataContext(serverLevel).setPos(pos)) : null;
        Map<UUID, Integer> next = new HashMap<>();
        boolean retry = Math.floorMod(tick / model.frequency, Math.max(1, 100 / model.frequency)) == 0;
        for (ServerPlayer player : watchers) {
            int selected = global != null ? global : model.select(new DataContext(player).setPos(pos));
            next.put(player.getUUID(), selected);
            if (retry || !Integer.valueOf(selected).equals(model.lastSelection.get(player.getUUID()))) {
                PacketDistributor.sendToPlayer(player,
                        new MappetNetwork.ModelSelectionPayload(serverLevel.dimension().location(), pos, selected));
            }
        }
        model.lastSelection.clear();
        model.lastSelection.putAll(next);
    }

    private int select(DataContext context) {
        if (!this.variants.isEmpty()) return ConditionModelVariant.select(this.variants, context);
        return this.checker.isEmpty() || this.checker.check(context) ? 0 : -1;
    }

    public void setClientVariant(int selected) { this.clientVariant = selected; }

    public MorphData clientMorph() {
        if (this.variants.isEmpty()) return this.checker.isEmpty() || this.clientVariant == 0 ? this.morph : null;
        return this.clientVariant > 0 && this.clientVariant <= this.variants.size()
                ? this.variants.get(this.clientVariant - 1).morph : null;
    }

    public ConditionModelBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.CONDITION_MODEL_BE.get(), pos, state);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Checker", this.checker.serializeNBT());
        tag.put("Morph", this.morph.serializeNBT());
        tag.putBoolean("Global", this.isGlobal);
        tag.putInt("frequency", this.frequency);
        tag.putBoolean("shadow", this.shadow);
        tag.put("settings", this.legacySettings.copy());
        ListTag list = new ListTag();
        for (ConditionModelVariant variant : this.variants) list.add(variant.write());
        tag.put("list", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.checker.deserializeNBT(tag.getCompound("Checker"));
        this.clientVariant = -1;
        this.lastSelection.clear();
        this.morph.deserializeNBT(tag.getCompound("Morph"));
        this.isGlobal = tag.contains("Global") ? tag.getBoolean("Global") : tag.getBoolean("global");
        this.frequency = tag.contains("frequency") ? Math.clamp(tag.getInt("frequency"), 1, 1200) : 5;
        this.shadow = tag.getBoolean("shadow");
        this.legacySettings = tag.getCompound("settings").copy();
        this.variants.clear();
        ListTag list = tag.getList("list", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) this.variants.add(new ConditionModelVariant(list.getCompound(i)));
    }
}
