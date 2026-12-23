package com.zamu.dojutsu.jutsu.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Que lleva pegado cada jugador y hasta cuando (F11/DJT-249). La usan el servidor -para poner al dia a quien entra- y
 * el cliente -para dibujar-, cada uno con su reloj. Pura: {@code V} es lo que se guarda.
 *
 * <p>Cada visual tiene una clave por jugador. Volver a ponerlo con la misma clave lo <b>renueva</b> en vez de apilar
 * otro encima: Fireproof dura un segundo y no tiene enfriamiento, asi que se relanza sin parar. Al renovar conserva
 * cuando empezo, para que la animacion siga y no de un tiron en cada relanzamiento.
 */
public final class AttachmentBook<V> {

    /** Un visual puesto. */
    public record Entry<V>(V value, long startedAt, long expiresAt) {
    }

    private final Map<UUID, Map<String, Entry<V>>> byPlayer = new HashMap<>();

    /** Pone o renueva un visual. */
    public void put(UUID player, String key, V value, long now, int durationTicks) {
        byPlayer.computeIfAbsent(player, id -> new HashMap<>()).merge(key,
                new Entry<>(value, now, now + Math.max(1, durationTicks)),
                (old, fresh) -> old.expiresAt() > now
                        ? new Entry<>(fresh.value(), old.startedAt(), fresh.expiresAt()) : fresh);
    }

    /** Quita un visual antes de tiempo; {@code true} si estaba puesto. */
    public boolean remove(UUID player, String key) {
        Map<String, Entry<V>> visuals = byPlayer.get(player);
        if (visuals == null || visuals.remove(key) == null) {
            return false;
        }
        if (visuals.isEmpty()) {
            byPlayer.remove(player);
        }
        return true;
    }

    /** Quita todos los de un jugador y devuelve sus claves. */
    public List<String> removeAll(UUID player) {
        Map<String, Entry<V>> visuals = byPlayer.remove(player);
        return visuals == null ? List.of() : List.copyOf(visuals.keySet());
    }

    /** Descarta los que ya vencieron. */
    public void expire(long now) {
        for (Iterator<Map<String, Entry<V>>> it = byPlayer.values().iterator(); it.hasNext();) {
            Map<String, Entry<V>> visuals = it.next();
            visuals.values().removeIf(entry -> entry.expiresAt() <= now);
            if (visuals.isEmpty()) {
                it.remove();
            }
        }
    }

    /** Los de un jugador. */
    public List<Entry<V>> of(UUID player) {
        Map<String, Entry<V>> visuals = byPlayer.get(player);
        return visuals == null ? List.of() : new ArrayList<>(visuals.values());
    }

    /** Recorre las claves y visuales de un jugador. */
    public void forEach(UUID player, BiConsumer<String, Entry<V>> action) {
        byPlayer.getOrDefault(player, Map.of()).forEach(action);
    }

    /** Jugadores que llevan algo. */
    public List<UUID> players() {
        return List.copyOf(byPlayer.keySet());
    }

    public boolean isEmpty() {
        return byPlayer.isEmpty();
    }

    public void clear() {
        byPlayer.clear();
    }
}
