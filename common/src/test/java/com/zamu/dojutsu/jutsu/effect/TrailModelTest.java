package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Lo que brota en el rastro de un proyectil (F11/DJT-409). */
class TrailModelTest {

    private static final TrailModel SPIKES = TrailModel.parse(json(
            "{\"trailModel\": {\"frames\": 3, \"variants\": 2, \"breakFrames\": 3, \"nearSize\": 0.5, \"fullAt\": 3.5}}")).orElseThrow();

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void isOptional() {
        assertTrue(TrailModel.parse(json("{\"trailBlock\": \"minecraft:dirt\"}")).isEmpty());
        assertEquals(new TrailModel(1.0F, 1, 1, 0, 1.0F, 1.0F, 0), TrailModel.parse(json("{\"trailModel\": {}}")).orElseThrow());
    }

    /** Al modelo le falto la escala y los picos salian a menos de la mitad (DJT-409). */
    @Test
    void frozenWasteStandsTwoBlocksTall() throws Exception {
        JsonObject params = read("/data/dojutsu/jutsu/ice/frozen_waste.json").getAsJsonObject("effectParams");
        float lowest = Float.MAX_VALUE;
        float highest = -Float.MAX_VALUE;
        for (JsonElement cube : read("/assets/dojutsu/models/item/jutsu_3d/frozen_waste.json").getAsJsonArray("elements")) {
            lowest = Math.min(lowest, cube.getAsJsonObject().getAsJsonArray("from").get(1).getAsFloat());
            highest = Math.max(highest, cube.getAsJsonObject().getAsJsonArray("to").get(1).getAsFloat());
        }
        assertEquals(2.0F, TrailModel.parse(params).orElseThrow().scale() * (highest - lowest) / 16.0F, 0.3F);
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = TrailModelTest.class.getResourceAsStream(path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void growsWithTheDistanceToTheCaster() {
        assertEquals(0.5F, SPIKES.size(1.0D, 2, true), 1.0E-4F);
        assertEquals(0.75F, SPIKES.size(2.25D, 2, true), 1.0E-4F);
        assertEquals(1.0F, SPIKES.size(9.0D, 2, true), 1.0E-4F);
    }

    @Test
    void fitsUnderALowCeilingAndOnANarrowEdge() {
        assertEquals(0.5F, SPIKES.size(9.0D, 1, true), 1.0E-4F);
        assertTrue(SPIKES.size(9.0D, 2, false) < 0.6F);
    }

    @Test
    void alternatesItsVariants() {
        assertEquals(0, SPIKES.firstFrame(0));
        assertEquals(3, SPIKES.firstFrame(1));
        assertEquals(0, SPIKES.firstFrame(2));
    }

    @Test
    void facesWhereTheTrailGoes() {
        assertEquals(0.0F, (TrailModel.yaw(new Vec3(0, 0, 1), 0) + TrailModel.yaw(new Vec3(0, 0, 1), 1)) / 2.0F, 1.0E-3F);
        assertEquals(-90.0F, (TrailModel.yaw(new Vec3(1, 0, 0), 0) + TrailModel.yaw(new Vec3(1, 0, 0), 1)) / 2.0F, 1.0E-3F);
    }
}
