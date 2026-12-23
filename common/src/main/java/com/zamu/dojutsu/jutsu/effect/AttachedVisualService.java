package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.client.ClientAttachedVisuals;
import com.zamu.dojutsu.network.AttachedVisualPayload;
import com.zamu.dojutsu.platform.NetworkService;
import com.zamu.dojutsu.platform.PlatformServices;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Pone y quita visuales pegados a los jugadores (F11/DJT-249). Lo que se ve lo lleva cada cliente; el servidor solo
 * avisa de los cambios y recuerda lo que hay puesto para contarselo a quien entre.
 */
public final class AttachedVisualService {

    private static final AttachmentBook<AttachedVisual> ACTIVE = new AttachmentBook<>();

    private AttachedVisualService() {
    }

    /** Registra el payload S2C. Llamar en la inicializacion del mod. */
    public static void register() {
        PlatformServices.NETWORK.register(NetworkService.Side.S2C, AttachedVisualPayload.TYPE,
                AttachedVisualPayload.CODEC, (payload, context) -> context.enqueueWork(
                        () -> ClientAttachedVisuals.apply(payload.player(), payload.key(), payload.visual())));
    }

    /** Pone un visual, o lo renueva si ya llevaba uno con esa clave. */
    public static void start(ServerPlayer player, String key, AttachedVisual visual) {
        long now = player.server.getTickCount();
        ACTIVE.expire(now);
        ACTIVE.put(player.getUUID(), key, visual, now, visual.durationTicks());
        sendToAll(player, new AttachedVisualPayload(player.getUUID(), key, Optional.of(visual)));
    }

    /** Quita un visual antes de tiempo (el golpe ya se descargo). Sin efecto si no estaba puesto. */
    public static void stop(ServerPlayer player, String key) {
        if (ACTIVE.remove(player.getUUID(), key)) {
            sendToAll(player, new AttachedVisualPayload(player.getUUID(), key, Optional.empty()));
        }
    }

    /** Quita todos los de un jugador: al morir y al desconectar. */
    public static void stopAll(ServerPlayer player) {
        for (String key : ACTIVE.removeAll(player.getUUID())) {
            sendToAll(player, new AttachedVisualPayload(player.getUUID(), key, Optional.empty()));
        }
    }

    /** Pone al dia a quien acaba de entrar, con lo que le quede a cada visual. */
    public static void sendAllTo(ServerPlayer joining) {
        long now = joining.server.getTickCount();
        ACTIVE.expire(now);
        for (UUID owner : ACTIVE.players()) {
            ACTIVE.forEach(owner, (key, entry) -> PlatformServices.NETWORK.sendToPlayer(joining,
                    new AttachedVisualPayload(owner, key,
                            Optional.of(entry.value().withDuration((int) (entry.expiresAt() - now))))));
        }
    }

    /** Olvida todo (cierre del servidor): los ticks son de la partida que acaba. */
    public static void clear() {
        ACTIVE.clear();
    }

    private static void sendToAll(ServerPlayer subject, AttachedVisualPayload payload) {
        for (ServerPlayer viewer : subject.server.getPlayerList().getPlayers()) {
            PlatformServices.NETWORK.sendToPlayer(viewer, payload);
        }
    }
}
