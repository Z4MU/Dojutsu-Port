package com.zamu.dojutsu.entity;

import java.util.Locale;

/**
 * Estela visual de un {@link NinjaProjectile} (F11/DJT-241): el rastro que deja en vuelo y el estallido al
 * impactar. Es <b>dato observable</b> (regla 13): viaja con la entidad como un byte, y cada cliente pinta las
 * particulas por su cuenta en vez de recibirlas del servidor tick a tick.
 *
 * <p>Este enum solo nombra el estilo; las particulas viven en {@link ProjectileTrailFx}. Asi se puede probar sin
 * arrancar Minecraft (los {@code ParticleTypes} no existen fuera del juego).
 */
public enum ProjectileTrail {

    /** Sin estela: el comportamiento de siempre (kunai, bolas de las bestias, el resto de proyectiles). */
    NONE,

    /**
     * Fuego. Los colores salen de {@code fire_bullet/run.mcfunction}, que cada tick soltaba polvo
     * {@code 1 0.4 0.08} (tamano 1) y {@code 1 0.6 0.2} (tamano 0.5) sobre el armor stand.
     */
    FIRE,

    /**
     * Fuego de dragon (DJT-250), para la Bala de llama de dragon. Su {@code run.mcfunction} no soltaba el polvo
     * claro de la Bala de fuego sino polvo <b>rojo puro</b> ({@code 1 0 0}), y ademas gotas de {@code lava} y
     * destellos {@code crit}. Hace todo lo de {@link #FIRE} (sonidos, apagarse en el agua), mas cargado.
     *
     * <p>Va al final: el ordinal es el id de red y los estilos solo se anaden detras.
     */
    DRAGON_FIRE,

    /**
     * Tierra (DJT-270). {@code rock_gun/run.mcfunction} soltaba cada tick 10 trozos de {@code light_gray_terracotta};
     * al chocar, el datapack no hacia nada y aqui levanta polvo y cascotes, como en el anime.
     */
    EARTH,

    /**
     * Agua (DJT-280). La particula de vuelo es la de {@code water_severing_wave/run.mcfunction} ({@code dolphin}), con
     * gotas que caen. Al chocar y al tocar el agua, salpica.
     */
    WATER,

    /** Viento (DJT-312): jirones blancos y celestes que salen del borde del proyectil. Nacio para el Rasenshuriken. */
    WIND,

    /** Nieve (DJT-403): las dos particulas de {@code blizzard/run.mcfunction}. Al acabar se abre y cae. */
    SNOW;

    /** Si es un estilo de fuego: los que crepitan en vuelo y se apagan con "fsss" en el agua. */
    public boolean isFire() {
        return this == FIRE || this == DRAGON_FIRE;
    }

    /** El estilo por su nombre en el JSON del jutsu ({@code "trail": "fire"}); desconocido o vacio = sin estela. */
    public static ProjectileTrail byName(String name) {
        if (name == null || name.isBlank()) {
            return NONE;
        }
        for (ProjectileTrail trail : values()) {
            if (trail.name().equals(name.trim().toUpperCase(Locale.ROOT))) {
                return trail;
            }
        }
        return NONE;
    }

    /**
     * Cada cuantos ticks se relanza el crepitar de vuelo (F11/DJT-242). Cada sonido dura algo mas de un segundo y
     * va pegado a la entidad; solaparlos un poco evita huecos sin amontonar voces.
     */
    public static final int FLIGHT_SOUND_INTERVAL_TICKS = 10;

    /** Primer tick con sonido de vuelo: el mismo en que empieza la estela, cuando ya ha salido de la cara. */
    public static final int FLIGHT_SOUND_FIRST_TICK = 2;

    /** Si en este tick toca relanzar el sonido de vuelo. */
    public static boolean flightSoundDue(int tickCount) {
        return tickCount >= FLIGHT_SOUND_FIRST_TICK
                && (tickCount - FLIGHT_SOUND_FIRST_TICK) % FLIGHT_SOUND_INTERVAL_TICKS == 0;
    }

    /** Identificador de red (el byte sincronizado). */
    public byte id() {
        return (byte) ordinal();
    }

    /** El estilo de un byte recibido; uno fuera de rango (version distinta) cae a {@link #NONE}. */
    public static ProjectileTrail fromId(byte id) {
        ProjectileTrail[] all = values();
        return id >= 0 && id < all.length ? all[id] : NONE;
    }
}
