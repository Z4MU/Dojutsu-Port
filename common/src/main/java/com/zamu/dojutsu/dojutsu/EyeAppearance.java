package com.zamu.dojutsu.dojutsu;

import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import java.util.Optional;

/**
 * Que aspecto tiene el ojo de un jugador, visto desde fuera (F11/DJT-248). Pura.
 *
 * <p>Solo se ve un ojo <b>encendido</b> ({@link EyeState#poweredEye()}): al apagarlo con la tecla desaparece de la
 * cara, que era lo que le faltaba al toggle de DJT-230. El aspecto es una clave de textura, por convenio
 * {@code textures/eye/<id del ojo>.png}, con dos variantes:
 * <ul>
 *   <li>el <b>Sharingan base</b> gana tomoe con el uso: {@code sharingan_1}, {@code _2} y {@code _3}. En el
 *       datapack eran tres items distintos ({@code Eye:2}, {@code 3} y {@code 4});</li>
 *   <li>la forma <b>eterna</b> anade {@code _eternal}.</li>
 * </ul>
 */
public final class EyeAppearance {

    /** Ojo cuya textura cambia con los tomoe. */
    static final String SHARINGAN = "sharingan";

    /** Uso a partir del cual se ven dos tomoe (los mismos umbrales que cobra {@code sharingan.json}). */
    static final int TWO_TOMOE_USE = 144001;

    /** Uso a partir del cual se ven los tres. */
    static final int THREE_TOMOE_USE = 216000;

    /** Sufijo de la forma eterna. */
    static final String ETERNAL_SUFFIX = "_eternal";

    private EyeAppearance() {
    }

    /** Clave de la textura que se ve en la cara, o vacio si no hay ojo encendido. */
    public static Optional<String> textureKey(EyeState state) {
        return state.poweredEye().map(eyeId -> {
            String base = SHARINGAN.equals(eyeId) ? eyeId + "_" + tomoe(state) : eyeId;
            return state.eternal() ? base + ETERNAL_SUFFIX : base;
        });
    }

    /**
     * La clave sin la forma eterna, para cuando el ojo no tiene textura propia de esa forma. La marca de eterno
     * sobrevive a cambiar de ojo: quien pasa de un Mangekyo Eterno a un Rinnegan la conserva, y no existe un Rinnegan
     * eterno que dibujar.
     */
    public static String withoutEternal(String textureKey) {
        return textureKey.endsWith(ETERNAL_SUFFIX)
                ? textureKey.substring(0, textureKey.length() - ETERNAL_SUFFIX.length()) : textureKey;
    }

    /**
     * Si dos estados se ven igual desde fuera. Se llama en cada cambio del estado del ojo -varias veces por
     * segundo, por los contadores-, asi que compara sin construir la clave.
     */
    public static boolean sameLook(EyeState a, EyeState b) {
        if (a.enabled() != b.enabled() || a.eternal() != b.eternal() || !a.activeEye().equals(b.activeEye())) {
            return false;
        }
        boolean sharingan = a.activeEye().isPresent() && SHARINGAN.equals(a.activeEye().get());
        return !sharingan || tomoe(a) == tomoe(b);
    }

    /** Si el ojo que lleva es maduro: el Sharingan, con sus tres tomoe; los demas ojos no tienen tomoe que ganar (DJT-394). */
    public static boolean hasThreeTomoe(EyeState state) {
        return state.activeEye().filter(SHARINGAN::equals).isEmpty() || tomoe(state) == 3;
    }

    /** Desde dos tomoe; los demas ojos no tienen tomoe que ganar. */
    public static boolean hasTwoTomoe(EyeState state) {
        return state.activeEye().filter(SHARINGAN::equals).isEmpty() || tomoe(state) >= 2;
    }

    private static int tomoe(EyeState state) {
        int use = state.useLevel(EyeFamily.SHARINGAN);
        return use >= THREE_TOMOE_USE ? 3 : use >= TWO_TOMOE_USE ? 2 : 1;
    }
}
