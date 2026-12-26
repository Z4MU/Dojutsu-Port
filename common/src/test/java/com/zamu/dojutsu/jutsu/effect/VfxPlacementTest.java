package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Cuanto se separa de la mano un modelo (F11/DJT-309). */
class VfxPlacementTest {

    @Test
    void sinDeclararloVaEnLaPalma() {
        assertEquals(new VfxPlacement(1.5F, 0.0F, 0.0F, Optional.empty(), Optional.empty()), parse("{}"));
    }

    @Test
    void leeFueraYDelante() {
        assertEquals(new VfxPlacement(1.5F, 0.16F, 0.3F, Optional.empty(), Optional.empty()), parse("{\"vfxHandOffset\": [0.16, 0.3]}"));
        assertEquals(new VfxPlacement(1.5F, 0.16F, 0.0F, Optional.empty(), Optional.empty()), parse("{\"vfxHandOffset\": [0.16]}"));
    }

    @Test
    void soloFijaElBrazoSiLoDeclara() {
        assertEquals(Optional.of(163.0F), parse("{\"vfxArmPitch\": 163}").armPitch());
        assertEquals(Optional.of(0.0F), parse("{\"vfxArmPitch\": 0}").armPitch()); // colgando, pero quieto
    }

    @Test
    void lasParticulasPropiasSoloCambianSiLoDeclara() {
        assertEquals(Optional.empty(), parse("{\"firstPersonMoving\": true}").ownView());
        assertEquals(Optional.of(new VfxPlacement.OwnView(0.15F, true)),
                parse("{\"firstPersonDensity\": 0.15, \"firstPersonMoving\": true}").ownView());
    }

    @Test
    void llegaIgualPorLaRed() {
        ByteBuf buffer = Unpooled.buffer();
        VfxPlacement sent = new VfxPlacement(2.0F, 0.16F, -0.1F, Optional.of(163.0F),
                Optional.of(new VfxPlacement.OwnView(0.15F, true)));
        VfxPlacement.CODEC.encode(buffer, sent);
        assertEquals(sent, VfxPlacement.CODEC.decode(buffer));
        VfxPlacement.CODEC.encode(buffer, sent.alongLook(0.4F));
        assertEquals(sent.alongLook(0.4F), VfxPlacement.CODEC.decode(buffer));
    }

    private static VfxPlacement parse(String json) {
        return VfxPlacement.parse(JsonParser.parseString(json).getAsJsonObject(), 1.5F);
    }
}
