package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import com.zamu.dojutsu.dojutsu.EyePlacement;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Payload Cliente -&gt; Servidor: "asi llevo el ojo en mi cara" (F11/DJT-237). Es el unico dato que decide el cliente:
 * depende de su skin y no da ninguna ventaja. Los limites los pone {@link EyePlacement} al decodificarlo.
 */
public record EyePlacementPayload(EyePlacement placement) implements CustomPacketPayload {

    public static final Type<EyePlacementPayload> TYPE = new Type<>(DojutsuMod.id("eye_placement"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EyePlacementPayload> CODEC =
            StreamCodec.composite(EyePlacement.CODEC, EyePlacementPayload::placement, EyePlacementPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
