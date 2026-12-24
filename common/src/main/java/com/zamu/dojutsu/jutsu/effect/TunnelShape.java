package com.zamu.dojutsu.jutsu.effect;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Que bloques quita un tunel de 3x3 y en que tick (F11/DJT-337). Solo cuentas, sin mundo.
 *
 * <p>Cada capa cae del centro hacia fuera, y las capas, hacia dentro.
 *
 * @param pos        el bloque
 * @param layer      la capa, 0 la de la boca
 * @param crackTick  cuando empieza a agrietarse
 * @param breakTick  cuando se rompe
 */
record TunnelShape(BlockPos pos, int layer, int crackTick, int breakTick) {

    private static final int FIRST_BREAK = 9;
    private static final int LAYER_TICKS = 4;
    private static final int RING_DELAY = 2;
    /** Desde aqui, mirar arriba o abajo cava en vertical. */
    private static final float STEEP = 45.0F;

    /** Hacia donde cava: siempre una de las seis direcciones, la mas cercana a la mirada. */
    static Direction heading(float pitch, Direction facing) {
        if (pitch > STEEP) {
            return Direction.DOWN;
        }
        return pitch < -STEEP ? Direction.UP : facing;
    }

    /**
     * El centro de la primera capa. En horizontal empieza a ras de los pies, no un bloque mas arriba como el datapack, para no
     * dejar escalon; hacia abajo es un pozo delante de los pies, y hacia arriba, sobre la cabeza.
     */
    static BlockPos mouth(BlockPos feet, Direction heading, Direction facing) {
        return switch (heading) {
            case DOWN -> feet.relative(facing, 2).below();
            case UP -> feet.above(2);
            default -> feet.relative(heading).above();
        };
    }

    static List<TunnelShape> cells(BlockPos feet, Direction heading, Direction facing, int depth) {
        BlockPos mouth = mouth(feet, heading, facing);
        Direction across = facing.getClockWise();
        Direction along = heading.getAxis().isVertical() ? facing : Direction.UP;
        List<TunnelShape> cells = new ArrayList<>();
        for (int layer = 0; layer < depth; layer++) {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    int delay = a == 0 && b == 0 ? 0 : RING_DELAY;
                    int breaks = FIRST_BREAK + layer * LAYER_TICKS + delay;
                    cells.add(new TunnelShape(mouth.relative(heading, layer).relative(across, a).relative(along, b), layer,
                            layer == 0 ? delay : breaks - LAYER_TICKS, breaks));
                }
            }
        }
        return cells;
    }

    static int lastTick(int depth) {
        return FIRST_BREAK + (depth - 1) * LAYER_TICKS + RING_DELAY;
    }

    /** La fase de las grietas de Minecraft, de 0 a 9, o -1 si no toca. */
    int crackStage(int tick) {
        return tick < crackTick || tick >= breakTick ? -1 : (tick - crackTick) * 10 / (breakTick - crackTick);
    }
}
