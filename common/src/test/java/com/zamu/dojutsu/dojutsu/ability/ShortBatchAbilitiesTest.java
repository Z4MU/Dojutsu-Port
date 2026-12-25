package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Las cuentas de la tanda corta (DJT-510 en adelante). */
class ShortBatchAbilitiesTest {

    @Test
    void lasCuchillasRecorrenLoMismoQueEnElDatapack() {
        assertEquals(17.0D, ChakraBladesAbility.PROJECTILE_SPEED * ChakraBladesAbility.PROJECTILE_LIFETIME, 0.2D);
    }

    @Test
    void elReceptorCuestaYEsperaLoDelDatapack() {
        BlackReceiverAbility rod = new BlackReceiverAbility();
        assertEquals(90, rod.chakraCost());
        assertEquals(0, rod.strainCost());
        assertEquals(90, rod.cooldownTicks());
        assertEquals(20, rod.sharedCooldownTicks("rinnegan"));
    }

    @Test
    void elLoboCuestaYEsperaLoDelDatapack() {
        AnimalPathAbility animal = new AnimalPathAbility();
        assertEquals(300, animal.chakraCost());
        assertEquals(600, animal.cooldownTicks());
        assertEquals(40, animal.sharedCooldownTicks("rinnegan"));
    }

    @Test
    void elCaminoHumanoCuestaYEsperaLoDelDatapack() {
        HumanPathAbility human = new HumanPathAbility();
        assertEquals(1500, human.chakraCost());
        assertEquals(1200, human.cooldownTicks());
        assertEquals(50, human.sharedCooldownTicks("rinnegan"));
        assertEquals(192, 6 << HumanPathAbility.HARM_LEVEL);
    }

    @Test
    void elCaminoNarakaCuestaYEsperaLoDelDatapack() {
        NarakaPathAbility naraka = new NarakaPathAbility();
        assertEquals(900, naraka.chakraCost());
        assertEquals(1200, naraka.cooldownTicks());
        assertEquals(60, naraka.sharedCooldownTicks("rinnegan"));
    }

    @Test
    void elAbanicoSeAbreAlosDosLadosYElDelMedioVaRecto() {
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D); // guinada 0: al sur
        double width = 0.0D;
        for (int i = 0; i < AsuraPathAbility.MISSILES; i++) {
            Vec3 way = AsuraPathAbility.fan(look, 0.0F, i);
            Vec3 other = AsuraPathAbility.fan(look, 0.0F, AsuraPathAbility.MISSILES - 1 - i);
            assertEquals(1.0D, way.length(), 1.0E-6D);
            assertEquals(-way.x, other.x, 1.0E-6D);
            width = Math.max(width, Math.abs(way.x / way.z));
        }
        assertEquals(0.0D, AsuraPathAbility.fan(look, 0.0F, AsuraPathAbility.MISSILES / 2).distanceTo(look), 1.0E-6D);
        assertTrue(width * 5.0D < 0.6D, "a 5 bloques deben dar los cinco"); // media persona mas el margen de punteria
    }
}
