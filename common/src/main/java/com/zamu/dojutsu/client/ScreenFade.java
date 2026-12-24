package com.zamu.dojutsu.client;

/**
 * Entrada y salida suaves de un efecto de pantalla (DJT-390). <b>Sin imports de MC-cliente.</b>
 *
 * <p>Solo sube o baja poco a poco: si llega otro golpe con el efecto puesto, sigue donde estaba. Asi nunca hay mas de una
 * entrada y una salida, aunque lancen varios a la vez.
 */
public final class ScreenFade {

    private final int outTicks;
    private final float in;
    private final float out;

    private float previous;
    private float value;

    /** El ritmo de los que duran segundos: medio segundo de entrada y uno de salida. */
    public ScreenFade() {
        this(10, 20);
    }

    public ScreenFade(int inTicks, int outTicks) {
        this.outTicks = outTicks;
        this.in = 1.0F / inTicks;
        this.out = 1.0F / outTicks;
    }

    /** Un tick, sabiendo cuantos le quedan al estado (0 si no lo hay). Empieza a salir a tiempo de acabar con el. */
    public void tick(int remaining) {
        previous = value;
        value = remaining > outTicks ? Math.min(1.0F, value + in) : Math.max(0.0F, value - out);
    }

    /** Cuanto se ve, de 0 a 1, con el principio y el final redondeados. */
    public float at(float partialTick) {
        float t = previous + (value - previous) * partialTick;
        return t * t * (3.0F - 2.0F * t);
    }

    public boolean isIdle() {
        return previous == 0.0F && value == 0.0F;
    }

    /** Entero desde ya: para lo que empieza tras un corte, como un viaje. */
    public void full() {
        previous = 1.0F;
        value = 1.0F;
    }

    public void clear() {
        previous = 0.0F;
        value = 0.0F;
    }
}
