package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.client.render.VictimView;
import com.zamu.dojutsu.platform.NetworkService;
import com.zamu.dojutsu.platform.PlatformServices;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Servidor -&gt; cliente, solo a la victima: algo que ve un momento y que no es un estado suyo (DJT-396 y 397). Los que duran
 * lo que un estado (Tsukuyomi, Genjutsu) no lo necesitan.
 */
public record VictimViewPayload(Kind kind) implements CustomPacketPayload {

    public static final int LIGHT_TICKS = 30;
    public static final int TRAVEL_TICKS = 20;

    /** Que ve. */
    public enum Kind {
        /** La luz de Beams of Light cayendole encima. */
        LIGHT,
        /** El ojo de la frente al viajar con Amenominaka. */
        TRAVEL
    }

    public static final Type<VictimViewPayload> TYPE = new Type<>(DojutsuMod.id("victim_view"));

    public static final StreamCodec<ByteBuf, VictimViewPayload> CODEC = ByteBufCodecs.BOOL.map(
            travel -> new VictimViewPayload(travel ? Kind.TRAVEL : Kind.LIGHT), payload -> payload.kind() == Kind.TRAVEL);

    /** Registra el payload. Llamar en la inicializacion del mod. */
    public static void register() {
        PlatformServices.NETWORK.register(NetworkService.Side.S2C, TYPE, CODEC,
                (payload, context) -> context.enqueueWork(() -> VictimView.start(payload.kind())));
    }

    public static void send(ServerPlayer victim, Kind kind) {
        PlatformServices.NETWORK.sendToPlayer(victim, new VictimViewPayload(kind));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
