package com.zamu.dojutsu.domain.susanoo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Tests del color del Susanoo por personaje (DJT-356). */
class SusanooPaletteTest {

    @Test
    void cadaPersonajeTieneSuColor() {
        assertEquals(8, Stream.of("itachi", "sasuke", "madara", "indra", "shisui", "obito", "fugaku", "shin")
                .map(name -> SusanooPalette.rgb("mangekyo_" + name, 1)).distinct().count());
    }

    @Test
    void soloElDeItachiCambiaConLaEtapa() {
        int red = SusanooPalette.rgb("mangekyo_itachi", 1);
        int orange = SusanooPalette.rgb("mangekyo_itachi", 4);
        assertNotEquals(red, orange);
        assertEquals(red, SusanooPalette.rgb("mangekyo_itachi", 3));
        assertEquals(orange, SusanooPalette.rgb("mangekyo_itachi", 6));
        assertEquals(SusanooPalette.rgb("mangekyo_madara", 1), SusanooPalette.rgb("mangekyo_madara", 6));
    }

    @Test
    void sinPersonajeConocidoCaeEnElDeSasuke() {
        assertEquals(SusanooPalette.rgb("mangekyo_sasuke", 1), SusanooPalette.rgb("rinne_sharingan", 1));
    }
}
