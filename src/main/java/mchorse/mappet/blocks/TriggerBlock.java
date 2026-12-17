package mchorse.mappet.blocks;

import com.mojang.serialization.MapCodec;
import mchorse.mappet.network.BlockEditorNetwork;
import net.minecraft.server.level.ServerPlayer;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.tile.TriggerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class TriggerBlock extends BaseEntityBlock {
    public static final MapCodec<TriggerBlock> CODEC = simpleCodec(TriggerBlock::new);

    public TriggerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isCreative() && !player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof TriggerBlockEntity block) {
                BlockEditorNetwork.open(serverPlayer, block);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TriggerBlockEntity be) {
            if (!be.rightClick.isEmpty()) {
                be.rightClick.trigger(new DataContext(player).setPos(pos).set("x", pos.getX()).set("y", pos.getY()).set("z", pos.getZ()));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof TriggerBlockEntity block) {
            return block.collidable ? block.bounds() : Shapes.empty();
        }
        return Shapes.block();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof TriggerBlockEntity block && !block.bounds().isEmpty()) return block.bounds();
        return Shapes.block();
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TriggerBlockEntity be) {
            if (!be.leftClick.isEmpty()) {
                be.leftClick.trigger(new DataContext(player).setPos(pos).set("x", pos.getX()).set("y", pos.getY()).set("z", pos.getZ()));
            }
        }
        super.attack(state, level, pos, player);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TriggerBlockEntity(pos, state);
    }
}
