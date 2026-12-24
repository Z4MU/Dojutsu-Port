package com.zamu.dojutsu.world;

import com.mojang.serialization.MapCodec;
import com.zamu.dojutsu.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * El fuego de Minecraft en negro (DJT-374): quema, prende, se propaga y se apaga igual, porque es el mismo codigo.
 *
 * <p>Lo que el juego decide mirando a {@link Blocks#FIRE} lo corrige {@code FireBlockMixin}, uno igual en cada loader:
 * que arde y cuanto, y que el fuego nacido de este tambien sea negro.
 */
public final class BlackFireBlock extends FireBlock {

    private static final MapCodec<FireBlock> CODEC = simpleCodec(BlackFireBlock::new);

    public BlackFireBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<FireBlock> codec() {
        return CODEC;
    }

    /** El fuego negro que iria en ese sitio, con las caras que le tocan. */
    public static BlockState at(BlockGetter level, BlockPos pos) {
        return blacken(BaseFireBlock.getState(level, pos));
    }

    /** El mismo fuego en negro. El de almas pasa a ser fuego negro corriente. */
    public static BlockState blacken(BlockState fire) {
        BlockState black = ModBlocks.BLACK_FIRE.get().defaultBlockState();
        return fire.is(Blocks.FIRE) ? black.getBlock().withPropertiesOf(fire) : black;
    }

    /** Hace algo que deja fuego normal y pone en negro solo el que ha nacido entonces; el que ya habia no se toca. */
    public static void blackenNew(Level level, BlockPos center, int radius, Runnable burst) {
        Set<BlockPos> before = new HashSet<>();
        Iterable<BlockPos> box = BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius));
        for (BlockPos pos : box) {
            if (isVanillaFire(level.getBlockState(pos))) {
                before.add(pos.immutable());
            }
        }
        burst.run();
        for (BlockPos pos : box) {
            BlockState state = level.getBlockState(pos);
            if (isVanillaFire(state) && !before.contains(pos)) {
                level.setBlockAndUpdate(pos, blacken(state));
            }
        }
    }

    private static boolean isVanillaFire(BlockState state) {
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
    }
}
