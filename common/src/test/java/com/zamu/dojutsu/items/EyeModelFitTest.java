package com.zamu.dojutsu.items;


import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Los modelos 3D de las habilidades oculares (DJT-361): que carguen y que caigan donde esta su entidad. */
class EyeModelFitTest {

    /** Fotogramas que pide cada habilidad en su codigo. */
    private static final Map<String, Integer> FRAMES = Map.ofEntries(Map.entry("asura_path", 3), Map.entry("beams_of_light", 3),
            Map.entry("black_flame", 4), Map.entry("hinokagutsuchi", 4), Map.entry("kamui_hole", 2), Map.entry("kamui_ribbons", 8),
            Map.entry("preta_neck", 2), Map.entry("chibaku_core", 2), Map.entry("chibaku_ball", 6), Map.entry("chibaku_rocks", 3), Map.entry("human_soul", 3),
            Map.entry("king_of_hell", 8), Map.entry("susanoo_ribs", 2), Map.entry("susanoo_flames", 4), Map.entry("susanoo_spine", 2), Map.entry("susanoo_skull", 3),
            Map.entry("susanoo_arm", 6), Map.entry("rebirth_glow", 4), Map.entry("healing_flame", 4), Map.entry("healing_beast", 4), Map.entry("tree_bind_beast", 6));

    @Test
    void ningunNumeroPisaUnPergamino() {
        for (String id : JutsuModelData.eyeModelIds()) {
            assertEquals(0, JutsuModelData.of(id), id + " no es un pergamino");
            assertTrue(JutsuModelData.worldModelOf(id) > 3900, id);
        }
    }

    @Test
    void cadaFotogramaTieneModeloYRespetaLosLimitesDeVanilla() throws IOException {
        for (String id : JutsuModelData.eyeModelIds()) {
            for (int frame = 0; frame < FRAMES.getOrDefault(id, 1); frame++) {
                JsonObject model = model(id, frame);
                for (JsonElement el : model.getAsJsonArray("elements")) {
                    for (String corner : List.of("from", "to")) {
                        for (JsonElement c : el.getAsJsonObject().getAsJsonArray(corner)) {
                            assertTrue(c.getAsDouble() >= -16.0D && c.getAsDouble() <= 32.0D, id + ": " + c);
                        }
                    }
                }
                if (!model.getAsJsonObject("display").has("ground")) {
                    continue; // Blockbench no escribe la escala 1
                }
                for (JsonElement s : model.getAsJsonObject("display").getAsJsonObject("ground").getAsJsonArray("scale")) {
                    assertTrue(s.getAsDouble() <= 4.0D, id + ": vanilla recorta la escala a 4");
                }
            }
        }
    }

    @Test
    void elMisilVaCentradoYElMeteoritoSeApoyaEnSuBase() throws IOException {
        for (String id : List.of("tengai_shinsei", "asura_path")) {
            for (int frame = 0; frame < FRAMES.getOrDefault(id, 1); frame++) {
                JsonObject model = model(id, frame);
                double min = 99.0D;
                double max = -99.0D;
                for (JsonElement el : model.getAsJsonArray("elements")) {
                    JsonObject box = el.getAsJsonObject();
                    if (box.get("name").getAsString().startsWith("bola_")) {
                        min = Math.min(min, box.getAsJsonArray("from").get(2).getAsDouble());
                        max = Math.max(max, box.getAsJsonArray("to").get(2).getAsDouble());
                    }
                }
                JsonObject ground = model.getAsJsonObject("display").getAsJsonObject("ground");
                JsonArray move = ground.getAsJsonArray("translation");
                double centre = ((min + max) / 2.0D - 8.0D) * ground.getAsJsonArray("scale").get(2).getAsDouble()
                        + (move == null ? 0.0D : move.get(2).getAsDouble());
                double base = centre + (max - min) / 2.0D * ground.getAsJsonArray("scale").get(2).getAsDouble();
                assertEquals(0.0D, id.equals("tengai_shinsei") ? base : centre, 0.5D, id);
            }
        }
    }

    private static JsonObject model(String id, int frame) throws IOException {
        int number = JutsuModelData.frameModelOf(JutsuModelData.worldModelOf(id), frame);
        Map<Integer, String> overrides = new HashMap<>();
        for (JsonElement el : read("item/jutsu").getAsJsonArray("overrides")) {
            overrides.put(el.getAsJsonObject().getAsJsonObject("predicate").get("custom_model_data").getAsInt(),
                    el.getAsJsonObject().get("model").getAsString().substring("dojutsu:".length()));
        }
        assertNotNull(overrides.get(number), id + ": sin override " + number);
        return read(overrides.get(number));
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = EyeModelFitTest.class.getResourceAsStream("/assets/dojutsu/models/" + path + ".json")) {
            assertNotNull(in, "no existe " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
