package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Cuando se forma, sube de etapa y se consume el Susanoo (DJT-525). */
class SusanooLookTest {

    @Test
    void elEsqueletoSaleUnaSolaVezAlLlegarALaEtapaDos() {
        SusanooLook ribs = SusanooLook.starting(1, 2, 1, 100L);
        assertEquals(0.0F, ribs.skeleton(500L, 0.0F));
        SusanooLook skeleton = ribs.at(1, 2, 2, 200L);
        assertEquals(0.5F, skeleton.skeleton(210L, 0.0F));
        assertEquals(1.0F, skeleton.at(1, 2, 3, 300L).skeleton(300L, 0.0F)); // subir mas no lo repite
        assertEquals(skeleton, skeleton.at(1, 2, 2, 250L)); // sin cambios no hay aviso de red
    }

    @Test
    void seApagaEnMedioSegundoTengaLaEtapaQueTenga() {
        for (int stage = 1; stage <= 6; stage++) {
            SusanooLook look = SusanooLook.starting(1, 2, stage, 0L);
            assertEquals(0.0F, look.gone(1000L, 0.0F));
            assertEquals(0.5F, look.endingAt(100L).gone(105L, 0.0F));
            assertEquals(1.0F, look.endingAt(100L).gone(110L, 0.0F));
        }
    }
}
