package com.zamu.dojutsu.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** DJT-393: los botones del pie se montaban y la lista bajaba hasta debajo de ellos. */
class MenuLayoutTest {

    @Test
    void losTresBotonesNoSeMontanNiSeSalenEnNingunAncho() {
        for (int width = 100; width <= 4000; width++) {
            for (int wanted : new int[] {90, 100}) {
                int each = MenuLayout.threeWide(width, wanted);
                int left = MenuLayout.threeLeft(width, wanted, MenuLayout.LEFT);
                int center = MenuLayout.threeLeft(width, wanted, MenuLayout.CENTER);
                int right = MenuLayout.threeLeft(width, wanted, MenuLayout.RIGHT);
                assertTrue(left >= 0 && right + each <= width, "se sale con " + width);
                assertTrue(left + each < center && center + each < right, "se montan con " + width);
                assertTrue(Math.abs(center + each / 2 - width / 2) <= 1, "descentrado con " + width);
            }
        }
    }

    @Test
    void enElMinimoDeMinecraftCadaBotonConservaSuAncho() {
        assertEquals(100, MenuLayout.threeWide(320, 100));
    }

    @Test
    void laListaNuncaBajaDelPieMientrasQuepaUnaFila() {
        for (int bottom = 130; bottom < 1500; bottom++) {
            int rows = MenuLayout.rowsThatFit(100, bottom, 22);
            assertTrue(100 + rows * 22 <= bottom, "con " + bottom);
        }
    }

    @Test
    void elDesplazamientoNoSePasa() {
        assertEquals(0, MenuLayout.clampScroll(-1, 7, 4));
        assertEquals(3, MenuLayout.clampScroll(9, 7, 4));
        assertEquals(0, MenuLayout.clampScroll(2, 3, 4), "si cabe entera no se mueve");
    }
}
