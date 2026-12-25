package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class RockSwarmTest {

    private static final RockSwarm UP = new RockSwarm(true, 22, 6.0F, 20.0F, 40);
    private static final RockSwarm OUT = new RockSwarm(false, 24, 3.5F, 20.0F, 36);

    @Test
    void lasQueSubenSalenDelSueloYAcabanEnLaBola() {
        for (int i = 0; i < UP.count(); i++) {
            boolean seen = false;
            double last = -1.0D;
            for (float age = 0.0F; age <= 40.0F; age += 0.5F) {
                RockSwarm.Rock rock = UP.rock(i, 7, age);
                if (rock == null) {
                    continue;
                }
                seen = true;
                assertTrue(rock.at().y >= last && rock.at().y <= 20.0D, "siempre hacia arriba");
                assertTrue(rock.at().horizontalDistance() <= 6.01D);
                last = rock.at().y;
            }
            assertTrue(seen && last > 18.0D, "llega: " + last);
            assertNull(UP.rock(i, 7, 40.0F), "al cerrarse la bola no queda ninguna");
        }
    }

    @Test
    void lasQueSaltanSeAlejanYCaen() {
        for (int i = 0; i < OUT.count(); i++) {
            RockSwarm.Rock first = OUT.rock(i, 7, 0.0F);
            assertNotNull(first);
            assertTrue(first.at().length() <= 3.5D);
            RockSwarm.Rock later = OUT.rock(i, 7, 22.0F);
            assertTrue(later == null || later.at().y < first.at().y && later.at().horizontalDistance() > first.at().horizontalDistance());
            assertNull(OUT.rock(i, 7, 36.0F));
        }
    }

    @Test
    void viajaEntera() {
        CompoundTag tag = new CompoundTag();
        OUT.write(tag);
        assertEquals(OUT, RockSwarm.read(tag));
    }

    @Test
    void lasGrietasNoPasanDeSuRadio() {
        for (int seed = 1; seed < 40; seed++) {
            assertTrue(GroundCracks.of(seed, 6.0F).size() > 60);
            GroundCracks.of(seed, 6.0F).forEach(piece -> assertTrue(Math.hypot(piece.x1(), piece.z1()) <= 7.0D && piece.wide0() <= 0.23F));
        }
    }
}
