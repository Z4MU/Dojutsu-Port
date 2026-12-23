package com.zamu.dojutsu.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests de la animacion de los modelos 3D en vuelo (F11/DJT-241). */
class ProjectileAnimationTest {

    private static final float EPS = 1.0e-4F;

    @Test
    void elGiroEmpiezaEnCeroYAvanzaConLaEdad() {
        assertEquals(0.0F, ProjectileAnimation.rollDegrees(0.0F), EPS);
        assertEquals(ProjectileAnimation.SPIN_DEGREES_PER_TICK, ProjectileAnimation.rollDegrees(1.0F), EPS);
    }

    @Test
    void elGiroSiempreQuedaEnUnaVuelta() {
        // un proyectil que vive mucho no debe acumular angulos enormes (perderian precision en float)
        for (float age = 0.0F; age < 2000.0F; age += 7.3F) {
            float roll = ProjectileAnimation.rollDegrees(age);
            assertTrue(roll >= 0.0F && roll < 360.0F, "giro fuera de [0, 360): " + roll);
        }
    }

    @Test
    void elGiroEsSuaveEntreFrames() {
        // la fraccion del frame cuenta: medio tick es medio paso, no un salto
        assertEquals(ProjectileAnimation.SPIN_DEGREES_PER_TICK / 2.0F, ProjectileAnimation.rollDegrees(0.5F), EPS);
    }

    @Test
    void elLatidoSeQuedaDentroDeSuAmplitud() {
        for (float age = 0.0F; age < 500.0F; age += 0.37F) {
            float scale = ProjectileAnimation.pulseScale(age);
            assertTrue(scale >= 1.0F - ProjectileAnimation.PULSE_AMPLITUDE - EPS
                    && scale <= 1.0F + ProjectileAnimation.PULSE_AMPLITUDE + EPS, "latido fuera de rango: " + scale);
        }
    }

    @Test
    void elLatidoArrancaATamanoReal() {
        // el primer frame visible no debe dar un salto de tamano
        assertEquals(1.0F, ProjectileAnimation.pulseScale(0.0F), EPS);
    }

    @Test
    void alSalirNoSeVeYLuegoLlegaATamanoReal() {
        assertEquals(0.0F, ProjectileAnimation.spawnScale(0.0F), EPS);
        assertEquals(0.0F, ProjectileAnimation.spawnScale(ProjectileAnimation.GROW_START_TICKS), EPS);
        assertEquals(1.0F, ProjectileAnimation.spawnScale(
                ProjectileAnimation.GROW_START_TICKS + ProjectileAnimation.GROW_TICKS), EPS);
        assertEquals(1.0F, ProjectileAnimation.spawnScale(500.0F), EPS);
    }

    @Test
    void creceSinEncogerNunca() {
        float previous = 0.0F;
        for (float age = 0.0F; age < 12.0F; age += 0.05F) {
            float scale = ProjectileAnimation.spawnScale(age);
            assertTrue(scale >= previous - EPS, "encoge a la edad " + age);
            previous = scale;
        }
    }

    @Test
    void laEstelaNuncaLlegaALaCamaraDeQuienLanza() {
        // El fallo del segundo video de prueba: la pantalla entera amarilla al lanzar. La estela de la Bala de fuego
        // se alarga 1.8 bloques por detras de la bola (18 px x 1.6 / 16); a 1 bloque por tick, la bola esta a
        // "edad" bloques de la camara. La cola debe quedarse siempre por delante, con margen.
        float tailBlocks = 1.8F;
        float speed = 1.0F;
        for (float age = 0.0F; age < 20.0F; age += 0.05F) {
            float tailEnd = age * speed - tailBlocks * ProjectileAnimation.spawnScale(age);
            assertTrue(tailEnd > 0.3F || ProjectileAnimation.spawnScale(age) == 0.0F,
                    "a la edad " + age + " la cola llega a " + tailEnd + " bloques de la camara");
        }
    }

    // ------------------------------------------------------------------
    // DJT-243
    // ------------------------------------------------------------------

    @Test
    void sinEstalloLaAparicionEsLaDeSiempre() {
        for (float age = 0.0F; age < 12.0F; age += 0.1F) {
            assertEquals(ProjectileAnimation.spawnScale(age), ProjectileAnimation.spawnScale(age, 0.0F), EPS);
        }
    }

    @Test
    void conEstallidoSubeAlPicoYVuelveATamanoReal() {
        float overshoot = 0.3F;
        float peak = ProjectileAnimation.GROW_START_TICKS + ProjectileAnimation.POP_RISE_TICKS;
        assertEquals(0.0F, ProjectileAnimation.spawnScale(ProjectileAnimation.GROW_START_TICKS, overshoot), EPS);
        assertEquals(1.3F, ProjectileAnimation.spawnScale(peak, overshoot), EPS);
        assertEquals(1.0F, ProjectileAnimation.spawnScale(peak + ProjectileAnimation.POP_SETTLE_TICKS, overshoot), EPS);
        assertEquals(1.0F, ProjectileAnimation.spawnScale(100.0F, overshoot), EPS);
        // el pico es el maximo: nunca pasa de 1 + overshoot
        for (float age = 0.0F; age < 12.0F; age += 0.05F) {
            assertTrue(ProjectileAnimation.spawnScale(age, overshoot) <= 1.3F + EPS);
        }
    }

    @Test
    void elEstallidoLlegaAntesQueElCrecimientoNormal() {
        // se lee como "revienta al salir de la mano" solo si es rapido
        assertTrue(ProjectileAnimation.POP_RISE_TICKS < ProjectileAnimation.GROW_TICKS);
    }

    @Test
    void elGiroYElLatidoUsanLosValoresDelJutsu() {
        assertEquals(14.0F, ProjectileAnimation.rollDegrees(1.0F, 14.0F), EPS);
        assertEquals(ProjectileAnimation.rollDegrees(3.0F), ProjectileAnimation.rollDegrees(3.0F,
                ProjectileAnimation.SPIN_DEGREES_PER_TICK), EPS);
        assertEquals(1.0F, ProjectileAnimation.pulseScale(5.0F, 0.0F, 1.0F), EPS); // sin latido, tamano fijo
    }

    @Test
    void losFotogramasSeAlternanCadaTantosTicks() {
        // 3 fotogramas de 2 ticks: 0 0 1 1 2 2 0 0 ...
        int[] expected = {0, 0, 1, 1, 2, 2, 0, 0, 1};
        for (int age = 0; age < expected.length; age++) {
            assertEquals(expected[age], ProjectileAnimation.frameIndex(age, 3, 2), "edad " + age);
        }
    }

    @Test
    void unSoloFotogramaEsSiempreElCero() {
        for (int age = 0; age < 50; age++) {
            assertEquals(0, ProjectileAnimation.frameIndex(age, 1, 2));
        }
    }

    @Test
    void unModeloPuestoSeFormaYSeDeshace() {
        // DJT-303: 20 ticks de vida
        assertEquals(0.0F, ProjectileAnimation.placedScale(0.0F, 20, 0.0F), EPS);
        assertTrue(ProjectileAnimation.placedScale(1.0F, 20, 0.0F) > 0.0F); // desde el primer tick
        assertEquals(1.0F, ProjectileAnimation.placedScale(10.0F, 20, 0.0F), EPS);
        assertTrue(ProjectileAnimation.placedScale(18.0F, 20, 0.0F) < 1.0F);
        assertEquals(0.0F, ProjectileAnimation.placedScale(20.0F, 20, 0.0F), EPS);
    }

    @Test
    void unaPrisionSeFormaSeQuedaYSeDeshaceAlReves() {
        int[] expected = {0, 0, 1, 1, 2, 2, 3, 3, 2, 2, 3, 3, 2, 2, 1, 1, 0, 0}; // 2 de aparicion y 2 que se repiten
        for (int age = 0; age < 18; age++) {
            int frame = ProjectileAnimation.placedFrameIndex(age, 18, 4, 2, 2);
            assertEquals(expected[age], frame, "edad " + age);
        }
        assertEquals(0, ProjectileAnimation.placedFrameIndex(25, 18, 4, 2, 2)); // el cliente va algo por detras
        assertEquals(ProjectileAnimation.frameIndex(7, 3, 2), ProjectileAnimation.placedFrameIndex(7, 30, 3, 2, 0));
        assertEquals(0, ProjectileAnimation.placedFrameIndex(0, 15, 5, 3, 0));
        assertEquals(4, ProjectileAnimation.placedFrameIndex(14, 15, 5, 3, 0));
        assertEquals(4, ProjectileAnimation.placedFrameIndex(17, 15, 5, 3, 0)); // no vuelve al principio
        // Con salida propia (DJT-319): 2 de entrada, 1 quieto y 2 de salida
        int[] salida = {0, 0, 1, 1, 2, 2, 2, 2, 3, 3, 4, 4, 4};
        for (int age = 0; age < salida.length; age++) {
            assertEquals(salida[age], ProjectileAnimation.placedFrameIndex(age, 12, 5, 2, 2, 2), "tick " + age);
        }
    }
}
