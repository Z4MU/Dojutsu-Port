package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/**
 * Donde prende el suelo un proyectil de fuego (F11/DJT-245).
 *
 * <p>El fallo: la Gran bola de fuego prendia el bloque de los pies de quien la lanzaba. La caja se centra a la altura
 * de los ojos y crece hacia abajo; el fuego se prendia en su base. Aqui se reproduce con un jugador de pie en y = 64.
 */
class IgnitionOriginTest {

    /** Ojos de un jugador de pie en y = 64 (altura de ojos 1.62), menos el 0.1 con que sale el proyectil. */
    private static final double CENTER_Y = 64.0D + 1.62D - 0.1D;

    /** La caja de un proyectil de lado {@code size} centrada donde sale, como la deja withHitboxSize. */
    private static AABB boxAtLaunch(double size) {
        double half = size / 2.0D;
        return new AABB(0.5D - half, CENTER_Y - half, 0.5D - half, 0.5D + half, CENTER_Y + half, 0.5D + half);
    }

    @Test
    void laGranBolaDeFuegoNoPrendeLosPiesDeQuienLaLanza() {
        AABB box = boxAtLaunch(1.94D);
        // la base de la caja cae en la fila de los pies (64): ahi se prendia antes
        assertEquals(64, BlockPos.containing(box.minX, box.minY, box.minZ).getY());
        // el centro queda en la fila de la cabeza, como el marcador del datapack
        assertEquals(65, ProjectileEffect.ignitionOrigin(box).getY());
    }

    @Test
    void elTamanoDeLaCajaNoMueveElPuntoDondePrende() {
        // con cualquier hitbox el fuego sale del mismo sitio: el centro, que withHitboxSize conserva
        BlockPos expected = ProjectileEffect.ignitionOrigin(boxAtLaunch(0.25D));
        for (double size : new double[] {0.8D, 1.0D, 1.94D, 4.0D}) {
            assertEquals(expected, ProjectileEffect.ignitionOrigin(boxAtLaunch(size)), "hitbox " + size);
        }
    }

    // ------------------------------------------------------------------
    // DJT-246: nada de fuego pegado a quien lanza
    // ------------------------------------------------------------------

    @Test
    void alSalirNoPrendeJuntoALaCaraDeQuienLanza() {
        net.minecraft.world.phys.Vec3 eyes = new net.minecraft.world.phys.Vec3(0.5D, 65.62D, 0.5D);
        // tick 0: la bala sale de los ojos menos 0.1 (el caso del arbusto de la jungla)
        org.junit.jupiter.api.Assertions.assertFalse(
                ProjectileEffect.farEnoughToIgnite(eyes.add(0.0D, -0.1D, 0.0D), eyes, ProjectileEffect.MIN_IGNITE_DISTANCE));
        org.junit.jupiter.api.Assertions.assertFalse(
                ProjectileEffect.farEnoughToIgnite(eyes.add(1.9D, 0.0D, 0.0D), eyes, ProjectileEffect.MIN_IGNITE_DISTANCE));
    }

    @Test
    void aDosBloquesYaPrende() {
        net.minecraft.world.phys.Vec3 eyes = new net.minecraft.world.phys.Vec3(0.5D, 65.62D, 0.5D);
        org.junit.jupiter.api.Assertions.assertTrue(ProjectileEffect.farEnoughToIgnite(eyes.add(0.0D, 0.0D,
                ProjectileEffect.MIN_IGNITE_DISTANCE), eyes, ProjectileEffect.MIN_IGNITE_DISTANCE));
        org.junit.jupiter.api.Assertions.assertTrue(ProjectileEffect.farEnoughToIgnite(eyes.add(6.0D, -2.0D, 3.0D),
                eyes, ProjectileEffect.MIN_IGNITE_DISTANCE));
    }

    @Test
    void aRasDeSueloPrendeLaFilaDeLaBaseNoElCentro() {
        // DJT-247: una ola de 2 de alto posada en y = 64 tiene el centro en 65, en el aire, donde el fuego no aguanta
        AABB wave = new AABB(0.0D, 64.0D, 0.0D, 2.0D, 66.0D, 2.0D);
        assertEquals(64, ProjectileEffect.groundIgnitionOrigin(wave).getY());
        assertEquals(65, ProjectileEffect.ignitionOrigin(wave).getY());
    }
}
