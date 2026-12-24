package com.zamu.dojutsu.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** La rafaga de Blizzard (DJT-408): hueca, para que se vea a traves de ella, y con sus diez fotogramas. */
class BlizzardModelTest {

    private static final int FLIGHT = 6;

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = BlizzardModelTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject frame(int frame) throws IOException {
        int number = JutsuModelData.frameModelOf(JutsuModelData.worldModelOf("blizzard"), frame);
        String name = read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .filter(o -> o.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == number)
                .map(o -> o.get("model").getAsString()).findFirst().orElseThrow();
        return read("/assets/dojutsu/models/" + name.substring("dojutsu:".length()) + ".json");
    }

    @Test
    void elCentroQuedaLibreEnTodoElVuelo() throws IOException {
        for (int i = 0; i < FLIGHT; i++) {
            for (JsonElement element : frame(i).getAsJsonArray("elements")) {
                JsonObject cube = element.getAsJsonObject();
                String name = cube.get("name").getAsString();
                if (name.startsWith("bola_")) {
                    assertEquals(1, cube.getAsJsonObject("faces").size(), "la caja del proyectil no se dibuja");
                    continue;
                }
                JsonArray from = cube.getAsJsonArray("from");
                JsonArray to = cube.getAsJsonArray("to");
                double x = (from.get(0).getAsDouble() + to.get(0).getAsDouble()) / 2.0D - 8.0D;
                double y = (from.get(1).getAsDouble() + to.get(1).getAsDouble()) / 2.0D - 8.0D;
                // ocho unidades son un bloque con la rafaga ya crecida
                assertTrue(Math.hypot(x, y) / 8.0D > 0.65D, "fotograma " + i + ": " + name + " tapa el centro");
            }
        }
    }

    @Test
    void ningunCuboSeSaleDeLoQueMinecraftAdmite() throws IOException {
        JsonObject params = read("/data/dojutsu/jutsu/ice/blizzard.json").getAsJsonObject("effectParams");
        assertEquals(FLIGHT, params.getAsJsonObject("animation").get("frames").getAsInt());
        int frames = FLIGHT + params.getAsJsonObject("impactAnimation").get("frames").getAsInt();
        for (int i = 0; i < frames; i++) {
            for (JsonElement element : frame(i).getAsJsonArray("elements")) {
                for (String corner : new String[] {"from", "to"}) {
                    for (JsonElement value : element.getAsJsonObject().getAsJsonArray(corner)) {
                        assertTrue(value.getAsDouble() >= -16.0D && value.getAsDouble() <= 32.0D, "fotograma " + i + " fuera de [-16, 32]");
                    }
                }
            }
        }
    }
}
