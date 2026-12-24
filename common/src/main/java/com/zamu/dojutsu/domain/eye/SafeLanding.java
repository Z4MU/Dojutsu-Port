package com.zamu.dojutsu.domain.eye;

import java.util.Optional;

/**
 * Busca donde poner los pies cerca de un punto (DJT-367): el salto de Amenominaka al Nether. Dominio puro: el mundo
 * entra por {@link Terrain}.
 *
 * <p>Recorre columnas en anillos cuadrados alrededor del centro y, en cada una, empieza por la altura de partida.
 * Prefiere un suelo de 3x3; si no aparece pronto, vale un solo bloque firme. Nunca elige un hueco con lava o fuego
 * pegado. El trabajo esta acotado por {@link #RADIUS}: 31x31 columnas y, con los vecinos que se miran, como mucho
 * 9 chunks.
 */
public final class SafeLanding {

    /** Bloques a cada lado del centro. Con uno mas ya podria tocar 16 chunks en vez de 9. */
    public static final int RADIUS = 15;

    /** Anillos que se siguen mirando tras dar con un suelo estrecho, por si hay uno amplio al lado. */
    static final int EXTRA_RINGS = 3;

    /** Lo que importa de un bloque para aterrizar. */
    public enum Cell {
        /** Se puede ocupar: sin choque ni liquido. */
        FREE,
        /** Se puede pisar: cara de arriba completa y sin dano. */
        FLOOR,
        /** Lava, fuego y lo que quema o lleva a otro sitio. */
        DANGER,
        /** Ni se ocupa ni se pisa. */
        OTHER
    }

    /** Vista minima del mundo. */
    @FunctionalInterface
    public interface Terrain {
        Cell at(int x, int y, int z);
    }

    /** Bloque donde quedan los pies. */
    public record Spot(int x, int y, int z) {
    }

    private SafeLanding() {
    }

    /**
     * @param minFeet altura mas baja en la que pueden quedar los pies
     * @param maxFeet la mas alta; por debajo del techo de bedrock
     * @return el sitio, o vacio si no hay ninguno en {@link #RADIUS} bloques
     */
    public static Optional<Spot> find(Terrain terrain, int x, int y, int z, int minFeet, int maxFeet) {
        int startY = Math.max(minFeet, Math.min(maxFeet, y));
        Spot narrow = null;
        int lastRing = RADIUS;
        for (int ring = 0; ring <= lastRing; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                // en los lados del anillo, la columna entera; en medio, solo las dos puntas
                int step = Math.abs(dx) == ring ? 1 : 2 * ring;
                for (int dz = -ring; dz <= ring; dz += step) {
                    Spot wide = inColumn(terrain, x + dx, startY, z + dz, minFeet, maxFeet, true);
                    if (wide != null) {
                        return Optional.of(wide);
                    }
                    if (narrow == null) {
                        narrow = inColumn(terrain, x + dx, startY, z + dz, minFeet, maxFeet, false);
                        if (narrow != null) {
                            lastRing = Math.min(RADIUS, ring + EXTRA_RINGS);
                        }
                    }
                }
            }
        }
        return Optional.ofNullable(narrow);
    }

    /** El sitio de esa columna mas cercano en altura, alternando arriba y abajo. */
    private static Spot inColumn(Terrain terrain, int x, int startY, int z, int minFeet, int maxFeet, boolean wide) {
        for (int d = 0; d <= maxFeet - minFeet; d++) {
            if (startY + d <= maxFeet && fits(terrain, x, startY + d, z, wide)) {
                return new Spot(x, startY + d, z);
            }
            if (d > 0 && startY - d >= minFeet && fits(terrain, x, startY - d, z, wide)) {
                return new Spot(x, startY - d, z);
            }
        }
        return null;
    }

    private static boolean fits(Terrain terrain, int x, int y, int z, boolean wide) {
        if (!stands(terrain, x, y, z)) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (wide && !stands(terrain, x + dx, y, z + dz)) {
                    return false;
                }
                for (int dy = -1; dy <= 2; dy++) { // de la altura del suelo a justo encima de la cabeza
                    if (terrain.at(x + dx, y + dy, z + dz) == Cell.DANGER) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean stands(Terrain terrain, int x, int y, int z) {
        return terrain.at(x, y, z) == Cell.FREE && terrain.at(x, y + 1, z) == Cell.FREE
                && terrain.at(x, y - 1, z) == Cell.FLOOR;
    }
}
