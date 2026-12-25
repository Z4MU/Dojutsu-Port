package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Lo que comparten los golems invocados: como salen del suelo (DJT-333) y quien los creo (DJT-335). */
class GolemRiseTest {

    @Test
    void saleDesdeAbajoFrenandoYAcabaEnSuSitio() {
        GolemRise rise = new GolemRise(20, 45.0F / 16.0F);
        assertEquals(45.0F / 16.0F, rise.sunkBlocks(0));
        assertEquals(0.0F, rise.sunkBlocks(20));
        assertEquals(0.0F, rise.sunkBlocks(25));
        float first = rise.sunkBlocks(0) - rise.sunkBlocks(5);
        float last = rise.sunkBlocks(15) - rise.sunkBlocks(20);
        assertTrue(first > last * 3);
    }

    @Test
    void avisaEnSuUltimoTick() {
        for (int ticks : new int[] {10, 20}) { // el de hielo y el de tierra
            GolemRise rise = new GolemRise(ticks, 2.0F);
            int needed = 1;
            while (!rise.advance()) {
                needed++;
            }
            assertEquals(ticks, needed);
            assertEquals(0.0F, rise.sunkBlocks(0));
        }
    }

    @Test
    void quienLoCreoSeGuardaYSeCarga() {
        CompoundTag saved = new CompoundTag();
        saved.putUUID("Creator", new UUID(3, 7)); // la clave de los golems de tierra ya guardados
        GolemCreator creator = new GolemCreator();
        creator.load(saved);
        CompoundTag again = new CompoundTag();
        creator.save(again);
        assertEquals(saved, again);

        creator.load(new CompoundTag());
        CompoundTag wild = new CompoundTag();
        creator.save(wild);
        assertTrue(wild.isEmpty());
    }
}
