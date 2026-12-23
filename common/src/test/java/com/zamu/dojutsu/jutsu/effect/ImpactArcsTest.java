package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Los arcos que salen por detras de quien recibe un Chidori (F11/DJT-305). */
class ImpactArcsTest {

    @Test
    void sinDeclararloNoHayArcos() {
        assertTrue(ImpactArcs.parse(new JsonObject()).isEmpty());
    }

    @Test
    void leeColoresYLimitaElTamano() {
        ImpactArcs arcs = ImpactArcs.parse(JsonParser.parseString(
                "{\"impactArcs\": {\"count\": 999, \"length\": 99, \"color\": \"#60A8F0\"}}").getAsJsonObject())
                .orElseThrow();
        assertEquals(new ImpactArcs(16, 4.0D, 0x60A8F0, 0x60A8F0), arcs);
    }

    @Test
    void elArcoSaleDelPuntoYLlegaMasOMenosASuLargoSinHuecos() {
        Vec3 ahead = new Vec3(0.0D, 0.0D, 1.0D);
        List<Vec3> points = ImpactArcs.path(Vec3.ZERO, ahead, 2.0D, RandomSource.create(7L));
        assertEquals(Vec3.ZERO, points.get(0));
        assertEquals(2.0D, points.get(points.size() - 1).z, 0.25D);
        for (int i = 1; i < points.size(); i++) {
            assertTrue(points.get(i).distanceTo(points.get(i - 1)) <= 0.121D);
        }
    }
}
