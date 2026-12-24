package com.zamu.dojutsu.domain.eye;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

/** La llama negra pegada (DJT-369). */
class BlackFlameTest {

    /** Ticks en los que entra un golpe, si {@code lands} dice que ese tick la victima lo recibe. */
    private static List<Integer> hits(IntPredicate lands) {
        BlackFlame flame = new BlackFlame();
        List<Integer> hits = new ArrayList<>();
        for (int tick = 1; !flame.isOut(); tick++) {
            flame.tick();
            if (flame.hitDue() && lands.test(tick)) {
                flame.landed();
                hits.add(tick);
            }
        }
        return hits;
    }

    @Test
    void quemaQuinceVecesEnQuinceSegundos() {
        List<Integer> hits = hits(tick -> true);
        assertEquals(15, hits.size());
        assertEquals(15.0F, hits.size() * BlackFlame.DAMAGE); // lo decidio el usuario; el datapack, 90
        assertEquals(10, hits.getFirst());
        assertEquals(290, hits.getLast());
    }

    @Test
    void unGolpeIgnoradoSeReintentaPeroNoSeAcumula() {
        assertEquals(List.of(15, 30), hits(tick -> tick >= 15).subList(0, 2)); // tarde, y el siguiente a su hora
        assertEquals(12, hits(tick -> tick >= 70).size());                     // los tres perdidos no vuelven
    }

    @Test
    void laMiradaLlegaAOchoBloques() {
        int steps = 0;
        for (int tick = 1; tick <= BlackFlameGaze.LIFETIME_TICKS; tick++) {
            steps += BlackFlameGaze.steps(tick);
        }
        assertEquals(8.2D, BlackFlameGaze.START_BLOCKS + steps * BlackFlameGaze.STEP_BLOCKS, 1.0E-6D);
        assertEquals(0, BlackFlameGaze.steps(3)); // tres ticks quieta, como en el original
    }

    @Test
    void recienPuestaNiQuemaNiSeAcaba() {
        BlackFlame flame = new BlackFlame();
        assertFalse(flame.hitDue());
        assertFalse(flame.isOut());
        assertTrue(flame.ticksLeft() == BlackFlame.DURATION_TICKS);
    }
}
