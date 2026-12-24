package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;

/** El muro que sube por columnas (DJT-332), con los tamanos de {@code earth_wall/set_wall_1..3}. */
class RisingStructureTest {

    private static final RisingStructure WALL = RisingStructure.parse(JsonParser.parseString("""
            {"rise": {"modelScale": 2.75, "frameTicks": 2, "delays": [4, 6, 2, 0, 4, 2, 6], "tiers": [
              {"affinity": 0, "width": 3, "rows": [{"height": 5, "lastFrame": 5}]},
              {"affinity": 400, "width": 5, "rows": [{"height": 5, "lastFrame": 5}, {"height": 5, "lastFrame": 5}]},
              {"affinity": 800, "width": 7, "rows": [{"height": 5, "lastFrame": 5}, {"height": 8, "lastFrame": 9}]}
            ]}}""").getAsJsonObject()).orElseThrow();

    private static int blocks(int affinity) {
        return WALL.columns(WALL.tierFor(affinity)).stream().mapToInt(RisingStructure.Column::height).sum();
    }

    private static int lastBlockTick(int affinity) {
        return WALL.columns(WALL.tierFor(affinity)).stream().mapToInt(c -> c.delayTicks() + WALL.riseTicks(c)).max().orElse(0);
    }

    @Test
    void creceConLaAfinidad() {
        assertEquals(15, blocks(0));
        assertEquals(15, blocks(399));
        assertEquals(50, blocks(400));
        assertEquals(91, blocks(800));
        assertEquals(91, blocks(5000));
    }

    @Test
    void acabaCuandoDijoElBorrador() {
        assertEquals(14, lastBlockTick(0));
        assertEquals(16, lastBlockTick(400));
        assertEquals(26, lastBlockTick(800));
    }

    @Test
    void cadaColumnaEsperaLoSuyo() {
        List<RisingStructure.Column> near = WALL.columns(WALL.tierFor(800)).subList(0, 7);
        assertEquals(List.of(4, 6, 2, 0, 4, 2, 6), near.stream().map(RisingStructure.Column::delayTicks).toList());
    }

    @Test
    void sinRiseEsElMuroDeSiempre() {
        assertTrue(RisingStructure.parse(new JsonObject()).isEmpty());
    }
}
