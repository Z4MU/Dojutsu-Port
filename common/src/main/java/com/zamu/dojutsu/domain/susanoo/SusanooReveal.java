package com.zamu.dojutsu.domain.susanoo;

/**
 * Los numeros con los que se forma, se consume y se ve desde dentro el Susanoo (DJT-524). Dominio puro: la cuenta de cada punto la
 * hace el sombreador {@code shaders/core/susanoo} (DJT-528).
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

    public static final float FAR = 1000.0F;
    /** Lo que ocupa el borde por donde va apareciendo, y lo que alcanza su brillo. */
    public static final float SOFT = 0.3F;
    public static final float GLOW = 0.55F;

    /** En primera persona no hay nada a menos de estos grados de la mira, y a partir de los otros ya no se borra mas. */
    public static final float CLEAR_DEGREES = 27.0F;
    public static final float SHOWN_DEGREES = 65.0F;
    /** Lo mas que se nota en primera persona, y lo que queda de eso en la parte baja, junto a la barra de objetos. */
    public static final float OWN = 0.50F;
    public static final float OWN_LOW = 0.11F;
    public static final float LOW_FROM_DEGREES = 2.0F;
    public static final float LOW_TO_DEGREES = 26.0F;

    /** El propio con la camara detras (DJT-539): que parte queda de lo que se nota junto a la mira y en los bordes de la pantalla. */
    public static final float BEHIND = 0.25F;
    public static final float BEHIND_EDGE = 0.8F;
    /** Entre que distancias de la mira pasa de una a otra, en tangente del angulo. */
    public static final float BEHIND_FROM = 0.35F;
    public static final float BEHIND_TO = 1.1F;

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
}
