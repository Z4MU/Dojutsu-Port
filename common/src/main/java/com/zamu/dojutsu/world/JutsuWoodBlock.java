package com.zamu.dojutsu.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Madera de jutsu (DJT-431): lo mismo que {@link JutsuIceBlock}, pero al acabar se seca y se deshace en astillas. No arde ni da troncos.
 */
public class JutsuWoodBlock extends JutsuIceBlock {

    private static final MapCodec<JutsuWoodBlock> CODEC = simpleCodec(JutsuWoodBlock::new);

    public JutsuWoodBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends JutsuWoodBlock> codec() {
        return CODEC;
    }

    @Override
    protected void meltDust(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 3, 0.4D, 0.4D, 0.4D, 0.0D);
    }
}
