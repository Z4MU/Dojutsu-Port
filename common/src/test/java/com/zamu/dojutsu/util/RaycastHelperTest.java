package com.zamu.dojutsu.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** El contacto de un proyectil con su objetivo (F11/DJT-313). */
class RaycastHelperTest {

    private static final AABB COW = new AABB(-0.45D, 0.0D, 9.55D, 0.45D, 1.4D, 10.45D);

    @Test
    void golpeaAlEntrar() {
        assertEquals(new Vec3(0.0D, 1.0D, 9.55D), RaycastHelper.touchPoint(COW, at(9.0D), at(10.0D)));
    }

    @Test
    void golpeaSiAlCrecerYaEstaDentro() {
        assertEquals(at(9.8D), RaycastHelper.touchPoint(COW, at(9.8D), at(10.1D)));
    }

    @Test
    void noGolpeaAntesNiDespues() {
        assertNull(RaycastHelper.touchPoint(COW, at(8.0D), at(9.0D)));
        assertNull(RaycastHelper.touchPoint(COW, at(10.6D), at(11.0D)));
    }

    private static Vec3 at(double z) {
        return new Vec3(0.0D, 1.0D, z);
    }
}
