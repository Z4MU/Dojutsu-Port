package com.zamu.dojutsu.domain.susanoo;


import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Por donde va el Susanoo al formarse y consumirse, y el color de su borde (DJT-524). */
class SusanooRevealTest {

    @Test
    void elBordeSubeYAcabaPorEncimaDeTodo() {
        for (float top : new float[] {SusanooReveal.RIBS_TOP, SusanooReveal.SKELETON_TOP, SusanooGuardian.ITACHI.top(), SusanooGuardian.ITACHI_ARMOUR.top()}) {
            assertTrue(SusanooReveal.front(0.0F, top) < 0.0F);
            assertEquals((top + SusanooReveal.SOFT) / 2.0F, SusanooReveal.front(0.5F, top), 0.001F);
            assertTrue(SusanooReveal.front(0.99F, top) > top);
            assertTrue(SusanooReveal.front(1.0F, top) > 100.0F);
        }
    }

    @Test
    void elBordeEsClaroUOscuroSegunElPersonaje() {
        for (String name : new String[] {"itachi", "madara", "shisui", "obito"}) {
            assertTrue(light(SusanooPalette.rim("mangekyo_" + name)) > light(SusanooPalette.rgb("mangekyo_" + name)), name);
        }
        for (String name : new String[] {"sasuke", "indra", "fugaku", "shin"}) {
            assertTrue(light(SusanooPalette.rim("mangekyo_" + name)) < light(SusanooPalette.rgb("mangekyo_" + name)), name);
        }
    }

    private static int light(int rgb) {
        return (rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF);
    }
}
