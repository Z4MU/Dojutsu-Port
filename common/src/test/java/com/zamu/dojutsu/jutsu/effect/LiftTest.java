package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** El impulso que para bajo los techos (DJT-341). */
class LiftTest {

    @Test
    void alAireLibreSubeTodo() {
        assertEquals(10.0D, Lift.clearance(10.0D, up -> true));
        assertEquals(0.6D, Lift.clearance(0.6D, up -> true));
    }

    @Test
    void paraBajoElTechoAunqueEncimaHayaSitio() {
        assertEquals(3.0D, Lift.clearance(10.0D, up -> up <= 3.0D || up >= 7.0D));
    }

    @Test
    void sinSitioNoSube() {
        assertEquals(0.0D, Lift.clearance(10.0D, up -> false));
        assertEquals(0.0D, Lift.clearance(0.0D, up -> true));
    }
}
