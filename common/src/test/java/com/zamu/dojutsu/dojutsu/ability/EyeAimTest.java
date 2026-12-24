package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A quien se mira (DJT-389). Lo de la pared necesita un mundo: se prueba en partida. */
class EyeAimTest {

    private static final Vec3 EYES = new Vec3(0.0D, 1.62D, 0.0D);
    private static final Vec3 SOUTH = new Vec3(0.0D, 0.0D, 1.0D);

    private static AABB body(double x, double z) {
        return new AABB(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.8D, z + 0.3D);
    }

    private static boolean aimed(AABB box) {
        return EyeAbilityEffects.isAimedAt(EYES, SOUTH, box, 12.0D);
    }

    @Test
    void soloAQuienTieneDelanteEnElCentroDeLaVista() {
        assertTrue(aimed(body(0.0D, 6.0D)));
        assertTrue(aimed(body(0.7D, 6.0D)), "medio bloque de margen");
        assertFalse(aimed(body(1.5D, 6.0D)));
        assertFalse(aimed(body(0.0D, -2.0D)), "detras");
        assertFalse(aimed(body(0.0D, -0.4D)), "detras y pegado");
        assertTrue(aimed(body(0.0D, 0.4D)), "delante y pegado");
        assertFalse(aimed(body(0.0D, 14.0D)), "lejos");
    }
}
