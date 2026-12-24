package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** La bajada del Kirin (DJT-339). */
class DescentTest {

    @Test
    void esperaArribaYCaeAcelerando() {
        assertEquals(16.0F, Descent.heightLeft(0.0F, 16.0F, 12, 8));
        assertEquals(16.0F, Descent.heightLeft(12.0F, 16.0F, 12, 8));
        assertEquals(12.0F, Descent.heightLeft(16.0F, 16.0F, 12, 8));
        assertEquals(0.0F, Descent.heightLeft(20.0F, 16.0F, 12, 8));
        assertEquals(0.0F, Descent.heightLeft(35.0F, 16.0F, 12, 8));
    }

    @Test
    void loQueNoBajaSeQuedaEnSuSitio() {
        assertEquals(0.0F, Descent.heightLeft(0.0F, 0.0F, 0, 0));
    }
}
