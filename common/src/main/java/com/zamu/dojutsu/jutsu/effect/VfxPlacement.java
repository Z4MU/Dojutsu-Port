package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.GsonHelper;
import io.netty.buffer.ByteBuf;

/**
 * Tamano y sitio de un modelo pegado a un jugador (F11/DJT-309). {@code "vfxHandOffset": [fuera, delante]}, en bloques,
 * lo separa de la palma en tercera persona: la mano esta a 6 pixeles del eje del cuerpo y la pierna ocupa 4, asi que un
 * modelo ancho se mete en ella. En primera persona no cuenta: ahi no hay pierna.
 *
 * @param scale   tamano
 * @param outward hacia fuera del cuerpo, en la mano que sea
 * @param ahead   hacia delante, con el brazo caido
 * @param armPitch {@code "vfxArmPitch"}: grados a los que se queda quieto ese brazo mientras dura (0 colgando, 90 al frente,
 *                180 en alto), o vacio si se mueve como siempre. Con una bola de bloque y medio, el balanceo al correr la
 *                metia en el suelo. Tambien es solo de tercera persona
 */
public record VfxPlacement(float scale, float outward, float ahead, Optional<Float> armPitch) {

    static final StreamCodec<ByteBuf, VfxPlacement> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, VfxPlacement::scale,
            ByteBufCodecs.FLOAT, VfxPlacement::outward,
            ByteBufCodecs.FLOAT, VfxPlacement::ahead,
            ByteBufCodecs.optional(ByteBufCodecs.FLOAT), VfxPlacement::armPitch,
            VfxPlacement::new);

    static VfxPlacement parse(JsonObject json, float scale) {
        JsonArray offset = GsonHelper.getAsJsonArray(json, "vfxHandOffset", new JsonArray());
        return new VfxPlacement(scale, offset.size() > 0 ? offset.get(0).getAsFloat() : 0.0F,
                offset.size() > 1 ? offset.get(1).getAsFloat() : 0.0F,
                json.has("vfxArmPitch") ? Optional.of(GsonHelper.getAsFloat(json, "vfxArmPitch")) : Optional.empty());
    }
}
