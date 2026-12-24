package com.zamu.dojutsu.domain.eye;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlameFitTest {

    @Test
    void unJugadorLaLlevaASuTamano() {
        assertEquals(new FlameFit(1.0F, 1.0F, 1.0F), FlameFit.of(0.6F, 1.8F));
    }

    @Test
    void unaVacaLaLlevaALoLargo() {
        FlameFit cow = FlameFit.of(0.9F, 1.4F);
        assertTrue(cow.front() > cow.side() * 1.5F);
        assertTrue(cow.up() < 1.0F);
    }

    @Test
    void ningunaSeSaleDeMedida() {
        FlameFit dragon = FlameFit.of(16.0F, 8.0F);
        assertEquals(8.0F, dragon.side());
        assertEquals(8.0F, dragon.front());
        assertTrue(dragon.up() * 1.8F < 5.0F, "a la altura del cuerpo, no sobre el lomo");
        assertEquals(0.2F, FlameFit.of(0.05F, 0.05F).up());
    }
}
