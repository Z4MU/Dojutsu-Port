package com.zamu.dojutsu.domain.susanoo;

/**
 * Color del Susanoo de cada personaje (DJT-356). Dominio puro: colores {@code 0xRRGGBB} por id de ojo.
 *
 * <p>El datapack ya lo cambiaba por personaje ({@code effects.mcfunction}), pero con otros tonos; estos son los de la
 * obra. Fugaku y Shin no salen con Susanoo en ella: los suyos son nuestros. No cambian con la etapa: el usuario quiso que los
 * guardianes sigan del color de sus costillas (DJT-529).
 */
public final class SusanooPalette {

    /** El rojo anaranjado del manto de su armadura: asi todas sus etapas van del mismo tono (DJT-531 y DJT-532). */
    private static final int ITACHI = 0xFF5A1E;
    /** El lila de su modelo, con el borde y las llamas de el (DJT-533). */
    private static final int SASUKE = 0xC894FF;
    private static final int SASUKE_RIM = 0x2E1656;
    private static final int SASUKE_FLAMES = 0x9A5CEB;
    /** El azul de su modelo, con el borde celeste y las llamas de el (DJT-535). */
    private static final int MADARA = 0x4A66F8;
    private static final int MADARA_RIM = 0xB8D4FF;
    private static final int MADARA_FLAMES = 0x325ADE;

    /** El verde de su modelo, con el borde verde agua y las llamas de el (DJT-538). */
    private static final int SHISUI = 0x2CB84E;
    private static final int SHISUI_RIM = 0x86FDDA;
    private static final int SHISUI_FLAMES = 0x18A848;

    private SusanooPalette() {
    }

    /**
     * El color del borde (DJT-524): claro en Itachi, Madara, Shisui y Obito; oscuro en los demas, como en la obra.
     */
    public static int rim(String eyeId) {
        int rgb = rgb(eyeId);
        return switch (eyeId) {
            case "mangekyo_madara" -> MADARA_RIM;
            case "mangekyo_shisui" -> SHISUI_RIM;
            case "mangekyo_itachi", "mangekyo_obito" -> mix(rgb, 0xFFFFFF, 0.55F);
            default -> rgb == SASUKE ? SASUKE_RIM : mix(rgb, 0x000000, 0.62F);
        };
    }

    /** Si sus huesos van con el color mas lleno, para no desentonar con los modelos macizos de las etapas siguientes (DJT-532). */
    public static boolean isVivid(int rgb) {
        return rgb == ITACHI || rgb == SASUKE || rgb == MADARA || rgb == SHISUI;
    }

    /** El de las llamas de la espalda, a partir del de los huesos. */
    public static int flames(int rgb) {
        return rgb == SASUKE ? SASUKE_FLAMES : rgb == MADARA ? MADARA_FLAMES : rgb == SHISUI ? SHISUI_FLAMES : mix(rgb, 0xFFFFFF, 0.25F);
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
     */
    public static int rgb(String eyeId) {
        return switch (eyeId) {
            case "mangekyo_itachi" -> ITACHI;
            case "mangekyo_madara" -> MADARA;
            case "mangekyo_indra" -> 0xC45BD6;
            case "mangekyo_shisui" -> SHISUI;
            case "mangekyo_obito" -> 0x7FCBF5;
            case "mangekyo_fugaku" -> 0x8A1018;
            case "mangekyo_shin" -> 0x9A9A96;
            default -> SASUKE;
        };
    }
}
