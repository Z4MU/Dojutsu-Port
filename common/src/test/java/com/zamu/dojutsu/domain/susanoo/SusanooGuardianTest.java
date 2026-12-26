package com.zamu.dojutsu.domain.susanoo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Quien tiene guardian y desde cuando (DJT-529). */
class SusanooGuardianTest {

    @Test
    void elDeItachiSaleDesdeElNivelTres() {
        for (int stage = 1; stage <= 6; stage++) {
            SusanooGuardian expected = stage < 3 ? SusanooGuardian.NONE : stage == 3 ? SusanooGuardian.ITACHI : SusanooGuardian.ITACHI_ARMOUR;
            assertEquals(expected, SusanooGuardian.of("mangekyo_itachi", stage));
        }
    }

    @Test
    void elDeSasukeSaleDesdeElNivelTresYTambienSiNoConstaElDueno() {
        for (int stage = 1; stage <= 6; stage++) {
            for (String eye : new String[] {"mangekyo_sasuke", "rinne_sharingan", ""}) {
                SusanooGuardian expected = stage < 3 ? SusanooGuardian.NONE : stage == 3 ? SusanooGuardian.SASUKE : SusanooGuardian.SASUKE_ARMOUR;
                assertEquals(expected, SusanooGuardian.of(eye, stage));
            }
        }
    }

    @Test
    void elDeMadaraSaleDesdeElNivelTres() {
        for (int stage = 1; stage <= 6; stage++) {
            SusanooGuardian expected = stage < 3 ? SusanooGuardian.NONE : stage == 3 ? SusanooGuardian.MADARA : SusanooGuardian.MADARA_ARMOUR;
            assertEquals(expected, SusanooGuardian.of("mangekyo_madara", stage));
        }
    }

    @Test
    void elDeShisuiSaleDesdeElNivelTresYSigueHastaQueTengaOtro() {
        for (int stage = 1; stage <= 6; stage++) {
            assertEquals(stage < 3 ? SusanooGuardian.NONE : SusanooGuardian.SHISUI, SusanooGuardian.of("mangekyo_shisui", stage));
        }
    }

    @Test
    void soloSeAclaranPorDetrasLosQueTapanLoDeDelante() {
        for (SusanooGuardian guardian : SusanooGuardian.values()) {
            assertEquals(guardian == SusanooGuardian.MADARA_ARMOUR || guardian == SusanooGuardian.SHISUI, guardian.isClearFromBehind(), guardian.name());
        }
    }

    @Test
    void losDemasSiguenConElEsqueleto() {
        for (String eye : new String[] {"mangekyo_indra", "mangekyo_obito", "mangekyo_fugaku", "mangekyo_shin"}) {
            assertEquals(SusanooGuardian.NONE, SusanooGuardian.of(eye, 6));
        }
    }
}
