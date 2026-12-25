package com.zamu.dojutsu.domain.susanoo;

/** El cuerpo que sustituye al esqueleto a partir del nivel 3, en los personajes que lo tienen (DJT-529). Dominio puro. */
public enum SusanooGuardian {

    /** Los que aun no lo tienen siguen con el esqueleto. */
    NONE(SusanooReveal.SKELETON_TOP, 2.1F, 1.5F, 0.0F, 0.0F),
    /** Modelado por el usuario, con cuatro brazos. */
    ITACHI(5.0F, 2.9F, 2.2F, 0.0F, 0.0F),
    /** Tambien del usuario (DJT-530): la armadura, con dos brazos, espada y escudo. */
    ITACHI_ARMOUR(6.0F, 4.7F, 3.4F, 3.1F, 7.6F);

    private static final int FIRST_STAGE = 3;
    private static final int ARMOUR_STAGE = 4;

    private final float top;
    private final float reach;
    private final float closed;
    private final float halfWidth;
    private final float swordTop;

    /**
     * @param top       hasta donde llega, en bloques
     * @param reach     a esa distancia del centro, una pared empieza a recoger los brazos de ese lado
     * @param closed    y a esa ya los tiene recogidos
     * @param halfWidth lo que ocupa el cuerpo hacia cada lado, si es tan ancho que encoge entre paredes; si no, 0
     * @param swordTop  hasta donde llega la espada, o 0 si no lleva
     */
    SusanooGuardian(float top, float reach, float closed, float halfWidth, float swordTop) {
        this.top = top;
        this.reach = reach;
        this.closed = closed;
        this.halfWidth = halfWidth;
        this.swordTop = swordTop;
    }

    /** @param eyeId el Mangekyo del que sale el Susanoo */
    public static SusanooGuardian of(String eyeId, int stage) {
        if (stage < FIRST_STAGE || !eyeId.equals("mangekyo_itachi")) {
            return NONE;
        }
        return stage < ARMOUR_STAGE ? ITACHI : ITACHI_ARMOUR;
    }

    public float top() {
        return top;
    }

    public float reach() {
        return reach;
    }

    /** Cuanto encoge para caber con la pared a esa distancia. */
    public float squeezedBy(float wall) {
        return halfWidth == 0.0F ? 0.0F : SusanooStance.shrunkBy(wall, halfWidth);
    }

    public boolean hasWeapons() {
        return swordTop > 0.0F;
    }

    /** Lo que mide con la espada en alto. */
    public float tallest() {
        return Math.max(top, swordTop);
    }

    /** Que parte del brazo se recoge con la pared a esa distancia. */
    public float closedBy(float wall) {
        return Math.clamp((reach - wall) / (reach - closed), 0.0F, 1.0F);
    }
}
