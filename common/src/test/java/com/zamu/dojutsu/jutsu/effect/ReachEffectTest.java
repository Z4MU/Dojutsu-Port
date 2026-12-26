package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Great Forest (DJT-434). */
class ReachEffectTest {

    private static final Vec3 FROM = new Vec3(0.3D, 1.37D, 0.0D);
    private static final Vec3 AHEAD = new Vec3(0.0D, 0.0D, 1.0D);

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = ReachEffectTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static ReachEffect.Params forest() throws IOException {
        return ReachEffect.Params.parse(read("/data/dojutsu/jutsu/wood/great_forest.json").getAsJsonObject("effectParams"));
    }

    /** Alguien de pie, del tamano de un jugador. */
    private static AABB someone(double x, double z) {
        return new AABB(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.8D, z + 0.3D);
    }

    @Test
    void hiereAQuienTocanLasRamasYNoAlRestoComoElDatapack() throws IOException {
        assertEquals(12.0F, forest().damage());
        assertTrue(forest().touches(someone(0.0D, 4.6D), FROM, AHEAD, 4.6D));
        assertTrue(forest().touches(someone(0.0D, 1.0D), FROM, AHEAD, 4.6D), "pegado a quien lanza");
        assertTrue(forest().touches(someone(-0.8D, 4.4D), FROM, AHEAD, 4.6D), "las puntas se abren");
        assertFalse(forest().touches(someone(0.0D, 6.2D), FROM, AHEAD, 4.6D), "demasiado lejos");
        assertFalse(forest().touches(someone(2.0D, 3.0D), FROM, AHEAD, 4.6D), "a un lado");
        assertFalse(forest().touches(someone(0.0D, -1.0D), FROM, AHEAD, 4.6D), "detras");
        assertFalse(forest().touches(someone(0.0D, 4.6D), FROM, AHEAD, 2.0D), "aun no ha llegado");
    }

    @Test
    void contraUnaParedSaleMasCorto() throws IOException {
        assertEquals(1.0F, forest().shown(4.6D));
        assertEquals(0.5F, forest().shown((4.6D + ReachEffect.HAND) / 2.0D), 0.001F);
        assertTrue(forest().shown(0.3D) > 0.0F);
    }

    @Test
    void saleYVuelveMientrasEstaQuieto() throws IOException {
        assertEquals(forest().rootTicks(), forest().animation().frames() * forest().animation().frameTicks());
        assertEquals(1.0D, forest().out().getLast());
    }

    @Test
    void losDiezFotogramasTienenModeloDentroDelLimite() throws IOException {
        List<JsonElement> overrides = read("/assets/dojutsu/models/item/jutsu.json").getAsJsonArray("overrides").asList();
        for (int frame = 0; frame < forest().animation().frames(); frame++) {
            int number = JutsuModelData.frameModelOf(JutsuModelData.worldModelOf("great_forest"), frame);
            String name = overrides.stream().map(JsonElement::getAsJsonObject)
                    .filter(o -> o.getAsJsonObject("predicate").get("custom_model_data").getAsInt() == number)
                    .map(o -> o.get("model").getAsString()).findFirst().orElseThrow();
            for (JsonElement element : read("/assets/dojutsu/models/" + name.substring("dojutsu:".length()) + ".json").getAsJsonArray("elements")) {
                for (String corner : List.of("from", "to")) {
                    for (JsonElement value : element.getAsJsonObject().getAsJsonArray(corner)) {
                        assertTrue(value.getAsDouble() >= -16.0D && value.getAsDouble() <= 32.0D, name);
                    }
                }
            }
        }
    }
}
