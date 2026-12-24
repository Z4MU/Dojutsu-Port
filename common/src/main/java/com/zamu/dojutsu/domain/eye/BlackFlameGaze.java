package com.zamu.dojutsu.domain.eye;

/**
 * Como avanza la mirada de Amaterasu (DJT-369), que no se ve: {@code sasuke/summon}, {@code run} y {@code move}.
 *
 * <p>Sale un bloque por delante de los ojos, espera tres ticks y recorre 1.2 bloques por tick en pasos de 0.1. A los 10
 * ticks se acaba: unos 8 bloques, y prende a 3 de donde este.
 */
public final class BlackFlameGaze {

    public static final double START_BLOCKS = 1.0D;
    public static final double STEP_BLOCKS = 0.1D;
    public static final double RADIUS = 3.0D;
    public static final int LIFETIME_TICKS = 10;

    private static final int FIRST_MOVE_TICK = 4;
    private static final int STEPS_PER_TICK = 12;

    private BlackFlameGaze() {
    }

    /** Pasos de {@link #STEP_BLOCKS} que da en ese tick, contando desde 1. */
    public static int steps(int tick) {
        return tick >= FIRST_MOVE_TICK && tick < LIFETIME_TICKS ? STEPS_PER_TICK : 0;
    }
}
