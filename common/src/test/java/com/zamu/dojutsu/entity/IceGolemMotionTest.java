package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** El brazo al tirar y las placas al romperse (F11/DJT-410). */
class IceGolemMotionTest {

    @Test
    void theArmGoesUpFastAndComesBack() {
        assertEquals(0.0F, IceGolemMotion.raise(0.0F));
        assertEquals(1.0F, IceGolemMotion.raise(2.0F), 1.0E-4F);
        assertTrue(IceGolemMotion.raise(6.0F) > 0.0F && IceGolemMotion.raise(6.0F) < 1.0F);
        assertEquals(0.0F, IceGolemMotion.raise(IceGolemMotion.THROW_TICKS));
    }

    @Test
    void everyPlateStartsInItsPlaceAndNeverSinksIntoTheGround() {
        for (int plate = 0; plate < 60; plate++) {
            IceGolemMotion.Fall start = IceGolemMotion.fall(plate, 0.0F, 20.0F);
            assertEquals(0.0F, Math.abs(start.x()) + Math.abs(start.y()) + Math.abs(start.z()) + Math.abs(start.turn()), 1.0E-4F);
            for (float ticks = 0.0F; ticks <= IceGolemMotion.SHATTER_TICKS; ticks += 0.5F) {
                assertTrue(IceGolemMotion.fall(plate, ticks, 20.0F).y() <= 19.0F);
                assertTrue(IceGolemMotion.fall(plate, ticks, 1.0F).y() <= 0.0F + 1.0E-4F);
            }
        }
    }

    @Test
    void thePlatesReachTheGroundAndThenVanish() {
        assertEquals(19.0F, IceGolemMotion.fall(0, 14.0F, 20.0F).y(), 0.01F);
        assertEquals(1.0F, IceGolemMotion.fall(0, 10.0F, 20.0F).size());
        assertEquals(0.0F, IceGolemMotion.fall(0, IceGolemMotion.SHATTER_TICKS, 20.0F).size());
    }
}
