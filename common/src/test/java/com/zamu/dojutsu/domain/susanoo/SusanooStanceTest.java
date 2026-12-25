package com.zamu.dojutsu.domain.susanoo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** La postura del Susanoo segun el sitio (DJT-526). */
class SusanooStanceTest {

    private static final SusanooStance FREE = new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    private static final SusanooStance ALL = new SusanooStance(1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);

    @Test
    void encogeLoJustoParaCaberYNuncaMasDelSesentaPorCiento() {
        assertEquals(1.0F, size(5.0F));
        assertEquals(3.0F, size(3.0F) * SusanooReveal.SKELETON_TOP, 0.001F);
        assertEquals(SusanooStance.SMALLEST, size(2.0F), 0.001F);
    }

    @Test
    void enUnPasilloDeUnoCierraLosBrazosYAlAireLibreNo() {
        for (SusanooGuardian guardian : SusanooGuardian.values()) {
            assertEquals(1.0F, guardian.closedBy(0.5F));
            assertEquals(0.0F, guardian.closedBy(Float.MAX_VALUE));
        }
    }

    @Test
    void nadaCambiaDeGolpeYTodoAcabaLlegando() {
        for (SusanooStance goal : new SusanooStance[] {ALL, FREE}) {
            SusanooStance now = goal == ALL ? FREE : ALL;
            for (int tick = 0; tick < 60; tick++) {
                SusanooStance next = now.toward(goal);
                assertTrue(Math.abs(next.crossed() - now.crossed()) <= 0.26F);
                assertTrue(Math.abs(next.size() - now.size()) <= 0.11F);
                now = next;
            }
            assertEquals(goal, now);
        }
    }

    @Test
    void cadaBrazoSeRecogePorSuLado() {
        SusanooStance wallAtLeft = new SusanooStance(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F);
        assertEquals(SusanooArm.of(FREE, false), SusanooArm.of(wallAtLeft, false));
        assertTrue(SusanooArm.of(wallAtLeft, true).out() < SusanooArm.of(FREE, true).out());
        assertEquals(SusanooLimb.of(FREE, false), SusanooLimb.of(wallAtLeft, false));
        assertTrue(SusanooLimb.of(wallAtLeft, true).out() < SusanooLimb.of(FREE, true).out());
    }

    private static float size(float ceiling) {
        return new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, SusanooStance.shrunkBy(ceiling, SusanooReveal.SKELETON_TOP), 0.0F).size();
    }
}
