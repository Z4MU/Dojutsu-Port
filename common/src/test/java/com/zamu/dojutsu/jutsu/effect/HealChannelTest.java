package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** El ritmo de la cura seguida (DJT-421). */
class HealChannelTest {

    @Test
    void curaCadaMedioSegundoMientrasSeMira() {
        assertEquals(HealChannel.Step.WAIT, HealChannel.step(9, 0, 10));
        assertEquals(HealChannel.Step.PULSE, HealChannel.step(10, 0, 10));
        assertEquals(HealChannel.Step.WAIT, HealChannel.step(11, 0, 10));
        assertEquals(HealChannel.Step.PULSE, HealChannel.step(20, 0, 10));
    }

    @Test
    void apartarLaVistaUnMomentoNoCuraNiLaCorta() {
        assertEquals(HealChannel.Step.WAIT, HealChannel.step(10, 1, 10));
        assertEquals(HealChannel.Step.WAIT, HealChannel.step(15, HealChannel.GRACE_TICKS - 1, 10));
    }

    @Test
    void medioSegundoSinMirarANadieLaCorta() {
        assertEquals(HealChannel.Step.STOP, HealChannel.step(20, HealChannel.GRACE_TICKS, 10));
    }
}
