package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** La onda de Vacuum Wave (DJT-342). */
class WaveGrowthTest {

    private static final WaveGrowth WAVE = new WaveGrowth(0.1F, 9);

    @Test
    void creceHastaElBordeYAhiSeQueda() {
        assertEquals(0.1F, WAVE.sizeAt(0.0F), 1.0E-5F);
        assertEquals(0.5F, WAVE.sizeAt(4.0F), 1.0E-5F);
        assertEquals(1.0F, WAVE.sizeAt(9.0F), 1.0E-5F);
        assertEquals(1.0F, WAVE.sizeAt(30.0F), 1.0E-5F);
    }

    @Test
    void golpeaCuandoElFiloLlega() {
        assertEquals(0, WAVE.ticksToReach(0.05D));
        assertEquals(4, WAVE.ticksToReach(0.5D));
        assertEquals(9, WAVE.ticksToReach(1.0D));
        assertEquals(9, WAVE.ticksToReach(1.6D));
        for (double part = 0.0D; part <= 1.0D; part += 0.07D) {
            assertTrue(WAVE.sizeAt(WAVE.ticksToReach(part)) >= part - 1.0E-3D, "aun no ha llegado a " + part);
        }
    }

    @Test
    void seLeeDelJson() {
        assertTrue(WaveGrowth.parse(JsonParser.parseString("{}").getAsJsonObject()).isEmpty());
        assertEquals(new WaveGrowth(0.2F, 12), WaveGrowth.parse(JsonParser.parseString(
                "{\"vfxWave\": {\"from\": 0.2, \"ticks\": 12}}").getAsJsonObject()).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new WaveGrowth(1.0F, 9));
        assertThrows(IllegalArgumentException.class, () -> new WaveGrowth(0.1F, 0));
    }
}
