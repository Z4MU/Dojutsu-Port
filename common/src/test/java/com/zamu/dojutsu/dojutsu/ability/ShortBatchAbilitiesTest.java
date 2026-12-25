package com.zamu.dojutsu.dojutsu.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamu.dojutsu.util.RaycastHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Las cuentas de la tanda corta (DJT-510 en adelante). */
class ShortBatchAbilitiesTest {

    private static final int MISSILES_ASIDE = AsuraPathAbility.MISSILES / 2;

    @Test
    void lasCuchillasRecorrenLoMismoQueEnElDatapack() {
        assertEquals(17.0D, ChakraBladesAbility.PROJECTILE_SPEED * ChakraBladesAbility.PROJECTILE_LIFETIME, 0.2D);
    }

    @Test
    void lasCuchillasCortanADosBloques() {
        AABB pig = new AABB(-0.45D, 0.0D, -0.45D, 0.45D, 0.9D, 0.45D);
        assertTrue(ChakraBladesAbility.reaches(new Vec3(0.0D, 0.5D, -2.4D), pig));
        assertTrue(!ChakraBladesAbility.reaches(new Vec3(0.0D, 0.5D, -2.5D), pig));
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
    void desdeLaManoSeLlegaAdondeApuntaLaMira() {
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 hand = new Vec3(-0.35D, -0.4D, 0.6D);
        Vec3 aim = new Vec3(0.0D, 0.0D, 10.0D);
        Vec3 way = EyeAbilityEffects.towards(hand, aim, look);
        assertEquals(1.0D, way.length(), 1.0E-6D);
        assertEquals(0.0D, hand.add(way.scale(aim.distanceTo(hand))).distanceTo(aim), 1.0E-6D);
        assertEquals(look, EyeAbilityEffects.towards(hand, new Vec3(0.0D, 0.0D, 0.5D), look), "con el blanco encima, de frente");
    }

    @Test
    void elReceptorRozaAQuienTocaYNoAUnBloqueYMedio() {
        Vec3 from = new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 to = new Vec3(0.0D, 1.0D, 1.78D);
        AABB near = new AABB(0.2D, 0.0D, 0.5D, 1.1D, 1.4D, 1.4D);
        assertNotNull(RaycastHelper.touchPoint(near.inflate(BlackReceiverAbility.MARGIN), from, to));
        assertNull(RaycastHelper.touchPoint(near.move(1.3D, 0.0D, 0.0D).inflate(BlackReceiverAbility.MARGIN), from, to));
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
    void elReySacaLaLenguaConLaBocaAbiertaYLaRecogeAntesDeCerrarla() {
        int[] order = new int[24]; // el dibujo cambia cada tres ticks
        for (int i = 0; i < order.length; i++) {
            int frame = NarakaPathAbility.frame(i * 3);
            order[i] = frame < 4 ? frame / 2 : frame < 6 ? frame - 2 : 4; // cerrada, abierta, asoma, a medias, fuera
        }
        for (int i = 1; i < order.length; i++) {
            assertTrue(Math.abs(order[i] - order[i - 1]) <= 1, "salto en el tick " + i * 3);
        }
        assertEquals(0, order[4]);
        assertEquals(4, order[10]);
        assertEquals(0, order[18]);
    }

    @Test
    void elAbanicoSeAbreAlosDosLadosYElDelMedioVaRecto() {
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D); // guinada 0: al sur
        for (int i = 0; i < AsuraPathAbility.MISSILES; i++) {
            Vec3 way = AsuraPathAbility.fan(look, 0.0F, i);
            Vec3 other = AsuraPathAbility.fan(look, 0.0F, AsuraPathAbility.MISSILES - 1 - i);
            assertEquals(1.0D, way.length(), 1.0E-6D);
            assertEquals(-way.x, other.x, 1.0E-6D);
        }
        assertEquals(0.0D, AsuraPathAbility.fan(look, 0.0F, AsuraPathAbility.MISSILES / 2).distanceTo(look), 1.0E-6D);
        double outer = MISSILES_ASIDE * (AsuraPathAbility.APART + 20.0D * Math.tan(Math.toRadians(AsuraPathAbility.FAN_DEGREES)));
        assertTrue(outer - 0.3D < AsuraPathAbility.BLAST, "a 20 bloques los cinco pasan cerca de la misma persona");
    }

    @Test
    void losMisilesLleganTanLejosComoAntes() {
        assertEquals(88.0D, AsuraPathAbility.PROJECTILE_SPEED * AsuraPathAbility.PROJECTILE_LIFETIME, 1.0D);
    }

    @Test
    void elCompaneroEstallaDondePasaMasCerca() {
        AABB target = new AABB(-0.3D, 0.0D, 4.7D, 0.3D, 1.8D, 5.3D);
        Vec3 at = AsuraPathAbility.nearestOnPath(new Vec3(1.4D, 0.9D, 3.0D), new Vec3(0.0D, 0.0D, 3.0D), target);
        assertEquals(0.0D, at.distanceTo(new Vec3(1.4D, 0.9D, 5.0D)), 1.0E-6D);
    }
}
