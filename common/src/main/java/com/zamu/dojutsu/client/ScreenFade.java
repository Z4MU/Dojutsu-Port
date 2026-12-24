package com.zamu.dojutsu.client;

/**
 * Entrada y salida suaves de un efecto de pantalla (DJT-390). <b>Sin imports de MC-cliente.</b>
 *
 * <p>Solo sube o baja poco a poco: si llega otro golpe con el efecto puesto, sigue donde estaba. Asi nunca hay mas de una
 * entrada y una salida, aunque lancen varios a la vez.
 */
public final class ScreenFade {

    private static final int OUT_TICKS = 20;
    private static final float IN = 1.0F / 10.0F;
    private static final float OUT = 1.0F / OUT_TICKS;

    private float previous;
    private float value;

    /** Un tick, sabiendo cuantos le quedan al estado (0 si no lo hay). Empieza a salir a tiempo de acabar con el. */
    public void tick(int remaining) {
        previous = value;
        value = remaining > OUT_TICKS ? Math.min(1.0F, value + IN) : Math.max(0.0F, value - OUT);
    }

    /** Cuanto se ve, de 0 a 1, con el principio y el final redondeados. */
    public float at(float partialTick) {
        float t = previous + (value - previous) * partialTick;
        return t * t * (3.0F - 2.0F * t);
    }

    public boolean isIdle() {
        return previous == 0.0F && value == 0.0F;
    }

    public void clear() {
        previous = 0.0F;
        value = 0.0F;
    }
}
