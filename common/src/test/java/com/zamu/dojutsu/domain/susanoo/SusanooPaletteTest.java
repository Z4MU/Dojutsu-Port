package com.zamu.dojutsu.domain.susanoo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Tests del color del Susanoo por personaje (DJT-356). */
class SusanooPaletteTest {

    @Test
    void cadaPersonajeTieneSuColor() {
        assertEquals(8, Stream.of("itachi", "sasuke", "madara", "indra", "shisui", "obito", "fugaku", "shin")
                .map(name -> SusanooPalette.rgb("mangekyo_" + name)).distinct().count());
    }

    @Test
    void itachiEsRojoAnaranjadoYConElBordeClaro() {
        int rgb = SusanooPalette.rgb("mangekyo_itachi");
        assertEquals(0xFF5A1E, rgb);
        assertTrue(SusanooPalette.isVivid(rgb));
        assertFalse(SusanooPalette.isVivid(SusanooPalette.rgb("mangekyo_obito"))); // aun no tiene modelo
        assertEquals(SusanooPalette.mix(rgb, 0xFFFFFF, 0.55F), SusanooPalette.rim("mangekyo_itachi"));
    }

    @Test
    void sinPersonajeConocidoCaeEnElDeSasuke() {
        assertEquals(SusanooPalette.rgb("mangekyo_sasuke"), SusanooPalette.rgb("rinne_sharingan"));
    }
}
