package com.zamu.dojutsu.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Como sale del suelo un golem (F11/DJT-333). Aparte de la entidad para poder probarlo sin Minecraft. */
final class GolemRise {

    private final int ticks;
    private final float depth;

    private int risen; // cada lado cuenta los suyos

    /** @param depth desde cuanto mas abajo sale, en bloques: su altura */
    GolemRise(int ticks, float depth) {
        this.ticks = ticks;
        this.depth = depth;
    }

    /** Un tick mas. Devuelve si ya esta fuera. */
    boolean advance() {
        risen++;
        return risen >= ticks;
    }

    /** Cuantos bloques le faltan: rapido al principio y frenando al llegar. */
    float sunkBlocks(float partialTick) {
        float left = 1.0F - Math.clamp((risen + partialTick) / ticks, 0.0F, 1.0F);
        return depth * left * left;
    }

    /** El suelo que levanta al salir. */
    void dust(ServerLevel level, LivingEntity golem, double spread) {
        BlockState ground = golem.getBlockStateOn();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground),
                golem.getX(), golem.getY() + 0.1D, golem.getZ(), 12, spread, 0.1D, spread, 0.1D);
        if (risen % 4 == 1) {
            level.sendParticles(ParticleTypes.POOF, golem.getX(), golem.getY() + 0.1D, golem.getZ(), 4, spread + 0.1D, 0.05D,
                    spread + 0.1D, 0.02D);
        }
    }
}
