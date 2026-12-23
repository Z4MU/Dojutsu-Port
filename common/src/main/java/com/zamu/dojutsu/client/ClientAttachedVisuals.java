package com.zamu.dojutsu.client;

import com.zamu.dojutsu.jutsu.effect.AttachedVisual;
import com.zamu.dojutsu.jutsu.effect.AttachmentBook;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cache <b>de solo lectura</b> de los visuales que lleva pegados cada jugador (F11/DJT-249). La alimenta el receptor
 * de {@code AttachedVisualPayload}; la consumen {@code AttachedVisualLayer} y sus particulas.
 *
 * <p>Lleva su propio reloj, que avanza con el tick de cliente: en pausa se detiene, como el resto del juego. <b>Sin
 * imports de MC-cliente</b>, como las demas caches de este paquete.
 */
public final class ClientAttachedVisuals {

    private static final AttachmentBook<AttachedVisual> ACTIVE = new AttachmentBook<>();
    private static long now;

    private ClientAttachedVisuals() {
    }

    /** Pone, renueva o quita (lo llama el receptor del payload). */
    public static void apply(UUID player, String key, Optional<AttachedVisual> visual) {
        visual.ifPresentOrElse(value -> ACTIVE.put(player, key, value, now, value.durationTicks()),
                () -> ACTIVE.remove(player, key));
    }

    /** Avanza el reloj y retira los vencidos. */
    public static void tick() {
        now++;
        ACTIVE.expire(now);
    }

    public static boolean isEmpty() {
        return ACTIVE.isEmpty();
    }

    public static List<AttachmentBook.Entry<AttachedVisual>> of(UUID player) {
        return ACTIVE.of(player);
    }

    /** Ticks que lleva puesto un visual, para su animacion. */
    public static int age(AttachmentBook.Entry<AttachedVisual> entry) {
        return (int) (now - entry.startedAt());
    }

    /** Limpia el estado (al desconectar). */
    public static void clear() {
        ACTIVE.clear();
        now = 0;
    }
}
