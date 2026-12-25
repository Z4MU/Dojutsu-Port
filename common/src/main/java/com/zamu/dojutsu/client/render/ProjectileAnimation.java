package com.zamu.dojutsu.client.render;

/**
 * Animacion de los modelos 3D de jutsu en vuelo (F11/DJT-241). <b>Matematica pura</b>, como
 * {@link ProjectileOrientation}, para probarla sin arrancar Minecraft.
 *
 * <p>Dos movimientos, los dos en funcion de la edad en ticks (con la fraccion del frame, para que sean suaves a
 * cualquier tasa de FPS):
 * <ul>
 *   <li><b>Giro</b> sobre el eje de vuelo: la estela y las chispas dan vueltas alrededor de la bola.</li>
 *   <li><b>Latido</b>: la bola crece y encoge un poco, como una llama que respira.</li>
 * </ul>
 *
 * <p><b>DJT-243.</b> Cada jutsu puede ajustar giro, latido, un <b>estallido</b> al salir y una animacion <b>por
 * fotogramas</b> ({@link com.zamu.dojutsu.entity.ProjectileAnimationSpec}). Las funciones sin parametros dan la
 * animacion de siempre y siguen existiendo para los tests y para quien no declare nada.
 */
public final class ProjectileAnimation {

    /** Grados de giro por tick: media vuelta por segundo. */
    static final float SPIN_DEGREES_PER_TICK = 9.0F;

    /** Cuanto crece y encoge la bola (6 % arriba y abajo). Mas, y se lee como un globo. */
    static final float PULSE_AMPLITUDE = 0.06F;

    /** Velocidad del latido, en radianes por tick: unos tres latidos por segundo. */
    static final float PULSE_RATE = 0.9F;

    /** Edad a la que el modelo empieza a crecer: antes esta en la cara de quien lo lanza. */
    static final float GROW_START_TICKS = 2.0F;

    /** Ticks que tarda en alcanzar su tamano real. */
    static final float GROW_TICKS = 4.0F;

    /**
     * Con estallido (DJT-243), ticks hasta el pico. Un estallido es rapido por naturaleza: si tardara lo mismo que
     * el crecimiento normal, el pico llegaria con la bala ya lejos y no se leeria como "sale de la mano".
     */
    static final float POP_RISE_TICKS = 2.0F;

    /** Ticks que tarda en volver del pico del estallido a su tamano real. */
    static final float POP_SETTLE_TICKS = 3.0F;

    private ProjectileAnimation() {
    }

    /** Giro sobre el eje de vuelo, en grados dentro de [0, 360). */
    public static float rollDegrees(float ageTicks) {
        return rollDegrees(ageTicks, SPIN_DEGREES_PER_TICK);
    }

    /** Giro sobre el eje de vuelo con la velocidad del jutsu, en grados dentro de [0, 360). */
    public static float rollDegrees(float ageTicks, float degreesPerTick) {
        float roll = (ageTicks * degreesPerTick) % 360.0F;
        return roll < 0.0F ? roll + 360.0F : roll;
    }

    /**
     * Escala de aparicion, de 0 a 1: el jutsu se forma en vez de aparecer de golpe (F11/DJT-241).
     *
     * <p>No es solo estetica. La estela del modelo se alarga casi dos bloques por detras de la bola; a tamano real
     * desde el primer tick, envolvia la camara de quien lanzaba y le pintaba la pantalla entera de amarillo. Al
     * crecer mientras se aleja, la cola nunca llega a la camara.
     */
    public static float spawnScale(float ageTicks) {
        return spawnScale(ageTicks, 0.0F);
    }

    /**
     * Escala de aparicion con estallido (DJT-243). Sin estallido es la de siempre: de 0 a 1 en {@link #GROW_TICKS}.
     * Con estallido sube en {@link #POP_RISE_TICKS} hasta {@code 1 + overshoot} y vuelve a 1 en
     * {@link #POP_SETTLE_TICKS}: el jutsu "revienta" al salir. Sigue empezando en {@link #GROW_START_TICKS}, cuando
     * ya ha salido de la cara; que la cola no alcance la camara en el pico lo comprueba {@code Jutsu3dFitTest} con
     * la longitud real de cada modelo.
     */
    public static float spawnScale(float ageTicks, float overshoot) {
        if (overshoot <= 0.0F) {
            return smoothstep((ageTicks - GROW_START_TICKS) / GROW_TICKS);
        }
        float rise = (ageTicks - GROW_START_TICKS) / POP_RISE_TICKS;
        if (rise < 1.0F) {
            return (1.0F + overshoot) * smoothstep(rise);
        }
        float settle = (ageTicks - GROW_START_TICKS - POP_RISE_TICKS) / POP_SETTLE_TICKS;
        return 1.0F + overshoot * (1.0F - smoothstep(settle));
    }

    /** Ticks que tarda en deshacerse un modelo puesto en el mundo. */
    static final float PLACED_FADE_TICKS = 4.0F;

    /**
     * Escala de un modelo puesto en un sitio (DJT-303): se forma desde el primer tick, que no sale de la cara de nadie, y
     * se encoge al final en vez de desaparecer de golpe.
     */
    public static float placedScale(float ageTicks, int lifetimeTicks, float overshoot) {
        return spawnScale(ageTicks + GROW_START_TICKS, overshoot)
                * smoothstep((lifetimeTicks - ageTicks) / PLACED_FADE_TICKS);
    }

    /**
     * Fotograma de un modelo puesto en un sitio (DJT-311). Los {@code intro} primeros salen una vez al formarse y, del
     * reves, al acabar; entre medias se repiten los demas. Asi una prision sube desde el charco, se queda y se desploma.
     * Con {@code intro} 0 se repiten todos, como en un proyectil.
     */
    public static int placedFrameIndex(int ageTicks, int lifetimeTicks, int frames, int frameTicks, int intro) {
        if (intro <= 0 || frames <= 1) {
            // Pasada su vida se queda en el ultimo: el servidor lo retira un pelin despues de que el cliente acabe de
            // contar, y volver al primero se veria como un parpadeo (DJT-314).
            return frameIndex(Math.min(ageTicks, Math.max(0, lifetimeTicks - 1)), frames, frameTicks);
        }
        int opening = Math.min(intro, frames);
        int left = (lifetimeTicks - 1 - ageTicks) / frameTicks;
        if (left < opening) {
            return Math.min(Math.max(0, left), Math.max(0, ageTicks / frameTicks));
        }
        int step = ageTicks / frameTicks;
        if (step < opening || frames == opening) {
            return Math.clamp(step, 0, opening - 1);
        }
        return opening + (step - opening) % (frames - opening);
    }

    /**
     * Lo mismo, con {@code outro} fotogramas propios al final (DJT-319): los ultimos salen una vez, hacia delante, en vez de
     * los de aparicion del reves. La niebla se aclara, no se recoge.
     */
    public static int placedFrameIndex(int ageTicks, int lifetimeTicks, int frames, int frameTicks, int intro, int outro) {
        int closing = Math.min(outro, frames - 1);
        if (closing <= 0) {
            return placedFrameIndex(ageTicks, lifetimeTicks, frames, frameTicks, intro);
        }
        int stay = frames - closing;
        int left = Math.max(0, lifetimeTicks - 1 - ageTicks) / frameTicks;
        if (left < closing) {
            return frames - 1 - left;
        }
        int step = Math.max(0, ageTicks) / frameTicks;
        int opening = Math.min(Math.max(0, intro), stay - 1);
        return step < opening ? step : opening + (step - opening) % (stay - opening);
    }

    /** Los fotogramas una sola vez; despues, el ultimo (DJT-407). */
    public static int onceFrameIndex(int ageTicks, int frames, int frameTicks) {
        return Math.clamp(ageTicks / frameTicks, 0, frames - 1);
    }

    /** Escala del latido, alrededor de 1. */
    public static float pulseScale(float ageTicks) {
        return pulseScale(ageTicks, PULSE_AMPLITUDE, PULSE_RATE);
    }

    /** Escala del latido con la amplitud y el ritmo del jutsu, alrededor de 1. */
    public static float pulseScale(float ageTicks, float amplitude, float rate) {
        return 1.0F + amplitude * (float) Math.sin(ageTicks * rate);
    }

    /**
     * Fotograma que toca a esta edad (DJT-243), de 0 a {@code frames - 1}. Cambia cada {@code frameTicks} ticks
     * enteros, no a mitad de frame: un modelo que alternase en un frame intermedio parpadearia.
     */
    public static int frameIndex(int ageTicks, int frames, int frameTicks) {
        if (frames <= 1 || ageTicks < 0) {
            return 0;
        }
        return (ageTicks / frameTicks) % frames;
    }

    /** Smoothstep acotado a [0, 1]: arranca y llega sin tirones. */
    private static float smoothstep(float t) {
        if (t <= 0.0F) {
            return 0.0F;
        }
        if (t >= 1.0F) {
            return 1.0F;
        }
        return t * t * (3.0F - 2.0F * t);
    }
}
