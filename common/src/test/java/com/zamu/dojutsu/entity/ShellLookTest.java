package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** La burbuja comun de Shinra Tensei y Preta y las posturas de quien lanza (DJT-501). */
class ShellLookTest {

    @Test
    void elBordeSeNotaMasQueElCentro() {
        ShellLook look = new ShellLook(0xDCE3E6, 0.3F, 0.05F, 5, 0);
        assertEquals(0.05F, look.alpha(1.0F), 1.0E-4F);
        assertEquals(0.05F, look.alpha(-1.0F), 1.0E-4F);
        assertEquals(0.3F, look.alpha(0.0F), 1.0E-4F);
    }

    @Test
    void seBorraAlFinal() {
        ShellLook look = new ShellLook(0, 1.0F, 0.0F, 5, 0);
        assertEquals(1.0F, look.strength(4.0F, 10));
        assertEquals(0.4F, look.strength(8.0F, 10), 1.0E-4F);
        assertEquals(0.0F, look.strength(10.0F, 10));
    }

    @Test
    void parpadeaDosVecesYNoMas() {
        ShellLook look = new ShellLook(0, 1.0F, 0.0F, 20, 2);
        int dips = 0;
        boolean low = false;
        for (int age = 180; age < 200; age++) {
            boolean now = look.strength(age, 200) < 0.3F;
            dips += now && !low ? 1 : 0;
            low = now;
        }
        assertEquals(2, dips);
    }

    @Test
    void viajaEnteraAlCliente() {
        ShellLook look = new ShellLook(0xDDF0FF, 0.35F, 0.05F, 20, 2);
        CompoundTag tag = new CompoundTag();
        look.write(tag);
        assertEquals(look, ShellLook.read(tag));
    }

    @Test
    void laPosturaCaducaYNoPasaAOtroMundo() {
        CasterPose.start(7, CasterPose.CROSS, 100L, 20);
        assertEquals(CasterPose.CROSS, CasterPose.of(7, 110L));
        assertTrue(CasterPose.lift(7, 110L, 0.0F) > 1.0F);
        assertEquals(0.0F, CasterPose.lift(7, 100L, 0.0F));
        assertEquals(0.0F, CasterPose.lift(7, 130L, 0.0F));
        assertNull(CasterPose.of(7, 120L));
        assertNull(CasterPose.of(7, 5L));
    }
}
