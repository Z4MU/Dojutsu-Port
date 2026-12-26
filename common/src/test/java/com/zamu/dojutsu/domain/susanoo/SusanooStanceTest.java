package com.zamu.dojutsu.domain.susanoo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** La postura del Susanoo segun el sitio (DJT-526). */
class SusanooStanceTest {

    private static final SusanooStance FREE = new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
    private static final SusanooStance ALL = new SusanooStance(1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);

    @Test
    void encogeLoJustoParaCaberYNuncaMasDelSesentaPorCiento() {
        assertEquals(1.0F, size(5.0F));
        assertEquals(3.0F, size(3.0F) * SusanooReveal.SKELETON_TOP, 0.001F);
        assertEquals(SusanooStance.SMALLEST, size(2.0F), 0.001F);
    }

    @Test
    void enUnPasilloDeUnoCierraLosBrazosYAlAireLibreNo() {
        for (SusanooGuardian guardian : SusanooGuardian.values()) {
            for (boolean isLeft : new boolean[] {true, false}) {
                assertEquals(1.0F, guardian.closedBy(0.5F, isLeft));
                assertEquals(0.0F, guardian.closedBy(Float.MAX_VALUE, isLeft));
            }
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
        SusanooStance wallAtLeft = new SusanooStance(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        assertEquals(SusanooArm.of(FREE, false), SusanooArm.of(wallAtLeft, false));
        assertTrue(SusanooArm.of(wallAtLeft, true).out() < SusanooArm.of(FREE, true).out());
        for (SusanooGuardian guardian : new SusanooGuardian[] {SusanooGuardian.ITACHI, SusanooGuardian.ITACHI_ARMOUR, SusanooGuardian.SASUKE_ARMOUR}) {
            assertEquals(SusanooLimb.of(guardian, FREE, false), SusanooLimb.of(guardian, wallAtLeft, false));
            assertTrue(SusanooLimb.of(guardian, wallAtLeft, true).out() < SusanooLimb.of(guardian, FREE, true).out());
        }
        assertEquals(0.0F, wallAtLeft.holding(SusanooGuardian.ITACHI_ARMOUR, true)); // solo se desvanece el arma de ese lado
        assertEquals(1.0F, wallAtLeft.holding(SusanooGuardian.ITACHI_ARMOUR, false));
    }

    private static float size(float ceiling) {
        return new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, SusanooStance.shrunkBy(ceiling, SusanooReveal.SKELETON_TOP), 0.0F, 0.0F).size();
    }

    @Test
    void bajoUnTechoSoloSobraLaEspadaYEntreParedesEncogeLaArmadura() {
        SusanooStance low = new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F);
        assertEquals(0.0F, low.holding(SusanooGuardian.ITACHI_ARMOUR, false));
        assertEquals(1.0F, low.holding(SusanooGuardian.ITACHI_ARMOUR, true));
        assertEquals(0.0F, low.holding(SusanooGuardian.SASUKE, true)); // la lleva en la otra mano
        assertEquals(1.0F, low.holding(SusanooGuardian.SASUKE, false));
        assertEquals(1.0F, SusanooGuardian.ITACHI_ARMOUR.squeezedBy(0.5F));
        assertEquals(0.0F, SusanooGuardian.ITACHI_ARMOUR.squeezedBy(Float.MAX_VALUE));
        assertEquals(0.0F, SusanooGuardian.NONE.squeezedBy(0.5F));
    }

    @Test
    void elArcoYElEscudoNuncaSeVenALaVez() {
        for (int part = 0; part <= 100; part++) {
            SusanooStance stance = new SusanooStance(part / 100.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
            assertEquals(0.0F, stance.bow() * stance.shield());
        }
        assertEquals(1.0F, FREE.bow());
        assertEquals(0.0F, FREE.shield());
        assertEquals(0.0F, ALL.bow());
        assertEquals(1.0F, ALL.shield());
    }

    @Test
    void elCambioEsCortoEnLosDosSentidos() {
        SusanooStance crouched = new SusanooStance(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        SusanooStance down = FREE;
        SusanooStance up = crouched;
        for (int tick = 0; tick < 10; tick++) {
            down = down.toward(crouched);
            up = up.toward(FREE);
        }
        assertEquals(1.0F, down.shield());
        assertTrue(up.bow() > 0.85F);
    }

    @Test
    void elArcoNecesitaMasSitioQueElOtroLado() {
        assertTrue(SusanooGuardian.SASUKE_ARMOUR.closedBy(4.5F, true) > 0.0F);
        assertEquals(0.0F, SusanooGuardian.SASUKE_ARMOUR.closedBy(4.5F, false));
    }

    @Test
    void conLasManosUnidasLosDosBrazosVanIgualYLoSueltoSeDesvanece() {
        SusanooGuardian joined = SusanooGuardian.MADARA_ARMOUR;
        for (SusanooStance stance : new SusanooStance[] {FREE, ALL, new SusanooStance(1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F)}) {
            assertEquals(SusanooLimb.of(joined, stance, true), SusanooLimb.of(joined, stance, false));
        }
        assertEquals(1.0F, FREE.floating(joined));
        assertEquals(0.0F, new SusanooStance(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F).floating(joined)); // pared a la izquierda
        assertEquals(0.0F, new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F).floating(joined)); // techo bajo
        assertEquals(1.0F, new SusanooStance(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F).floating(SusanooGuardian.MADARA));
    }
}
