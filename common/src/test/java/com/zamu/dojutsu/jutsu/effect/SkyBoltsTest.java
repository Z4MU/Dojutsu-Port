package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** El rayo del cielo es de Lightning Bolt y del Kirin, como en el datapack (F11/DJT-304). */
class SkyBoltsTest {

    @Test
    void soloCaenDelCieloLosQueLosInvocabanEnElDatapack() throws IOException {
        assertEquals(1, boltsOf("lightning_bolt"));
        assertEquals(1, boltsOf("kirin"));
        for (String strike : new String[] {"chidori", "lightning_cutter", "drilling_hand_of_sage_lightning"}) {
            assertEquals(0, boltsOf(strike), strike);
        }
    }

    private static int boltsOf(String jutsu) throws IOException {
        try (InputStream in = SkyBoltsTest.class.getResourceAsStream(
                "/data/dojutsu/jutsu/lightning/" + jutsu + ".json")) {
            return SkyBolts.count(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("effectParams"));
        }
    }
}
