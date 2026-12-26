package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zamu.dojutsu.client.render.ProjectileAnimation;
import com.zamu.dojutsu.items.JutsuModelData;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** El abanico de Ice Spear (DJT-407), que sube antes que los bloques. */
class CellModelTest {

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = CellModelTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static CellStructure spear() throws IOException {
        return cells("ice/ice_spear");
    }

    private static CellStructure cells(String jutsu) throws IOException {
        return StructureEffect.Params.parse(read("/data/dojutsu/jutsu/" + jutsu + ".json").getAsJsonObject("effectParams"))
                .cells().orElseThrow();
    }

    @Test
    void conTechoBajoNoLoAtraviesa() throws IOException {
        CellModel model = spear().model().orElseThrow();
        for (int layers = 1; layers <= 7; layers++) {
            CellModel.Fit fit = model.fit(layers);
            assertEquals(layers, model.heights().get(fit.lastFrame()) * fit.size(), 0.001F, "techo a " + layers);
        }
        assertEquals(new CellModel.Fit(3, 1.0F), model.fit(7));
    }

    @Test
    void estaEnteroAntesDeQueSalganLosBloques() throws IOException {
        assertTrue(spear().model().orElseThrow().heights().size() < spear().riseTicks());
        assertEquals(List.of(0, 1, 2, 3, 3, 3, 3),
                IntStream.range(0, 7).mapToObj(age -> ProjectileAnimation.onceFrameIndex(age, 4, 1)).toList());
    }

    @Test
    void cadaFotogramaExisteCabeYMideLoQueDice() throws IOException {
        for (String jutsu : List.of("ice/ice_spear", "wood/great_spear_tree")) {
            fits(jutsu.substring(jutsu.indexOf('/') + 1), cells(jutsu).model().orElseThrow());
        }
    }

    private static void fits(String id, CellModel model) throws IOException {
        List<JsonElement> overrides = read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides").asList();
        for (int frame = 0; frame < model.heights().size() + model.breakFrames(); frame++) {
            int number = JutsuModelData.frameModelOf(JutsuModelData.worldModelOf(id), frame);
            String name = overrides.stream().map(JsonElement::getAsJsonObject)
                    .filter(o -> o.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == number)
                    .map(o -> o.get("model").getAsString()).findFirst().orElseThrow();
            JsonObject json = read("/assets/dojutsu/models/" + name.substring("dojutsu:".length()) + ".json");
            double top = -16.0D;
            for (JsonElement element : json.getAsJsonArray("elements")) {
                JsonObject cube = element.getAsJsonObject();
                for (String corner : List.of("from", "to")) {
                    for (JsonElement value : cube.getAsJsonArray(corner)) {
                        assertTrue(value.getAsDouble() >= -16.0D && value.getAsDouble() <= 32.0D, name + " fuera de [-16, 32]");
                    }
                }
                top = Math.max(top, cube.getAsJsonArray("to").get(1).getAsDouble());
            }
            if (frame < model.heights().size()) {
                // el suelo del modelo esta en y = -15
                assertEquals(model.heights().get(frame), (top + 15.0D) / 16.0D * model.scale(), 0.1D, name);
            }
        }
    }

    @Test
    void sinAlturasFalla() {
        JsonObject wrong = JsonParser.parseString("{\"model\": {\"scale\": 2}}").getAsJsonObject();
        assertThrows(IllegalArgumentException.class, () -> CellModel.parse(wrong));
        assertTrue(CellModel.parse(new JsonObject()).isEmpty());
    }
}
