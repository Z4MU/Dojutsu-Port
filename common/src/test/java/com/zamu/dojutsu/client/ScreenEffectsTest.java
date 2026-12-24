package com.zamu.dojutsu.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** La opcion de los efectos de pantalla (DJT-388). */
class ScreenEffectsTest {

    @Test
    void laOpcionSeLeeConTolerancia() {
        assertEquals(ScreenEffects.OFF, ScreenEffects.parse(" off "));
        assertEquals(ScreenEffects.REDUCED, ScreenEffects.parse("Reduced"));
        assertEquals(ScreenEffects.FULL, ScreenEffects.parse(null));
        assertEquals(ScreenEffects.FULL, ScreenEffects.parse("mucho"));
        assertEquals(0.0F, ScreenEffects.OFF.strength());
    }
}
