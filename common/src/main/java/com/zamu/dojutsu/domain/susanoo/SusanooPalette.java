package com.zamu.dojutsu.domain.susanoo;

/**
 * Color del Susanoo de cada personaje (DJT-356). Dominio puro: colores {@code 0xRRGGBB} por id de ojo.
 *
 * <p>El datapack ya lo cambiaba por personaje ({@code effects.mcfunction}), pero con otros tonos; estos son los de la
 * obra. Fugaku y Shin no salen con Susanoo en ella: los suyos son nuestros.
 */
public final class SusanooPalette {

    private static final int ITACHI_RED = 0xD8261C;
    private static final int ITACHI_ORANGE = 0xF26A1B;
    private static final int SASUKE = 0x7A3FD1;

    /** Antes que la armadura, como en la obra: desvio del datapack decidido por el usuario (DJT-525). */
    private static final int HUMANOID = 3;
    private static final int PERFECT = 6;

    private SusanooPalette() {
    }

    /**
     * El color del borde (DJT-524): claro en Itachi, Madara, Shisui y Obito; oscuro en los demas, como en la obra.
     */
    public static int rim(String eyeId, int stage) {
        int rgb = rgb(eyeId, stage);
        return switch (eyeId) {
            case "mangekyo_itachi", "mangekyo_madara", "mangekyo_shisui", "mangekyo_obito" -> mix(rgb, 0xFFFFFF, 0.55F);
            default -> mix(rgb, 0x000000, 0.62F);
        };
    }

    /** De un color a otro, por canales: 0 es el primero y 1 el segundo. */
    public static int mix(int from, int to, float part) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF;
            mixed |= Math.round(a + ((to >> shift & 0xFF) - a) * part) << shift;
        }
        return mixed;
    }

    /**
     * @param eyeId ojo del que sale el Susanoo. El Rinne Sharingan no es de nadie: se pasa el Mangekyo que desperto
     *              su dueno, como el datapack ({@code get_id}); si no consta, cae en el de Sasuke
     * @param stage etapa que se ve (1..6): el de Itachi es rojo, menos el humanoide y el completo, que son naranjas
     */
    public static int rgb(String eyeId, int stage) {
        return switch (eyeId) {
            case "mangekyo_itachi" -> stage == HUMANOID || stage >= PERFECT ? ITACHI_ORANGE : ITACHI_RED;
            case "mangekyo_madara" -> 0x2E5BFF;
            case "mangekyo_indra" -> 0xC45BD6;
            case "mangekyo_shisui" -> 0x3FC468;
            case "mangekyo_obito" -> 0x7FCBF5;
            case "mangekyo_fugaku" -> 0x8A1018;
            case "mangekyo_shin" -> 0x9A9A96;
            default -> SASUKE;
        };
    }
}
