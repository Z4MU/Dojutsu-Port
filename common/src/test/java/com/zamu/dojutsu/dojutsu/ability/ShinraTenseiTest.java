package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Las dos versiones de Shinra Tensei y a donde va lo que desvian (DJT-502 y DJT-503). */
class ShinraTenseiTest {

    private static final Vec3 CENTRE = new Vec3(0.0D, 64.9D, 0.0D);

    @Test
    void laNormalDueleDiezCercaYSeisHastaElBorde() {
        assertEquals(10.0F, ShinraForce.NORMAL.damageAt(4.0D));
        assertEquals(6.0F, ShinraForce.NORMAL.damageAt(4.1D));
        assertEquals(6.0F, ShinraForce.NORMAL.damageAt(10.0D));
        assertEquals(0.0F, ShinraForce.NORMAL.damageAt(10.01D));
    }

    @Test
    void laGrandeBajaDeTreintaAOcho() {
        assertEquals(30.0F, ShinraForce.GREAT.damageAt(5.0D));
        assertEquals(19.0F, ShinraForce.GREAT.damageAt(8.5D), 1.0E-3F);
        assertEquals(8.0F, ShinraForce.GREAT.damageAt(12.0D), 1.0E-3F);
        assertEquals(0.0F, ShinraForce.GREAT.damageAt(12.01D));
    }

    @Test
    void cadaOjoTieneLaSuyaYSuPrecio() {
        ShinraTenseiAbility ability = new ShinraTenseiAbility();
        assertEquals(750, ability.chakraCost("rinnegan"));
        assertEquals(600, ability.chakraCost("rinne_sharingan"));
        assertEquals(200, ability.cooldownTicks("rinnegan"));
        assertEquals(300, ability.sharedCooldownTicks("rinne_sharingan"));
    }

    @Test
    void loDesviadoSaleHaciaFueraConSuVelocidad() {
        Vec3 out = ShinraDeflection.outward(CENTRE, new Vec3(3.0D, 64.9D, 0.0D), new Vec3(-2.0D, 0.0D, 0.0D), false);
        assertEquals(2.0D, out.x, 1.0E-6D);
        Vec3 slow = ShinraDeflection.outward(CENTRE, new Vec3(0.0D, 66.9D, 2.0D), new Vec3(0.0D, 0.0D, -0.1D), false);
        assertEquals(1.0D, slow.length(), 1.0E-6D);
        assertTrue(slow.y > 0.0D && slow.z > 0.0D);
    }

    @Test
    void unaOlaNoDespegaYEnElCentroVuelvePorDondeVino() {
        assertEquals(0.0D, ShinraDeflection.outward(CENTRE, new Vec3(3.0D, 60.0D, 0.0D), new Vec3(-1.0D, 0.0D, 0.0D), true).y);
        assertEquals(1.5D, ShinraDeflection.outward(CENTRE, CENTRE, new Vec3(-1.5D, 0.0D, 0.0D), false).x, 1.0E-6D);
    }
}
