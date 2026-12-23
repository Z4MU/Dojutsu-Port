package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** Las dos prisiones que encierran de verdad (F11/DJT-306), con las medidas del datapack. */
class PrisonEffectTest {

    private static final BlockPos FLOOR = new BlockPos(10, 64, -3);

    @Test
    void laDeTierraEsUnaCajaDeGranitoQueNoSeQuitaSola() throws IOException {
        PrisonEffect.Params params = params("earth/earth_prison");
        assertEquals("minecraft:granite", params.shell());
        assertEquals(0, params.durationTicks());
        assertEquals(18, params.closeTicks()); // DJT-274: antes de que se retire el modelo (20)
        assertEquals(3 * 4 * 3 - 2, walls(params).size()); // fill ~1 ~ ~1 ~-1 ~3 ~-1 granite hollow
        assertEquals(List.of(FLOOR.above(1), FLOOR.above(2)), inside(params));
    }

    @Test
    void laDeAguaEncierraUnCuboDeAguaVeinticincoSegundos() throws IOException {
        PrisonEffect.Params params = params("water/water_prison");
        assertEquals("minecraft:barrier", params.shell());
        assertEquals("minecraft:water", params.fill());
        assertEquals(500, params.durationTicks());
        assertEquals(20, params.closeTicks());
        assertEquals(5 * 5 * 5 - 27, walls(params).size()); // fill ~2 ~ ~2 ~-2 ~4 ~-2 barrier hollow
        assertEquals(27, inside(params).size()); // fill ~1 ~1 ~1 ~-1 ~3 ~-1 water
        assertTrue(inside(params).contains(FLOOR.offset(1, 3, -1)));
        assertFalse(inside(params).contains(FLOOR));
    }

    private static List<BlockPos> walls(PrisonEffect.Params params) {
        return PrisonEffect.cells(FLOOR, params.radius(), params.height(), true);
    }

    private static List<BlockPos> inside(PrisonEffect.Params params) {
        return PrisonEffect.cells(FLOOR, params.radius(), params.height(), false);
    }

    private static PrisonEffect.Params params(String path) throws IOException {
        try (InputStream in = PrisonEffectTest.class.getResourceAsStream("/data/dojutsu/jutsu/" + path + ".json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("prison", json.get("effect").getAsString());
            return PrisonEffect.Params.parse(json.getAsJsonObject("effectParams"));
        }
    }
}
