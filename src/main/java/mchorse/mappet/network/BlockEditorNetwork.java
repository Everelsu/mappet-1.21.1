package mchorse.mappet.network;

import mchorse.mappet.Mappet;
import mchorse.mappet.client.MappetClientHandlers;
import mchorse.mappet.tile.ConditionModelBlockEntity;
import mchorse.mappet.tile.EmitterBlockEntity;
import mchorse.mappet.tile.RegionBlockEntity;
import mchorse.mappet.tile.TriggerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BlockEditorNetwork {
    private BlockEditorNetwork() {}

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (packet, context) -> {
            if (FMLEnvironment.dist.isClient()) {
                MappetClientHandlers.openBlockEditor(packet);
            }
        });
        registrar.playToServer(Save.TYPE, Save.CODEC, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) save(player, packet);
        });
    }

    public static void open(ServerPlayer player, BlockEntity block) {
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("mappet.editor.permission"), true);
            return;
        }
        String type = blockType(block);
        if (!type.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new Open(block.getBlockPos(), type,
                    player.serverLevel().dimension().location(), block.saveCustomOnly(player.registryAccess())));
        }
    }

    private static void save(ServerPlayer player, Save packet) {
        var level = player.serverLevel();
        BlockPos pos = packet.pos();
        if (!player.hasPermissions(2) || !player.isCreative()
                || !player.serverLevel().dimension().location().equals(packet.dimension())
                || !level.hasChunkAt(pos)) return;
        if (!player.canInteractWithBlock(pos, 0)
                && !(isDirectoryBlock(packet.kind()) && withinDirectoryRange(player, pos))) return;

        BlockEntity block = level.getBlockEntity(pos);
        if (block == null || !blockType(block).equals(packet.kind())) return;

        CompoundTag current = block.saveCustomOnly(level.registryAccess());
        CompoundTag merged = current.copy();
        for (String key : packet.changes().getAllKeys()) {
            Tag value = packet.changes().get(key);
            Tag existing = current.get(key);
            if (existing == null || value.getId() != existing.getId()
                    || value instanceof NumericTag number && !validNumber(key, number)
                    || value instanceof ListTag list && !validList(key, list, (ListTag) existing)) {
                player.sendSystemMessage(Component.translatable("mappet.editor.invalid", key));
                return;
            }
            if (!existing.equals(packet.original().get(key))) {
                player.sendSystemMessage(Component.translatable("mappet.editor.changed"));
                return;
            }
            merged.put(key, value.copy());
        }

        try {
            block.loadCustomOnly(merged, level.registryAccess());
            block.setChanged();
            level.sendBlockUpdated(pos, block.getBlockState(), block.getBlockState(), Block.UPDATE_CLIENTS);
        } catch (RuntimeException exception) {
            block.loadCustomOnly(current, level.registryAccess());
            Mappet.LOGGER.warn("Invalid block editor data at {}", pos, exception);
            player.sendSystemMessage(Component.translatable("mappet.editor.invalid", packet.kind()));
        }
    }

    static void handleDirectory(ServerPlayer player, String panel, String action, String id) {
        String kind = panel.equals("regions") ? "region" : "condition_model";
        if (action.equals("list")) {
            PacketDistributor.sendToPlayer(player, new MappetNetwork.ContentListPayload(panel, listNearby(player, kind)));
        } else if (action.equals("load")) {
            String[] coordinates = id.split(" ", -1);
            if (coordinates.length != 3) return;
            if (!player.isCreative()) {
                player.displayClientMessage(Component.translatable("mappet.block_directory.creative"), true);
                return;
            }
            BlockPos pos = new BlockPos(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1]), Integer.parseInt(coordinates[2]));
            var level = player.serverLevel();
            if (!withinDirectoryRange(player, pos) || !level.hasChunkAt(pos)) {
                player.displayClientMessage(Component.translatable("mappet.block_directory.unavailable"), true);
                return;
            }
            BlockEntity block = level.getBlockEntity(pos);
            if (block != null && kind.equals(blockType(block))) open(player, block);
            else player.displayClientMessage(Component.translatable("mappet.block_directory.unavailable"), true);
        }
    }

    private static List<String> listNearby(ServerPlayer player, String kind) {
        var level = player.serverLevel();
        ChunkPos center = player.chunkPosition();
        int range = directoryRange(player);
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = center.x - range; x <= center.x + range; x++) {
            for (int z = center.z - range; z <= center.z + range; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                chunk.getBlockEntities().forEach((pos, entity) -> {
                    if (kind.equals(blockType(entity))) blocks.add(pos);
                });
            }
        }
        BlockPos origin = player.blockPosition();
        blocks.sort(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
        return blocks.stream().limit(512).map(pos -> pos.getX() + " " + pos.getY() + " " + pos.getZ()).toList();
    }

    private static int directoryRange(ServerPlayer player) {
        return Math.min(20, player.server.getPlayerList().getViewDistance());
    }

    private static boolean withinDirectoryRange(ServerPlayer player, BlockPos pos) {
        ChunkPos chunk = player.chunkPosition();
        int range = directoryRange(player);
        return Math.abs((long) chunk.x - (pos.getX() >> 4)) <= range
                && Math.abs((long) chunk.z - (pos.getZ() >> 4)) <= range;
    }

    private static boolean isDirectoryBlock(String type) {
        return type.equals("region") || type.equals("condition_model");
    }

    private static boolean validNumber(String key, NumericTag number) {
        double value = number.getAsDouble();
        return Double.isFinite(value) && (!key.startsWith("Radius") || value >= 0)
                && (!key.equals("Update") || value >= 1)
                && (!key.equals("Delay") || value >= 0)
                && (!key.equals("frequency") || value >= 1 && value <= 1200);
    }

    private static boolean validList(String key, ListTag list, ListTag existing) {
        if (key.equals("BoundingBoxPos1") || key.equals("BoundingBoxPos2")) {
            return list.getElementType() == Tag.TAG_DOUBLE && list.size() == 3 && list.stream().allMatch(value -> {
                double axis = ((NumericTag) value).getAsDouble();
                return Double.isFinite(axis) && axis >= 0 && axis <= 1;
            });
        }
        return list.isEmpty() || list.getElementType() == Tag.TAG_COMPOUND && list.size() <= Math.max(128, existing.size());
    }

    private static String blockType(BlockEntity block) {
        return switch (block) {
            case TriggerBlockEntity ignored -> "trigger";
            case EmitterBlockEntity ignored -> "emitter";
            case RegionBlockEntity ignored -> "region";
            case ConditionModelBlockEntity ignored -> "condition_model";
            default -> "";
        };
    }

    public record Open(BlockPos pos, String kind, ResourceLocation dimension, CompoundTag data) implements CustomPacketPayload {
        static final Type<Open> TYPE = new Type<>(Mappet.id("open_block_editor"));
        static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Open::pos, ByteBufCodecs.STRING_UTF8, Open::kind,
                ResourceLocation.STREAM_CODEC, Open::dimension, ByteBufCodecs.COMPOUND_TAG, Open::data, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public record Save(BlockPos pos, String kind, ResourceLocation dimension, CompoundTag original, CompoundTag changes) implements CustomPacketPayload {
        static final Type<Save> TYPE = new Type<>(Mappet.id("save_block_editor"));
        static final StreamCodec<FriendlyByteBuf, Save> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Save::pos, ByteBufCodecs.STRING_UTF8, Save::kind,
                ResourceLocation.STREAM_CODEC, Save::dimension, ByteBufCodecs.COMPOUND_TAG, Save::original, ByteBufCodecs.COMPOUND_TAG, Save::changes, Save::new);

        @Override
        public Type<Save> type() {
            return TYPE;
        }
    }
}
