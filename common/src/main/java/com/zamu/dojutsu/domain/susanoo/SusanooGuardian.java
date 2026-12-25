package com.zamu.dojutsu.domain.susanoo;

/** El cuerpo que sustituye al esqueleto a partir del nivel 3, en los personajes que lo tienen (DJT-529). Dominio puro. */
public enum SusanooGuardian {

    /** Los que aun no lo tienen siguen con el esqueleto. */
    NONE(SusanooReveal.SKELETON_TOP, 2.1F, 1.5F),
    /** Modelado por el usuario, con cuatro brazos. */
    ITACHI(5.0F, 2.9F, 2.2F);

    private static final int FIRST_STAGE = 3;

    private final float top;
    private final float reach;
    private final float closed;

    /**
     * @param top    hasta donde llega, en bloques
     * @param reach  a esa distancia del centro, una pared empieza a recoger los brazos de ese lado
     * @param closed y a esa ya los tiene recogidos
     */
    SusanooGuardian(float top, float reach, float closed) {
        this.top = top;
        this.reach = reach;
        this.closed = closed;
    }

    /** @param eyeId el Mangekyo del que sale el Susanoo */
    public static SusanooGuardian of(String eyeId, int stage) {
        return stage >= FIRST_STAGE && eyeId.equals("mangekyo_itachi") ? ITACHI : NONE;
    }

    public float top() {
        return top;
    }

    public float reach() {
        return reach;
    }

    /** Que parte del brazo se recoge con la pared a esa distancia. */
    public float closedBy(float wall) {
        return Math.clamp((reach - wall) / (reach - closed), 0.0F, 1.0F);
    }
}
