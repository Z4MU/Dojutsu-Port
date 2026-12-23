package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.jutsu.effect.AttachedVisual;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Payload Servidor -&gt; Cliente, a todos: pon, renueva o quita un visual pegado a un jugador (F11/DJT-249). Es
 * observable (regla 13): lo ven los demas. La cuenta atras la lleva cada cliente, asi que un manto de treinta
 * segundos cuesta un paquete.
 *
 * @param player quien lo lleva
 * @param key    cual de los suyos es; repetir la clave lo renueva
 * @param visual el visual, o vacio para quitarlo antes de tiempo
 */
public record AttachedVisualPayload(UUID player, String key, Optional<AttachedVisual> visual)
        implements CustomPacketPayload {

    public static final Type<AttachedVisualPayload> TYPE = new Type<>(DojutsuMod.id("attached_visual"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AttachedVisualPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AttachedVisualPayload::player,
            ByteBufCodecs.STRING_UTF8, AttachedVisualPayload::key,
            ByteBufCodecs.optional(AttachedVisual.CODEC), AttachedVisualPayload::visual,
            AttachedVisualPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
