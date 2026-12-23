package com.zamu.dojutsu.dojutsu;

import com.zamu.dojutsu.client.ClientEyeLooks;
import com.zamu.dojutsu.core.PlayerTickSystem;
import com.zamu.dojutsu.core.TickPhase;
import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.network.EyeLookPayload;
import com.zamu.dojutsu.platform.NetworkService;
import com.zamu.dojutsu.platform.PlatformServices;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;

/**
 * Reparte a <b>todos</b> los clientes que ojo se le ve en la cara a cada jugador (F11/DJT-248).
 *
 * <p><b>No es un sondeo</b> (regla 11). El ojo cambia desde una docena de sitios -toggle, despertar, evolucion,
 * fatiga, falta de chakra-, y todos pasan por {@code PlayerNinjaData.setEye}, que levanta una marca <b>solo si
 * cambia el aspecto</b>. El tick mira esa marca, un booleano, y casi siempre se va sin hacer nada. Va en la ultima
 * fase para que varios cambios del mismo tick salgan en un solo envio.
 *
 * <p>Se manda a todo el servidor y no solo a quien lo tiene a la vista: son unos bytes que cambian muy de vez en
 * cuando, y asi no hace falta enterarse de cada vez que alguien entra en el campo de vision de otro.
 */
public final class EyeLookService implements PlayerTickSystem {

    /** Registra el payload S2C. Llamar en la inicializacion del mod. */
    public static void register() {
        PlatformServices.NETWORK.register(NetworkService.Side.S2C, EyeLookPayload.TYPE, EyeLookPayload.CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> ClientEyeLooks.set(payload.player(), payload.texture())));
    }

    @Override
    public TickPhase phase() {
        return TickPhase.UNLOCKS;
    }

    @Override
    public void tick(ServerPlayer player) {
        if (NinjaData.get(player).consumeEyeLookChanged()) {
            broadcast(player);
        }
    }

    /** Manda a todos el aspecto actual del jugador. */
    public static void broadcast(ServerPlayer player) {
        sendToAll(player, look(player));
    }

    /** Pone al dia a quien acaba de entrar con el aspecto de los que ya estaban. */
    public static void sendOthersTo(ServerPlayer joining) {
        for (ServerPlayer other : joining.server.getPlayerList().getPlayers()) {
            Optional<String> look = other == joining ? Optional.empty() : look(other);
            if (look.isPresent()) {
                PlatformServices.NETWORK.sendToPlayer(joining, new EyeLookPayload(other.getUUID(), look));
            }
        }
    }

    /** Al desconectar: los demas olvidan su ojo. */
    public static void forget(ServerPlayer leaving) {
        sendToAll(leaving, Optional.empty());
    }

    private static Optional<String> look(ServerPlayer player) {
        return EyeAppearance.textureKey(NinjaData.get(player).eye());
    }

    private static void sendToAll(ServerPlayer subject, Optional<String> look) {
        EyeLookPayload payload = new EyeLookPayload(subject.getUUID(), look);
        for (ServerPlayer viewer : subject.server.getPlayerList().getPlayers()) {
            PlatformServices.NETWORK.sendToPlayer(viewer, payload);
        }
    }
}
