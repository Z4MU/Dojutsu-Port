package com.zamu.dojutsu.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Cuando ignorar la correccion de posicion del servidor (F11/DJT-301). */
class ClockSkewTest {

    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    private static boolean skew(double x, double y, double z, Vec3 velocity, boolean ground) {
        return ProjectileMath.isClockSkew(Vec3.ZERO, new Vec3(x, y, z), velocity, ground);
    }

    @Test
    void unTickAdelanteOAtrasNoEsUnDesvio() {
        // lo que se veia: la bala parada un tick, o un paso de dos bloques
        assertTrue(skew(0, 0, 1, SOUTH, false));
        assertTrue(skew(0, 0, -1, SOUTH, false));
        assertTrue(skew(0, 0, 0, SOUTH, false));
        assertTrue(skew(0, 0, 3, SOUTH.scale(1.6), false)); // a mas velocidad, el mismo tick son mas bloques
    }

    @Test
    void siDeVerdadSeDesviaSeCorrige() {
        assertFalse(skew(0, 0, 5, SOUTH, false)); // un tiron de red de cinco ticks
        assertFalse(skew(1, 0, 0, SOUTH, false)); // hacia un lado
        assertFalse(skew(0, 1, 1, SOUTH, false)); // o hacia arriba
        assertFalse(skew(0, 0, 0.5, Vec3.ZERO, false)); // parado no hay desfase posible
    }

    @Test
    void aRasDeSueloElDesfaseIncluyeElEscalon() {
        assertTrue(skew(0, 1, 1, SOUTH, true));
        assertTrue(skew(0, -2, 1, SOUTH, true));
        assertFalse(skew(0, 5, 1, SOUTH, true));
        assertFalse(skew(1, 0, 1, SOUTH, true));
    }
}
