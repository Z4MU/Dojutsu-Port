package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Payload Servidor -&gt; Cliente: que ojo se le ve en la cara a un jugador (F11/DJT-248).
 *
 * <p>El resto de la sincronizacion manda a cada jugador <b>su propio</b> estado; esto es lo unico que se manda a
 * <b>todos</b>, porque un ojo encendido es observable (regla 13). Solo viaja el aspecto: ni uso, ni fatiga, ni
 * que ojo guarda quien lo lleva apagado.
 *
 * @param player  de quien es la cara
 * @param texture clave de {@code EyeAppearance}, o vacio si no se le ve ninguno
 */
public record EyeLookPayload(UUID player, Optional<String> texture) implements CustomPacketPayload {

    public static final Type<EyeLookPayload> TYPE = new Type<>(DojutsuMod.id("eye_look"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EyeLookPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, EyeLookPayload::player,
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), EyeLookPayload::texture,
            EyeLookPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
