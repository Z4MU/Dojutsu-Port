package com.zamu.dojutsu.domain.susanoo;


import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Como se forma y se consume el Susanoo, y lo que deja ver en primera persona (DJT-524). */
class SusanooRevealTest {

    @Test
    void seFormaDeAbajoArribaYSeConsumeDeAbajoArriba() {
        for (float top : new float[] {SusanooReveal.RIBS_TOP, SusanooReveal.SKELETON_TOP}) {
            float none = SusanooReveal.front(0.0F, top);
            float half = SusanooReveal.front(0.5F, top);
            float all = SusanooReveal.front(1.0F, top);
            assertEquals(1.0F, SusanooReveal.shown(0.4F, half, none));
            assertEquals(0.0F, SusanooReveal.shown(top - 0.2F, half, none));
            assertEquals(0.0F, SusanooReveal.shown(0.4F, all, half));
            assertEquals(1.0F, SusanooReveal.shown(top - 0.2F, all, half));
            for (float height = 0.0F; height <= top; height += 0.1F) {
                assertEquals(0.0F, SusanooReveal.shown(height, none, none));
                assertEquals(1.0F, SusanooReveal.shown(height, all, none));
                assertEquals(0.0F, SusanooReveal.shown(height, all, all));
                assertEquals(0.0F, SusanooReveal.glow(height, all, none));
            }
        }
    }

    @Test
    void laMiraQuedaLibreYAbajoSeNotaMenos() {
        for (float degrees = 0.0F; degrees <= 27.0F; degrees++) {
            assertEquals(0.0F, SusanooReveal.own(degrees, 0.0F));
        }
        assertTrue(SusanooReveal.own(80.0F, 0.0F) < 0.55F);
        assertTrue(SusanooReveal.own(50.0F, 30.0F) < SusanooReveal.own(50.0F, 0.0F) / 6.0F);
    }

    @Test
    void elBordeEsClaroUOscuroSegunElPersonaje() {
        for (String name : new String[] {"itachi", "madara", "shisui", "obito"}) {
            assertTrue(light(SusanooPalette.rim("mangekyo_" + name, 1)) > light(SusanooPalette.rgb("mangekyo_" + name, 1)), name);
        }
        for (String name : new String[] {"sasuke", "indra", "fugaku", "shin"}) {
            assertTrue(light(SusanooPalette.rim("mangekyo_" + name, 1)) < light(SusanooPalette.rgb("mangekyo_" + name, 1)), name);
        }
    }

    private static int light(int rgb) {
        return (rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF);
    }
}
