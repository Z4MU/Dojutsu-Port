package com.zamu.dojutsu.jutsu.effect;

import java.util.Locale;

/**
 * A que parte del jugador va pegado el visual de un jutsu (F11/DJT-249). En el JSON, {@code "vfxAttach"}; si no se
 * declara, lo decide la familia: un golpe cargado va en la mano y un buff envuelve el cuerpo.
 */
public enum VfxAttach {

    /** No se pega a nadie: el visual suelto de DJT-239, en el sitio donde se lanzo. */
    NONE,
    /** La mano principal: Chidori, Rasengan. */
    HAND,
    /** Alrededor del cuerpo: armaduras y mantos. */
    BODY,
    /** Siguiendo a la cabeza: las marcas de Creation Rebirth (DJT-424). */
    FACE;

    /** Por su nombre en el JSON; vacio o desconocido, el valor por defecto de la familia. */
    static VfxAttach byName(String name, VfxAttach fallback) {
        for (VfxAttach attach : values()) {
            if (attach.name().toLowerCase(Locale.ROOT).equals(name)) {
                return attach;
            }
        }
        return fallback;
    }

    /** El de un byte de red; fuera de rango (version distinta), ninguno. */
    static VfxAttach fromId(byte id) {
        return id >= 0 && id < values().length ? values()[id] : NONE;
    }
}
