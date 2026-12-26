package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zamu.dojutsu.items.JutsuModelData;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tree Bind Flourishing Burial (DJT-433). */
class BindEffectTest {

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = BindEffectTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static BindEffect.Params treeBind() throws IOException {
        return BindEffect.Params.parse(read("/data/dojutsu/jutsu/wood/tree_bind_flourishing_burial.json").getAsJsonObject("effectParams"));
    }

    @Test
    void duraYAlcanzaLoDelDatapack() throws IOException {
        assertEquals(200, treeBind().durationTicks());
        assertEquals(10.0D, treeBind().range());
        assertEquals("dojutsu:jutsu.wood", treeBind().sfx().sound().orElseThrow().toString());
    }

    @Test
    void siSeCortaNadieSigueClavadoUnSegundo() {
        assertTrue(BindEffect.HOLD_TICKS < 20);
    }

    @Test
    void cadaCuerpoLlevaElSuyo() throws IOException {
        assertEquals("tree_bind_flourishing_burial", treeBind().modelFor(0.6F, 1.8F));
        assertEquals("tree_bind_beast", treeBind().modelFor(0.9F, 1.4F));
    }

    @Test
    void tieneTodosSusFotogramasYElSeco() throws IOException {
        List<JsonElement> overrides = read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides").asList();
        for (String id : List.of("tree_bind_flourishing_burial", "tree_bind_beast")) {
            for (int frame = 0; frame <= treeBind().riseFrames(); frame++) {
                int number = JutsuModelData.frameModelOf(JutsuModelData.worldModelOf(id), frame);
                String expected = "dojutsu:item/jutsu_3d/" + id + (frame == 0 ? "" : "_" + frame);
                assertTrue(overrides.stream().map(JsonElement::getAsJsonObject)
                        .anyMatch(o -> o.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == number
                                && o.get("model").getAsString().equals(expected)), expected);
                read("/assets/dojutsu/models/item/jutsu_3d/" + id + (frame == 0 ? "" : "_" + frame) + ".json");
            }
        }
    }
}
