package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** El crater del Shinra Tensei grande (DJT-503). */
class CraterShapeTest {

    @Test
    void esAnchoYPocoHondo() {
        assertEquals(3, CraterShape.depth(0, 0));
        assertEquals(1, CraterShape.depth(9, 0));
        assertEquals(0, CraterShape.depth(10, 0));
        assertEquals(1, CraterShape.depth(7, 0));
    }

    @Test
    void elBordeTieneOchoPuntas() {
        int changes = 0;
        boolean before = raised(359);
        for (int degree = 0; degree < 360; degree++) {
            boolean now = raised(degree);
            changes += now && !before ? 1 : 0;
            before = now;
        }
        assertEquals(8, changes);
    }

    private static boolean raised(int degree) {
        for (double r = 6.0D; r < 12.0D; r += 0.25D) {
            if (CraterShape.rim((int) Math.rint(Math.cos(Math.toRadians(degree)) * r), (int) Math.rint(Math.sin(Math.toRadians(degree)) * r)) > 0) {
                return true;
            }
        }
        return false;
    }

    @Test
    void cadaPuntaTieneAlLadoAlgoCavado() {
        for (int dx = -CraterShape.REACH; dx <= CraterShape.REACH; dx++) {
            for (int dz = -CraterShape.REACH; dz <= CraterShape.REACH; dz++) {
                if (CraterShape.rim(dx, dz) > 0) {
                    int[] inward = CraterShape.inward(dx, dz);
                    assertTrue(CraterShape.depth(inward[0], inward[1]) > 0);
                    assertTrue(Math.hypot(dx - inward[0], dz - inward[1]) < 3.0D, dx + " " + dz);
                }
            }
        }
    }

    @Test
    void nadaSeCavaYSeLevantaALaVezNiSeSaleDelAlcance() {
        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                int depth = CraterShape.depth(dx, dz);
                int rim = CraterShape.rim(dx, dz);
                assertTrue(depth == 0 || rim == 0);
                assertTrue(depth + rim == 0 || Math.max(Math.abs(dx), Math.abs(dz)) <= CraterShape.REACH);
                assertEquals(depth, CraterShape.depth(-dx, dz));
            }
        }
    }
}
