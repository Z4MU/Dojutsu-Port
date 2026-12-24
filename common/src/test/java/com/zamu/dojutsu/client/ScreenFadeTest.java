package com.zamu.dojutsu.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Los efectos de pantalla entran y salen una sola vez y sin saltos (DJT-390). */
class ScreenFadeTest {

    /** Los tres por segundo de la guia de fotosensibilidad: aqui basta con que ningun tick cambie mucho. */
    private static final float MAX_STEP = 0.16F;

    /** Pasa los ticks y devuelve cuantas veces cambia de subir a bajar o al reves. */
    private static int turns(ScreenFade fade, int[] remaining) {
        int turns = 0;
        float last = fade.at(1.0F);
        int direction = 0;
        for (int left : remaining) {
            fade.tick(left);
            float now = fade.at(1.0F);
            assertTrue(Math.abs(now - last) <= MAX_STEP, "salto de " + (now - last));
            int sign = (int) Math.signum(now - last);
            if (sign != 0 && direction != 0 && sign != direction) {
                turns++;
            }
            direction = sign != 0 ? sign : direction;
            last = now;
        }
        return turns;
    }

    private static int[] countdown(int from, int extra) {
        int[] ticks = new int[from + extra];
        for (int i = 0; i < ticks.length; i++) {
            ticks[i] = Math.max(0, from - i);
        }
        return ticks;
    }

    @Test
    void entraYSaleUnaVezYAcabaConElEstado() {
        ScreenFade fade = new ScreenFade();
        assertEquals(1, turns(fade, countdown(100, 0)));
        assertEquals(0.0F, fade.at(1.0F));
        fade.tick(0);
        assertTrue(fade.isIdle());
    }

    @Test
    void unSegundoGolpeNoLoReinicia() {
        ScreenFade fade = new ScreenFade();
        int[] ticks = new int[150];
        for (int i = 0; i < 150; i++) {
            ticks[i] = i < 50 ? 100 - i : 150 - i; // a los 50 ticks vuelve a caer
        }
        assertEquals(1, turns(fade, ticks));
    }

    @Test
    void siSeCortaTambienSalePocoAPoco() {
        ScreenFade fade = new ScreenFade();
        int[] ticks = new int[60];
        for (int i = 0; i < 30; i++) {
            ticks[i] = 100 - i; // desde el 30, ya no hay estado
        }
        assertEquals(1, turns(fade, ticks));
        assertTrue(fade.isIdle());
    }
}
