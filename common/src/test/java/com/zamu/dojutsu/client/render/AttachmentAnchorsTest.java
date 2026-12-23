package com.zamu.dojutsu.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Donde queda la mano (F11/DJT-249): el signo equivocado la pone en el otro brazo sin dar ningun error. */
class AttachmentAnchorsTest {

    @Test
    void laDerechaEstaALaDerecha() {
        // mirando al sur (+Z, giro 0), la derecha es el oeste (-X)
        Vec3 right = AttachmentAnchors.hand(Vec3.ZERO, 0.0F, false, 1);
        assertTrue(right.x < 0.0D && right.z > 0.0D, right.toString());
        Vec3 left = AttachmentAnchors.hand(Vec3.ZERO, 0.0F, false, -1);
        assertEquals(-right.x, left.x, 1.0e-9);
        // mirando al norte (180), la derecha es el este
        assertTrue(AttachmentAnchors.hand(Vec3.ZERO, 180.0F, false, 1).x > 0.0D);
        // mirando al oeste (90), la derecha es el norte (-Z)
        assertTrue(AttachmentAnchors.hand(Vec3.ZERO, 90.0F, false, 1).z < 0.0D);
    }
}
