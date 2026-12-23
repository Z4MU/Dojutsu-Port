package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** El crecimiento en vuelo (F11/DJT-302). */
class ProjectileGrowthTest {

    @Test
    void naceASuTamanoYAcabaEnElPedido() {
        ProjectileGrowth twice = new ProjectileGrowth(2.0F, 20);
        assertEquals(1.0F, twice.at(0));
        assertEquals(1.0F, twice.at(ProjectileGrowth.START_TICKS)); // no crece junto a la cara de quien lanza
        assertEquals(1.5F, twice.at(ProjectileGrowth.START_TICKS + 10), 1.0e-5F);
        assertEquals(2.0F, twice.at(ProjectileGrowth.START_TICKS + 20));
        assertEquals(2.0F, twice.at(500));
    }

    @Test
    void sinDeclararloNoCrece() {
        assertEquals(1.0F, ProjectileGrowth.NONE.at(100));
    }

    @Test
    void unValorAbsurdoNoCargaElJutsu() {
        assertThrows(IllegalArgumentException.class, () -> new ProjectileGrowth(0.5F, 20));
        assertThrows(IllegalArgumentException.class, () -> new ProjectileGrowth(9, 20));
        assertThrows(IllegalArgumentException.class, () -> new ProjectileGrowth(2, 0));
        assertThrows(IllegalArgumentException.class, () -> new ProjectileGrowth(2, 20, -1));
    }

    @Test
    void puedeEmpezarACrecerAntes() {
        ProjectileGrowth early = new ProjectileGrowth(3.0F, 2, 2);
        assertEquals(1.0F, early.at(2));
        assertEquals(3.0F, early.at(4));
    }
}
