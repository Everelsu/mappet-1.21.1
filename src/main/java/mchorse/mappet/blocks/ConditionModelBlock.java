package mchorse.mappet.blocks;

import com.mojang.serialization.MapCodec;
import mchorse.mappet.tile.ConditionModelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ConditionModelBlock extends BaseEntityBlock {
    public static final MapCodec<ConditionModelBlock> CODEC = simpleCodec(ConditionModelBlock::new);

    public ConditionModelBlock(Properties properties) {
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConditionModelBlockEntity(pos, state);
    }
}
