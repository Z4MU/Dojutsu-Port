package com.zamu.dojutsu.jutsu.effect;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.phys.Vec3;

/**
 * Velocidad media de los ultimos ticks a partir de las posiciones (F11/DJT-300). La media importa: las posiciones de un
 * jugador llegan por la red a rachas, y de un tick a otro parece parado o parece ir al doble. Pura.
 */
final class StrideMeter {

    private static final int WINDOW = 4;

    private final Deque<Vec3> positions = new ArrayDeque<>();

    /** Apunta la posicion de este tick y devuelve la velocidad media, en bloques por tick. */
    Vec3 record(Vec3 position) {
        positions.addLast(position);
        if (positions.size() > WINDOW + 1) {
            positions.removeFirst();
        }
        return positions.size() < 2 ? Vec3.ZERO
                : position.subtract(positions.getFirst()).scale(1.0D / (positions.size() - 1));
    }
}
