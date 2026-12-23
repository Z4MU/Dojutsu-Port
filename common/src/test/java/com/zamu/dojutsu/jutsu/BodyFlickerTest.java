package com.zamu.dojutsu.jutsu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.zamu.dojutsu.jutsu.effect.TeleportEffect;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Los cinco Cuerpos Parpadeantes comparten salto y espera, como internal/rng_tp en el datapack (F11/DJT-308). */
class BodyFlickerTest {

    private static final List<String> FIVE = List.of("fire/fire_transport", "wind/wind_instantaneous_body",
            "lightning/lightning_instantaneous_body", "earth/earth_instantaneous_body",
            "water/water_instantaneous_body");

    @Test
    void saltanHastaSesentaBloquesCadaTreintaSegundos() throws IOException {
        for (String path : FIVE) {
            JutsuEntry entry = entry(path);
            assertEquals(600, entry.definition().cooldownTicks(), path); // d.rng_tp_cd 600
            assertEquals(60.0D, TeleportEffect.Params.parse(entry.effectParams().getAsJsonObject()).maxRange(), path);
        }
    }

    @Test
    void lanzarUnoPoneEnEsperaALosCincoYANadieMas() throws IOException {
        List<JutsuEntry> all = new ArrayList<>();
        for (String path : FIVE) {
            all.add(entry(path));
        }
        JutsuEntry substitution = entry("universal/substitution");
        all.add(substitution);
        assertEquals(all.subList(0, 5).stream().map(JutsuEntry::id).toList(),
                JutsuCastPipeline.sharingCooldown(all.get(3), all));
        assertEquals(List.of("substitution"), JutsuCastPipeline.sharingCooldown(substitution, all));
    }

    private static JutsuEntry entry(String path) throws IOException {
        try (InputStream in = BodyFlickerTest.class.getResourceAsStream("/data/dojutsu/jutsu/" + path + ".json")) {
            JsonElement json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return JutsuEntry.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        }
    }
}
