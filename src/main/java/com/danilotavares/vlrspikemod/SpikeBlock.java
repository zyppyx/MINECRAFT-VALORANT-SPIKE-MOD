package com.danilotavares.vlrspikemod;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

public final class SpikeBlock extends BaseEntityBlock {

    public static final MapCodec<SpikeBlock> CODEC =
            simpleCodec(SpikeBlock::new);

    // Intensidade da iluminação: 0 a 15
    public static final IntegerProperty NIVEL_LUZ =
            IntegerProperty.create("nivel_luz", 0, 15);

    public SpikeBlock(Properties properties) {
        super(properties.lightLevel(state -> state.getValue(NIVEL_LUZ)));

        registerDefaultState(
                this.stateDefinition.any().setValue(NIVEL_LUZ, 0)
        );
    }

    @Override
    protected void createBlockStateDefinition(
            StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NIVEL_LUZ);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpikeBlockEntity(pos, state);
    }

    @Override
    public MapCodec<SpikeBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> type) {

        return createTickerHelper(
                type,
                ModBlockEntities.SPIKE,
                SpikeBlockEntity::tick
        );
    }
}