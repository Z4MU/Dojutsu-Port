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
    void losDemasSiguenConElEsqueleto() {
        for (String eye : new String[] {"mangekyo_sasuke", "mangekyo_madara", "rinne_sharingan", ""}) {
            assertEquals(SusanooGuardian.NONE, SusanooGuardian.of(eye, 6));
        }
    }
}
