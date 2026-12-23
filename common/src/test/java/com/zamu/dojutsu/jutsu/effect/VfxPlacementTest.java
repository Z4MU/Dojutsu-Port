package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

/** Cuanto se separa de la mano un modelo (F11/DJT-309). */
class VfxPlacementTest {

    @Test
    void sinDeclararloVaEnLaPalma() {
        assertEquals(new VfxPlacement(1.5F, 0.0F, 0.0F), parse("{}"));
    }

    @Test
    void leeFueraYDelante() {
        assertEquals(new VfxPlacement(1.5F, 0.16F, 0.3F), parse("{\"vfxHandOffset\": [0.16, 0.3]}"));
        assertEquals(new VfxPlacement(1.5F, 0.16F, 0.0F), parse("{\"vfxHandOffset\": [0.16]}"));
    }

    @Test
    void llegaIgualPorLaRed() {
        ByteBuf buffer = Unpooled.buffer();
        VfxPlacement sent = new VfxPlacement(2.0F, 0.16F, -0.1F);
        VfxPlacement.CODEC.encode(buffer, sent);
        assertEquals(sent, VfxPlacement.CODEC.decode(buffer));
    }

    private static VfxPlacement parse(String json) {
        return VfxPlacement.parse(JsonParser.parseString(json).getAsJsonObject(), 1.5F);
    }
}
