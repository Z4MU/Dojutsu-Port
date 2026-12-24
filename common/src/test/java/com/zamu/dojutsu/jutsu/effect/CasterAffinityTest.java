package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** El alcance segun la afinidad (DJT-331): los tramos de {@code internal/wind_check}, entre cuatro (DJT-334). */
class CasterAffinityTest {

    @Test
    void losTramosSonLosDelDatapack() {
        assertEquals(20, CasterAffinity.scaledTicks(100, 0));
        assertEquals(20, CasterAffinity.scaledTicks(100, 99));
        assertEquals(40, CasterAffinity.scaledTicks(100, 100));
        assertEquals(60, CasterAffinity.scaledTicks(100, 200));
        assertEquals(80, CasterAffinity.scaledTicks(100, 300));
        assertEquals(100, CasterAffinity.scaledTicks(100, 400));
        assertEquals(100, CasterAffinity.scaledTicks(100, 500));
    }
}
