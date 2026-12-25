package com.zamu.dojutsu.domain.susanoo;

/**
 * Lo que se nota de cada punto del Susanoo (DJT-524). Dominio puro: de 0, nada, a 1, entero.
 *
 * <p>Al encender se dibuja de abajo arriba y al apagar se consume de abajo arriba. Las alturas van en bloques desde los pies.
 */
public final class SusanooReveal {

    /** Lo que tardan las costillas en formarse, y todo en consumirse. */
    public static final int TICKS = 10;
    /** Lo que tarda el esqueleto en formarse. */
    public static final int SKELETON_TICKS = 20;

    /** Hasta donde llegan las costillas y el esqueleto. */
    public static final float RIBS_TOP = 2.6F;
    public static final float SKELETON_TOP = 4.1F;

    private static final float FAR = 1000.0F;
    /** Lo que ocupa el borde por donde va apareciendo, y lo que alcanza su brillo. */
    private static final float SOFT = 0.3F;
    private static final float GLOW = 0.55F;

    /** En primera persona no hay nada a menos de estos grados de la mira, y a partir de los otros ya no se borra mas. */
    private static final float CLEAR_DEGREES = 27.0F;
    private static final float SHOWN_DEGREES = 65.0F;
    /** Lo mas que se nota en primera persona, y lo que queda de eso en la parte baja, junto a la barra de objetos. */
    private static final float OWN = 0.50F;
    private static final float OWN_LOW = 0.11F;
    private static final float LOW_FROM_DEGREES = 2.0F;
    private static final float LOW_TO_DEGREES = 26.0F;

    private SusanooReveal() {
    }

    /**
     * La altura por la que va el borde. Antes de empezar queda muy por debajo, y al acabar, muy por encima.
     *
     * @param part que parte se ha hecho, de 0 a 1
     * @param top  hasta donde llega lo que se forma o se consume
     */
    public static float front(float part, float top) {
        return part <= 0.0F ? -FAR : part >= 1.0F ? FAR : part * (top + SOFT);
    }

    /**
     * @param formed   hasta que altura se ha formado
     * @param consumed hasta que altura se ha consumido
     */
    public static float shown(float height, float formed, float consumed) {
        return clamp((formed - height) / SOFT) * clamp((height - consumed) / SOFT + 1.0F);
    }

    /** Lo encendido que esta el borde: solo cerca de por donde va, mientras se forma o se consume. */
    public static float glow(float height, float formed, float consumed) {
        return Math.max(clamp(1.0F - Math.abs(formed - SOFT - height) / GLOW), clamp(1.0F - Math.abs(consumed - height) / GLOW));
    }

    /**
     * Visto desde dentro, en primera persona.
     *
     * @param degrees lo que se aparta de la mira
     * @param below   cuantos de esos grados son hacia abajo
     */
    public static float own(float degrees, float below) {
        float out = clamp((degrees - CLEAR_DEGREES) / (SHOWN_DEGREES - CLEAR_DEGREES));
        float low = clamp((below - LOW_FROM_DEGREES) / (LOW_TO_DEGREES - LOW_FROM_DEGREES));
        return OWN * out * out * (3.0F - 2.0F * out) * (1.0F - (1.0F - OWN_LOW) * low);
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
