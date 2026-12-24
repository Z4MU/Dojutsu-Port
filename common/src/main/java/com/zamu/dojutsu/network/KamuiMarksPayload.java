package com.zamu.dojutsu.network;

import com.zamu.dojutsu.DojutsuMod;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.joml.Vector3f;

/**
 * Payload Servidor -&gt; Cliente, <b>solo a quien puede verlas</b>: las marcas de Kamui que tiene cerca ahora mismo (DJT-380).
 * Sustituye a la lista anterior. No dice de quien es cada una.
 */
public record KamuiMarksPayload(List<Vector3f> marks) implements CustomPacketPayload {

    public static final Type<KamuiMarksPayload> TYPE = new Type<>(DojutsuMod.id("kamui_marks"));

    public static final StreamCodec<RegistryFriendlyByteBuf, KamuiMarksPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F.apply(ByteBufCodecs.list()), KamuiMarksPayload::marks, KamuiMarksPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
