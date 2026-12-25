package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests del estilo de estela de los proyectiles (F11/DJT-241). */
class ProjectileTrailTest {

    @Test
    void seLeeDelJsonSinImportarMayusculas() {
        assertEquals(ProjectileTrail.FIRE, ProjectileTrail.byName("fire"));
        assertEquals(ProjectileTrail.FIRE, ProjectileTrail.byName(" FIRE "));
    }

    @Test
    void elFuegoDeDragonSeLeeYCuentaComoFuego() {
        // DJT-250
        assertEquals(ProjectileTrail.DRAGON_FIRE, ProjectileTrail.byName("dragon_fire"));
        assertTrue(ProjectileTrail.FIRE.isFire());
        assertTrue(ProjectileTrail.DRAGON_FIRE.isFire());
        assertFalse(ProjectileTrail.NONE.isFire());
        assertFalse(ProjectileTrail.EARTH.isFire()); // ni crepita ni se apaga con "fsss"
    }

    @Test
    void elAguaSeLeeYNoCuentaComoFuego() {
        // DJT-280: ni crepita en vuelo ni se apaga con "fsss"
        assertEquals(ProjectileTrail.WATER, ProjectileTrail.byName("water"));
        assertFalse(ProjectileTrail.WATER.isFire());
    }

    @Test
    void losIdsDeRedYaPublicadosNoCambian() {
        // el ordinal viaja como byte: un estilo nuevo va al final o cambia lo que significan los ya sincronizados
        assertEquals(0, ProjectileTrail.NONE.id());
        assertEquals(1, ProjectileTrail.FIRE.id());
        assertEquals(2, ProjectileTrail.DRAGON_FIRE.id());
        assertEquals(3, ProjectileTrail.EARTH.id());
    }

    @Test
    void laDeVientoVaDetrasDeLasDeTierraYAgua() {
        assertEquals(3, ProjectileTrail.EARTH.id());
        assertEquals(4, ProjectileTrail.WATER.id());
        assertEquals(5, ProjectileTrail.WIND.id());
        assertEquals(6, ProjectileTrail.SNOW.id());
        assertEquals(ProjectileTrail.SNOW, ProjectileTrail.byName("snow"));
    }

    @Test
    void unNombreDesconocidoOVacioEsSinEstela() {
        // un JSON con una estela que aun no existe no debe romper la carga del jutsu
        assertEquals(ProjectileTrail.NONE, ProjectileTrail.byName("lightning_que_no_existe"));
        assertEquals(ProjectileTrail.NONE, ProjectileTrail.byName(""));
        assertEquals(ProjectileTrail.NONE, ProjectileTrail.byName(null));
    }

    @Test
    void elByteDeRedVaYVuelve() {
        for (ProjectileTrail trail : ProjectileTrail.values()) {
            assertEquals(trail, ProjectileTrail.fromId(trail.id()));
        }
    }

    @Test
    void unByteFueraDeRangoEsSinEstela() {
        // un servidor con mas estilos que el cliente
        assertEquals(ProjectileTrail.NONE, ProjectileTrail.fromId((byte) 99));
        assertEquals(ProjectileTrail.NONE, ProjectileTrail.fromId((byte) -1));
    }

    @Test
    void elCrepitarDeVueloEmpiezaConLaEstelaYSeRepite() {
        // F11/DJT-242: no suena pegado a la cara de quien lanza, y luego cada FLIGHT_SOUND_INTERVAL_TICKS
        assertEquals(false, ProjectileTrail.flightSoundDue(0));
        assertEquals(false, ProjectileTrail.flightSoundDue(1));
        assertEquals(true, ProjectileTrail.flightSoundDue(ProjectileTrail.FLIGHT_SOUND_FIRST_TICK));
        assertEquals(false, ProjectileTrail.flightSoundDue(ProjectileTrail.FLIGHT_SOUND_FIRST_TICK + 1));
        assertEquals(true, ProjectileTrail.flightSoundDue(
                ProjectileTrail.FLIGHT_SOUND_FIRST_TICK + ProjectileTrail.FLIGHT_SOUND_INTERVAL_TICKS));
    }

    @Test
    void enCincoSegundosDeVueloSuenaUnPunadoDeVeces() {
        // ni silencio ni un enjambre de voces: 100 ticks de vida dan 10 crepitares
        int count = 0;
        for (int tick = 0; tick < 100; tick++) {
            if (ProjectileTrail.flightSoundDue(tick)) {
                count++;
            }
        }
        assertEquals(10, count);
    }
}
