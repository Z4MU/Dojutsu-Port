package com.zamu.dojutsu.domain.fire;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlackBurnTest {

    private final BlackBurn burn = new BlackBurn();
    private int fire;

    /** Un tick como los del juego: la criatura pierde uno y despues toca lo que tenga alrededor. */
    private void tick(boolean black, boolean normal) {
        burn.before(fire);
        fire = Math.max(fire - 1, 0);
        burn.after(fire);
        if (normal) {
            fire = fire == 0 ? 160 : fire + 1;
        }
        if (black) {
            fire = fire == 0 ? 160 : fire + 1;
            burn.touch();
        }
    }

    private boolean black() {
        burn.before(fire);
        return burn.isBlack();
    }

    @Test
    void sigueNegroHastaApagarse() {
        tick(true, false);
        for (int i = 0; i < 159; i++) {
            tick(false, false);
            assertTrue(burn.isBlack(), "tick " + i);
        }
        tick(false, false);
        assertFalse(burn.isBlack());
    }

    @Test
    void elFuegoNormalLoVuelveNaranja() {
        tick(true, false);
        tick(false, false);
        tick(false, true); // solo compensa el tick perdido, pero basta para saberlo
        assertFalse(black());
    }

    @Test
    void elNegroGanaSiTocaLosDosALaVez() {
        for (int i = 0; i < 5; i++) {
            tick(true, true);
        }
        assertTrue(black());
        tick(false, true);
        assertFalse(black());
    }

    @Test
    void elNegroTineAQuienYaArdia() {
        tick(false, true);
        assertFalse(black());
        tick(true, false);
        assertTrue(black());
    }

    @Test
    void laLavaDentroDelTickLoVuelveNaranja() {
        tick(true, false);
        burn.before(fire);
        burn.after(300);
        assertFalse(burn.isBlack());
    }

    @Test
    void apagarloDeGolpeNoDejaRestos() {
        tick(true, false);
        fire = 0; // agua, muerte o Control de llama
        assertFalse(black());
        fire = 160; // y si despues lo prende otra cosa, es naranja
        assertFalse(black());
    }

    @Test
    void vuelveNegroDeLoGuardado() {
        fire = 80;
        burn.restore(fire);
        assertTrue(black());
        burn.restore(0);
        assertFalse(burn.isBlack());
    }

    @Test
    void enElClienteMandaElFuegoQueSeToca() {
        assertTrue(BlackBurn.seen(true, true, false), "entra en el negro y el servidor aun no lo ha prendido");
        assertFalse(BlackBurn.seen(true, false, true), "ardia en negro y pisa fuego normal");
        assertTrue(BlackBurn.seen(false, false, true), "ya fuera, lo que diga el servidor");
        assertFalse(BlackBurn.seen(false, false, false));
    }
}
