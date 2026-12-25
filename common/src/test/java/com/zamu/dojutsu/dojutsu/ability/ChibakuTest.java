package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Las cuentas de Chibaku Tensei (DJT-508, DJT-509). */
class ChibakuTest {

    private static final Vec3 EYES = new Vec3(0.0D, 1.6D, 0.0D);
    private static final Vec3 NORTH = new Vec3(0.0D, 0.0D, 1.0D);

    @Test
    void apuntaConLaMiradaYNoHaciaAtras() {
        assertEquals(3.0D, ChibakuAim.fromLine(EYES, NORTH, 64.0D, new Vec3(3.0D, 1.6D, 40.0D)), 1.0E-6D);
        assertTrue(ChibakuAim.fromLine(EYES, NORTH, 64.0D, new Vec3(0.0D, 1.6D, -2.0D)) > 1000.0D);
        assertEquals(6.0D, ChibakuAim.fromLine(EYES, NORTH, 20.0D, new Vec3(0.0D, 1.6D, 26.0D)), 1.0E-6D); // detras del muro donde acaba la vista
    }

    @Test
    void losEnormesNoCaben() {
        assertTrue(ChibakuAim.fits(0.6D, 1.8D));
        assertTrue(ChibakuAim.fits(1.4D, 2.7D)); // golem de hierro
        assertFalse(ChibakuAim.fits(0.9D, 3.5D)); // wither
        assertFalse(ChibakuAim.fits(16.0D, 8.0D)); // dragon
    }

    @Test
    void losTiemposSonLosAprobados() {
        assertEquals(50, ChibakuPrison.CLOSE_AT); // 2,5 s
        assertEquals(100, ChibakuPrison.CRACK_AT - ChibakuPrison.CLOSE_AT); // 5 s
        assertEquals(0.0D, ChibakuPrison.climb(-1.0D));
        assertEquals(1.0D, ChibakuPrison.climb(2.0D));
        double last = 0.0D;
        for (int i = 1; i <= 38; i++) {
            double now = ChibakuPrison.climb(i / 38.0D);
            assertTrue(now > last && (now - last) * ChibakuAim.HEIGHT < 1.0D, "sin tirones");
            last = now;
        }
    }

    @Test
    void laCaidaNoQuitaMasDeSeis() {
        assertEquals(12.0F, ChibakuFall.DAMAGE);
        assertTrue(Mth.ceil(ChibakuFall.MAX_FALL + 1.6F - 3.0F) <= 6); // 1,6: lo mas que se cae en un tick desde 20 bloques
    }

    @Test
    void recuerdaDeDondeSalio() {
        ChibakuReturns returns = new ChibakuReturns();
        UUID id = new UUID(1L, 2L);
        returns.put(id, new ChibakuReturns.Place("minecraft:overworld", new Vec3(1.5D, 64.0D, -3.5D)));
        ChibakuReturns loaded = ChibakuReturns.load(returns.save(new CompoundTag(), null), null);
        assertEquals(new ChibakuReturns.Place("minecraft:overworld", new Vec3(1.5D, 64.0D, -3.5D)), loaded.get(id));
        loaded.remove(id);
        assertTrue(loaded.isEmpty());
        assertNull(loaded.get(id));
    }
}
