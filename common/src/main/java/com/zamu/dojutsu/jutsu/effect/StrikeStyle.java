package com.zamu.dojutsu.jutsu.effect;

import java.util.Locale;

/** Como se descarga un golpe cargado (F11/DJT-300). En el JSON, {@code "strike"}. */
public enum StrikeStyle {

    /** Hay que golpear con la mano, como siempre. */
    PUNCH,
    /** Embestida: corres y, al chocar con alguien, golpea solo. Chidori y Raikiri. */
    CHARGE,
    /** Impulso: te lanza hacia delante al formarse y golpea a lo que encuentre. Los Rasengan. */
    LUNGE;

    static StrikeStyle byName(String name) {
        for (StrikeStyle style : values()) {
            if (style.name().toLowerCase(Locale.ROOT).equals(name)) {
                return style;
            }
        }
        return PUNCH;
    }

    /** Si basta con chocar, sin dar el golpe. */
    boolean strikesOnContact() {
        return this != PUNCH;
    }
}
