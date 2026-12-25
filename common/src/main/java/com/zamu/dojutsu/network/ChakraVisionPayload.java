package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor -&gt; cliente, solo al dueno del ojo: si ahora mismo tiene la chakra vision encendida (DJT-516). */
public record ChakraVisionPayload(boolean active) implements CustomPacketPayload {

    public static final Type<ChakraVisionPayload> TYPE = new Type<>(DojutsuMod.id("chakra_vision"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChakraVisionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ChakraVisionPayload::active, ChakraVisionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
