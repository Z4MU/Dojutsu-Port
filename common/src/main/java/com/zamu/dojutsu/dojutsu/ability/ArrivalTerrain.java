package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.domain.eye.SafeLanding;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El terreno de un sitio al que se va a saltar (DJT-367, DJT-378): si esta cargado, pedirlo sin parar el servidor, y que hay
 * en cada bloque.
 */
final class ArrivalTerrain {

    /** Ticks que se mantiene pedido, y que se le espera como mucho. */
    static final int WAIT_TICKS = 200;

    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("dojutsu_arrival", Comparator.comparingLong(ChunkPos::toLong), WAIT_TICKS);

    private ArrivalTerrain() {
    }

    /** Pide esos 9 chunks sin esperar por ellos. */
    static void request(ServerLevel level, ChunkPos center) {
        level.getChunkSource().addRegionTicket(TICKET, center, 1, center);
    }

    /** Si estan los chunks que puede mirar {@link SafeLanding}: su radio, mas uno por los vecinos, no pasa del de al lado. */
    static boolean loaded(ServerLevel level, ChunkPos center) {
        if (level == null) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.getChunkSource().getChunkNow(center.x + dx, center.z + dz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    static SafeLanding.Cell cell(ServerLevel level, BlockPos pos) {
        if (!level.getWorldBorder().isWithinBounds(pos)) {
            return SafeLanding.Cell.OTHER;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return SafeLanding.Cell.FREE;
        }
        if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)
                || state.is(BlockTags.PORTALS) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.POWDER_SNOW)) {
            return SafeLanding.Cell.DANGER;
        }
        if (!state.getFluidState().isEmpty()) {
            return SafeLanding.Cell.OTHER;
        }
        if (state.getCollisionShape(level, pos).isEmpty()) {
            return SafeLanding.Cell.FREE;
        }
        return state.isFaceSturdy(level, pos, Direction.UP) ? SafeLanding.Cell.FLOOR : SafeLanding.Cell.OTHER;
    }
}
