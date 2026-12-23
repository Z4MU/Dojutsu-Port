package com.zamu.dojutsu.jutsu.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** La embestida (F11/DJT-300): velocidades en bloques por tick. */
class ChargeMathTest {

    private static final Vec3 AHEAD = new Vec3(0, 0, 1);
    private static final double WALK = 0.216;
    private static final double SPRINT = 0.28;
    private static final double SPRINT_SPEED_3 = 0.45;

    @Test
    void cuantoMasRapidoMasDano() {
        assertEquals(0.5, ChargeMath.multiplier(0), 1e-9); // parado, a mano
        assertTrue(ChargeMath.multiplier(WALK) < ChargeMath.multiplier(SPRINT));
        assertTrue(ChargeMath.multiplier(SPRINT) < ChargeMath.multiplier(SPRINT_SPEED_3));
        assertEquals(1.5, ChargeMath.multiplier(SPRINT_SPEED_3), 1e-9);
        assertEquals(1.5, ChargeMath.multiplier(5), 1e-9); // con elytra no se mata a nadie de un golpe
    }

    @Test
    void soloSeEmbisteHaciaDondeSeMira() {
        assertTrue(ChargeMath.isCharging(new Vec3(0, 0, WALK), AHEAD));
        assertTrue(ChargeMath.isCharging(new Vec3(0.1, 0, 0.2), AHEAD));
        assertFalse(ChargeMath.isCharging(Vec3.ZERO, AHEAD));
        assertFalse(ChargeMath.isCharging(new Vec3(0, 0, -SPRINT), AHEAD));
        assertFalse(ChargeMath.isCharging(new Vec3(WALK, 0, 0), AHEAD));
        assertFalse(ChargeMath.isCharging(new Vec3(0, -1, 0), AHEAD)); // caer no es embestir
    }

    @Test
    void alQueVieneDeFrenteLePegaMas() {
        Vec3 me = AHEAD.scale(SPRINT);
        double still = ChargeMath.closingSpeed(me, Vec3.ZERO, AHEAD);
        assertTrue(ChargeMath.closingSpeed(me, new Vec3(0, 0, -SPRINT), AHEAD) > still);
        assertTrue(ChargeMath.closingSpeed(me, new Vec3(0, 0, WALK), AHEAD) < still);
        assertEquals(0, ChargeMath.closingSpeed(me, new Vec3(0, 0, 1), AHEAD), 1e-9);
    }

    @Test
    void laVelocidadEsUnaMediaPorqueLaRedLlegaARachas() {
        StrideMeter meter = new StrideMeter();
        assertEquals(Vec3.ZERO, meter.record(Vec3.ZERO));
        Vec3 speed = Vec3.ZERO;
        double z = 0;
        for (int i = 0; i < 8; i++) {
            z += i % 2 == 0 ? 0.56 : 0.0; // un tick nada, al siguiente el doble
            speed = meter.record(new Vec3(0, 0, z));
        }
        assertEquals(SPRINT, speed.z, 1e-9);
    }
}
