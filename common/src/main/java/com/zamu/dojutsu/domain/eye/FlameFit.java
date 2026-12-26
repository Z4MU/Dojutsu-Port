package com.zamu.dojutsu.domain.eye;

/**
 * Cuanto se estira la llama negra para cubrir a una criatura (DJT-370). El modelo tiene las medidas de un jugador.
 *
 * @param side  a lo ancho
 * @param up    a lo alto
 * @param front a lo largo del cuerpo
 */
public record FlameFit(float side, float up, float front) {

    private static final float PLAYER_WIDTH = 0.6F;
    private static final float PLAYER_HEIGHT = 1.8F;

    /** Por debajo de esta proporcion entre alto y ancho no va de pie: su cuerpo es largo y la caja no lo cubre entero. */
    private static final float UPRIGHT = 1.8F;

    /** Las alas de una gallina no caben en su caja: mas estrecha, la llama quedaria dentro de ella. */
    private static final float SMALLEST_LONG = 0.95F;

    /** La caja del dragon es casi el doble de alta que su cuerpo: a la altura entera, la llama flotaria sobre el lomo. */
    private static final float HUGE_WIDTH = 10.0F;
    private static final float HUGE_HEIGHT = 0.45F;

    /** Un dragon no necesita lenguas de quince bloques. */
    private static final float MAX = 8.0F;

    public static FlameFit of(float width, float height) {
        float wide = width / PLAYER_WIDTH;
        float tall = height / PLAYER_HEIGHT;
        if (isUpright(width, height)) {
            return new FlameFit(clamp(wide), clamp(tall), clamp(wide));
        }
        if (width >= HUGE_WIDTH) {
            tall *= HUGE_HEIGHT;
        }
        wide = Math.max(wide, SMALLEST_LONG);
        return new FlameFit(clamp(wide * 0.8F), clamp(tall * 1.15F), clamp(wide * 1.3F));
    }

    /** Si va de pie, como un jugador. */
    public static boolean isUpright(float width, float height) {
        return height >= width * UPRIGHT;
    }

    private static float clamp(float scale) {
        return Math.clamp(scale, 0.2F, MAX);
    }
}
