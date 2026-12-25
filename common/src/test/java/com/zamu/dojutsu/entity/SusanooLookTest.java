package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.zamu.dojutsu.domain.susanoo.SusanooGuardian;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Cuando se forma, sube de etapa y se consume el Susanoo (DJT-525). */
class SusanooLookTest {

    @Test
    void elEsqueletoSaleUnaSolaVezAlLlegarALaEtapaDos() {
        SusanooLook ribs = SusanooLook.starting(1, 2, 1, SusanooGuardian.NONE, 100L);
        assertEquals(0.0F, ribs.skeleton(500L, 0.0F));
        SusanooLook skeleton = ribs.at(1, 2, 2, SusanooGuardian.NONE, 200L);
        assertEquals(0.5F, skeleton.skeleton(210L, 0.0F));
        assertEquals(1.0F, skeleton.at(1, 2, 3, SusanooGuardian.NONE, 300L).skeleton(300L, 0.0F)); // subir mas no lo repite
        assertEquals(skeleton, skeleton.at(1, 2, 2, SusanooGuardian.NONE, 250L)); // sin cambios no hay aviso de red
    }

    @Test
    void elGuardianSaleUnaSolaVezYQuienLlegaTardeLoVeFormado() {
        SusanooLook skeleton = SusanooLook.starting(1, 2, 2, SusanooGuardian.NONE, 0L);
        assertEquals(0.0F, skeleton.guarded(100L, 0.0F));
        SusanooLook guardian = skeleton.at(1, 2, 3, SusanooGuardian.ITACHI, 100L);
        assertEquals(1.0F, guardian.skeleton(100L, 0.0F));
        assertEquals(0.5F, guardian.guarded(110L, 0.0F));
        SusanooLook armoured = guardian.at(1, 2, 4, SusanooGuardian.ITACHI_ARMOUR, 200L);
        assertEquals(SusanooGuardian.NONE, guardian.former());
        assertEquals(SusanooGuardian.ITACHI, armoured.former()); // se va por donde llega la armadura
        assertEquals(armoured, armoured.at(1, 2, 4, SusanooGuardian.ITACHI_ARMOUR, 205L));
        CompoundTag tag = new CompoundTag();
        armoured.write(tag);
        assertEquals(armoured, SusanooLook.read(tag));
        assertEquals(1.0F, SusanooLook.read(tag).guarded(220L, 0.0F));
        assertEquals(0.0F, armoured.at(1, 2, 2, SusanooGuardian.NONE, 300L).guarded(300L, 0.0F));
    }

    @Test
    void seApagaEnMedioSegundoTengaLaEtapaQueTenga() {
        for (int stage = 1; stage <= 6; stage++) {
            SusanooLook look = SusanooLook.starting(1, 2, stage, SusanooGuardian.NONE, 0L);
            assertEquals(0.0F, look.gone(1000L, 0.0F));
            assertEquals(0.5F, look.endingAt(100L).gone(105L, 0.0F));
            assertEquals(1.0F, look.endingAt(100L).gone(110L, 0.0F));
        }
    }
}
