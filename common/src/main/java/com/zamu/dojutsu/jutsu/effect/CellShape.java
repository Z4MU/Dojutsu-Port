package com.zamu.dojutsu.jutsu.effect;

import java.util.ArrayList;
import java.util.List;

/**
 * Una forma hecha de celdas sueltas (F11/DJT-401), que a diferencia de {@link RisingStructure} puede tener techo. Solo dice que
 * casillas ocupa, respecto a la del centro a ras de suelo; ponerlas es cosa de {@link CellStructure}. Pura.
 */
record CellShape(List<Cell> cells) {

    /** Una casilla. {@code plate}: es de las placas; si no, del marco. */
    record Cell(int x, int y, int z, boolean plate) {
    }

    private static final int DOME_RADIUS = 4;
    private static final int DOME_HEIGHT = 6;

    /** Los centros de las placas. Con este numero salen de cuatro a seis lados y desiguales. */
    private static final int DOME_PLATES = 11;

    /** Cuanto se acercan dos placas para que entre ellas haya marco. */
    private static final double DOME_FRAME = 0.62D;

    static CellShape byName(String name) {
        if ("dome".equals(name)) {
            return dome();
        }
        throw new IllegalArgumentException("forma desconocida: " + name);
    }

    /** Media esfera hueca de 9 x 6 x 9, sin suelo. La capa de abajo es toda marco, para que asiente. */
    static CellShape dome() {
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < DOME_HEIGHT; y++) {
            for (int x = -DOME_RADIUS; x <= DOME_RADIUS; x++) {
                for (int z = -DOME_RADIUS; z <= DOME_RADIUS; z++) {
                    if (insideDome(x, y, z) && !buriedInDome(x, y, z)) {
                        cells.add(new Cell(x, y, z, y > 0 && !betweenPlates(x, y, z)));
                    }
                }
            }
        }
        return new CellShape(List.copyOf(cells));
    }

    private static boolean insideDome(int x, int y, int z) {
        return (x * x + z * z) / 20.3D + (y / 5.6D) * (y / 5.6D) <= 1.0D;
    }

    /** Tapada por los lados y por arriba. Por abajo no cuenta: la cupula no lleva suelo. */
    private static boolean buriedInDome(int x, int y, int z) {
        return insideDome(x + 1, y, z) && insideDome(x - 1, y, z) && insideDome(x, y + 1, z)
                && insideDome(x, y, z + 1) && insideDome(x, y, z - 1);
    }

    /** Casi a la misma distancia de sus dos placas mas cercanas. */
    private static boolean betweenPlates(int x, int y, int z) {
        double nearest = Double.MAX_VALUE;
        double second = Double.MAX_VALUE;
        for (int plate = 0; plate < DOME_PLATES; plate++) {
            double turn = plate * 2.4D;
            double lift = (plate % 4) * 0.45D;
            double dx = x - 4.4D * Math.cos(turn) * Math.cos(lift);
            double dy = y - (0.8D + 5.0D * Math.sin(lift));
            double dz = z - 4.4D * Math.sin(turn) * Math.cos(lift);
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance < nearest) {
                second = nearest;
                nearest = distance;
            } else if (distance < second) {
                second = distance;
            }
        }
        return second - nearest < DOME_FRAME;
    }

    int layers() {
        return cells.stream().mapToInt(Cell::y).max().orElse(-1) + 1;
    }

    List<Cell> layer(int y) {
        return cells.stream().filter(cell -> cell.y() == y).toList();
    }

    /** En que tick sale una capa para que la ultima lo haga en {@code riseTicks}. */
    int layerTick(int y, int riseTicks) {
        return Math.ceilDiv((y + 1) * riseTicks, layers());
    }
}
