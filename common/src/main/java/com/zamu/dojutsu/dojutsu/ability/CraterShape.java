package com.zamu.dojutsu.dojutsu.ability;

/**
 * La forma del crater del Shinra Tensei grande (DJT-503): ancho y poco hondo, con el borde en ocho puntas, como petalos. Puro y
 * testeable: solo dice cuanto se quita o se levanta en cada columna, contando desde la de quien lanza.
 */
final class CraterShape {

    /** Hasta donde hay que mirar, contando el borde levantado. */
    static final int REACH = 11;
    static final int MAX_DEPTH = 3;

    private static final int PETALS = 8;

    private CraterShape() {
    }

    /** Cuantos bloques se quitan ahi. */
    static int depth(int dx, int dz) {
        double distance = Math.hypot(dx, dz);
        if (distance < 3.6D) {
            return MAX_DEPTH;
        }
        return distance < 5.8D ? 2 : distance < edge(dx, dz) ? 1 : 0;
    }

    /** Cuantos se levantan en la punta de cada petalo. */
    static int rim(int dx, int dz) {
        double distance = Math.hypot(dx, dz);
        double edge = edge(dx, dz);
        double petal = petal(dx, dz);
        return distance < edge || distance >= edge + 1.1D || petal <= 0.35D ? 0 : petal > 0.8D ? 2 : 1;
    }

    /** Yendo desde ahi hacia el centro, la primera columna que se cava, como {@code {dx, dz}}. */
    static int[] inward(int dx, int dz) {
        double distance = Math.hypot(dx, dz);
        for (double left = distance; left > 0.0D; left -= 0.5D) {
            int x = (int) Math.rint(dx * left / distance);
            int z = (int) Math.rint(dz * left / distance);
            if (depth(x, z) > 0) {
                return new int[] {x, z};
            }
        }
        return new int[] {0, 0};
    }

    private static double edge(int dx, int dz) {
        return 7.4D + 2.2D * petal(dx, dz);
    }

    /** 1 en la punta de un petalo y 0 entre dos. */
    private static double petal(int dx, int dz) {
        double turn = Math.atan2(dz, dx) / (2.0D * Math.PI) * PETALS;
        return 1.0D - 2.0D * Math.abs(turn - Math.rint(turn));
    }
}
