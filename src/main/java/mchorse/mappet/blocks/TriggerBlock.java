package mchorse.mappet.blocks;

import com.mojang.serialization.MapCodec;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.tile.TriggerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TriggerBlockEntity be) {
            if (!be.rightClick.isEmpty()) {
                be.rightClick.trigger(new DataContext(player).setPos(pos));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TriggerBlockEntity be) {
            if (!be.leftClick.isEmpty()) {
                be.leftClick.trigger(new DataContext(player).setPos(pos));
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
