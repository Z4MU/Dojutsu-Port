package com.zamu.dojutsu.world;

import com.mojang.serialization.MapCodec;
import com.zamu.dojutsu.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El hielo de jutsu de Frozen Waste (F11/DJT-416). Sus picos miran hacia donde iba el jutsu, que es cualquier angulo, y un modelo de bloque
 * no puede girarse asi: el suyo esta vacio y los dibuja el cliente con lo que guarda {@link JutsuSpikesBlockEntity}.
 */
public final class JutsuSpikesBlock extends JutsuIceBlock {

    private static final MapCodec<JutsuSpikesBlock> CODEC = simpleCodec(JutsuSpikesBlock::new);

    public JutsuSpikesBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<JutsuSpikesBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends JutsuIceBlockEntity> entityType() {
        return ModBlockEntities.JUTSU_SPIKES.get();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JutsuSpikesBlockEntity(pos, state);
    }
}
