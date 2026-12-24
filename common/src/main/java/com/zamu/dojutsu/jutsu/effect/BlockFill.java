package com.zamu.dojutsu.jutsu.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Poner bloques sin romper nada ni meterlos en nadie (DJT-401). */
final class BlockFill {

    private BlockFill() {
    }

    /** Aire, liquidos y lo que el juego deja tapar. Las flores y las algas no entran ahi, y dejarian agujeros en la pared. */
    static boolean hasRoom(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.TALL_FLOWERS) || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT);
    }

    /**
     * Donde {@link #hasRoom}. Si hay alguien vivo, no lo pone.
     *
     * @param buried a quien si se le ponen encima, o null: a nadie
     */
    static boolean place(ServerLevel level, BlockPos pos, BlockState state, LivingEntity buried) {
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos),
                entity -> entity != buried && entity.isAlive() && !entity.isSpectator()).isEmpty()) {
            return false;
        }
        BlockState old = level.getBlockState(pos);
        Block.dropResources(old, level, pos); // una flor no se pierde
        level.setBlockAndUpdate(pos, state);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, 2, 0.4D, 0.4D, 0.4D, 0.02D);
        return true;
    }
}
