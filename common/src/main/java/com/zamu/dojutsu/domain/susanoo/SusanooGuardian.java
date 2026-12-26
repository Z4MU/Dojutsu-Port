package com.zamu.dojutsu.domain.susanoo;

/** El cuerpo que sustituye al esqueleto a partir del nivel 3, en los personajes que lo tienen (DJT-529). Dominio puro. */
public enum SusanooGuardian {

    /** Los que aun no lo tienen siguen con el esqueleto. */
    NONE(SusanooReveal.SKELETON_TOP, 2.1F, 1.5F, 0.0F, 0.0F, false),
    /** Modelado por el usuario, con cuatro brazos. */
    ITACHI(5.0F, 2.9F, 2.2F, 0.0F, 0.0F, false),
    /** Tambien del usuario (DJT-530): la armadura, con dos brazos, espada y escudo. */
    ITACHI_ARMOUR(6.0F, 4.7F, 3.4F, 3.1F, 7.6F, false),
    /** El de Sasuke, tambien del usuario (DJT-533): cuatro brazos y un arma de llamas en la mano izquierda de arriba. */
    SASUKE(5.0F, 2.9F, 2.2F, 0.0F, 6.2F, true),
    /** Su armadura, tambien del usuario (DJT-534): tres brazos, con la llama y la espada negras y un arco que se hace escudo. */
    SASUKE_ARMOUR(6.0F, 3.6F, 2.8F, 2.8F, 6.0F, true),
    /** El de Madara, tambien del usuario (DJT-535): dos brazos, con las magatamas entre las manos. */
    MADARA(5.0F, 3.0F, 2.2F, 0.0F, 0.0F, false),
    /** Su armadura, tambien del usuario (DJT-536): las manos juntas ante el pecho, y arcos y chispas que suben por encima de el. */
    MADARA_ARMOUR(6.0F, 3.4F, 2.4F, 2.6F, 7.9F, false),
    /** El de Shisui, tambien del usuario (DJT-538): dos brazos y la lanza en la mano derecha, que sube por encima de el. */
    SHISUI(5.0F, 4.1F, 3.1F, 3.0F, 6.1F, false);

    private static final int FIRST_STAGE = 3;
    private static final int ARMOUR_STAGE = 4;
    /** Lo que alcanza el arco hacia su lado. */
    private static final float BOW_REACH = 6.3F;

    private final float top;
    private final float reach;
    private final float closed;
    private final float halfWidth;
    private final float swordTop;
    private final boolean isSwordLeft;

    /**
     * @param top         hasta donde llega, en bloques
     * @param reach       a esa distancia del centro, una pared empieza a recoger los brazos de ese lado
     * @param closed      y a esa ya los tiene recogidos
     * @param halfWidth   lo que ocupa el cuerpo hacia cada lado, si es tan ancho que encoge entre paredes; si no, 0
     * @param swordTop    hasta donde llega en alto el arma, o lo que lleve suelto por encima; 0 si no lleva nada
     * @param isSwordLeft si la lleva en la mano izquierda
     */
    SusanooGuardian(float top, float reach, float closed, float halfWidth, float swordTop, boolean isSwordLeft) {
        this.top = top;
        this.reach = reach;
        this.closed = closed;
        this.halfWidth = halfWidth;
        this.swordTop = swordTop;
        this.isSwordLeft = isSwordLeft;
    }

    /** @param eyeId el Mangekyo del que sale el Susanoo; el que no consta cae en el de Sasuke, como en {@link SusanooPalette#rgb} */
    public static SusanooGuardian of(String eyeId, int stage) {
        if (stage < FIRST_STAGE) {
            return NONE;
        }
        return switch (eyeId) {
            case "mangekyo_itachi" -> stage < ARMOUR_STAGE ? ITACHI : ITACHI_ARMOUR;
            case "mangekyo_madara" -> stage < ARMOUR_STAGE ? MADARA : MADARA_ARMOUR;
            case "mangekyo_shisui" -> SHISUI;
            case "mangekyo_indra", "mangekyo_obito", "mangekyo_fugaku", "mangekyo_shin" -> NONE;
            default -> stage < ARMOUR_STAGE ? SASUKE : SASUKE_ARMOUR;
        };
    }

    public float top() {
        return top;
    }

    public float reach(boolean isLeft) {
        return isLeft && hasBow() ? BOW_REACH : reach;
    }

    /** Cuanto encoge para caber con la pared a esa distancia. */
    public float squeezedBy(float wall) {
        return halfWidth == 0.0F ? 0.0F : SusanooStance.shrunkBy(wall, halfWidth);
    }

    /** Si lleva un arco en la mano izquierda, que al agacharse se hace escudo. Es solo el dibujo. */
    public boolean hasBow() {
        return this == SASUKE_ARMOUR;
    }

    public boolean isArmour() {
        return this == ITACHI_ARMOUR || this == SASUKE_ARMOUR || this == MADARA_ARMOUR;
    }

    /** Si tiene las manos unidas: los dos brazos se mueven a la vez. */
    public boolean hasJoinedHands() {
        return this == MADARA_ARMOUR;
    }

    /** El que lleva en el nivel de antes. */
    public SusanooGuardian earlier() {
        return switch (this) {
            case ITACHI_ARMOUR -> ITACHI;
            case SASUKE_ARMOUR -> SASUKE;
            case MADARA_ARMOUR -> MADARA;
            default -> NONE;
        };
    }

    /** Si a quien lo lleva se le aclara con la camara detras, porque la espalda le tapa lo que tiene delante (DJT-539). */
    public boolean isClearFromBehind() {
        return this == MADARA_ARMOUR || this == SHISUI;
    }

    public boolean hasWeapons() {
        return swordTop > 0.0F;
    }

    /** Si es la mano del arma que sube por encima de el. */
    public boolean isSwordAt(boolean isLeft) {
        return hasWeapons() && isLeft == isSwordLeft;
    }

    /** Lo que mide con la espada en alto. */
    public float tallest() {
        return Math.max(top, swordTop);
    }

    /** Hasta donde sube el borde al formarse y consumirse: con las chispas o la lanza tan altas, no puede quedarse en el cuerpo. */
    public float revealTop() {
        return this == MADARA_ARMOUR || this == SHISUI ? swordTop : top;
    }

    /** Que parte del brazo se recoge con la pared a esa distancia. */
    public float closedBy(float wall, boolean isLeft) {
        return Math.clamp((reach(isLeft) - wall) / (reach(isLeft) - closed), 0.0F, 1.0F);
    }
}
