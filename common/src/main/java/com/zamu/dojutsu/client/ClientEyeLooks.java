package com.zamu.dojutsu.client;

import com.zamu.dojutsu.dojutsu.EyePlacement;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache <b>de solo lectura</b> del ojo que se le ve a cada jugador conectado (F11/DJT-248), incluido uno mismo. La
 * alimenta el receptor de {@code EyeLookPayload}; la consume {@code EyeOverlayLayer}.
 *
 * <p>Solo presentacion y <b>sin imports de MC-cliente</b>, como las demas caches de este paquete. Por UUID y no por
 * entidad: sobrevive a que el jugador salga de la vista, muera o cambie de dimension.
 */
public final class ClientEyeLooks {

    /** Que ojo se le ve y donde lo lleva. */
    public record Look(String texture, EyePlacement placement) {
    }

    private static final Map<UUID, Look> LOOKS = new ConcurrentHashMap<>();

    private ClientEyeLooks() {
    }

    /** Anota el aspecto observado; vacio lo olvida (ojo apagado o jugador desconectado). */
    public static void set(UUID player, Optional<String> texture, EyePlacement placement) {
        texture.ifPresentOrElse(key -> LOOKS.put(player, new Look(key, placement)), () -> LOOKS.remove(player));
    }

    /** El ojo que se le ve, o {@code null}. Se consulta por jugador y frame: sin envoltorio. */
    public static Look get(UUID player) {
        return LOOKS.get(player);
    }

    /** Limpia el estado (al desconectar). */
    public static void clear() {
        LOOKS.clear();
    }
}
