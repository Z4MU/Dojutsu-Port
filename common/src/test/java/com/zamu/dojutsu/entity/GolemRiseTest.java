package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Como sale del suelo el golem de tierra (DJT-333). */
class GolemRiseTest {

    @Test
    void saleDesdeAbajoFrenandoYAcabaEnSuSitio() {
        assertEquals(45.0F / 16.0F, GolemRise.sunkBlocks(0));
        assertEquals(0.0F, GolemRise.sunkBlocks(GolemRise.TICKS));
        assertEquals(0.0F, GolemRise.sunkBlocks(GolemRise.TICKS + 5));
        float first = GolemRise.sunkBlocks(0) - GolemRise.sunkBlocks(5);
        float last = GolemRise.sunkBlocks(15) - GolemRise.sunkBlocks(20);
        assertTrue(first > last * 3);
    }
}
