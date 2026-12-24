package com.zamu.dojutsu.domain.eye;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamu.dojutsu.domain.eye.SafeLanding.Cell;
import com.zamu.dojutsu.domain.eye.SafeLanding.Spot;
import com.zamu.dojutsu.domain.eye.SafeLanding.Terrain;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Llegada segura al Nether (DJT-367). El mundo de prueba es una funcion: no hace falta Minecraft. */
class SafeLandingTest {

    private static final int MIN = 1;
    private static final int MAX = 120;

    private static Optional<Spot> find(Terrain terrain, int y) {
        return SafeLanding.find(terrain, 0, y, 0, MIN, MAX);
    }

    @Test
    void siTusCoordenadasValenNoTeMueve() {
        Terrain flat = (x, y, z) -> y <= 64 ? Cell.FLOOR : Cell.FREE;
        assertEquals(Optional.of(new Spot(0, 65, 0)), find(flat, 65));
    }

    @Test
    void dentroDeRocaSaleAlHuecoMasCercano() {
        // todo macizo menos una sala de 5x5x3 a siete bloques
        Terrain rock = (x, y, z) -> Math.abs(x - 7) <= 2 && Math.abs(z) <= 2 && y >= 40 && y <= 42
                ? Cell.FREE : Cell.FLOOR;
        Spot spot = find(rock, 60).orElseThrow();
        assertEquals(6, spot.x());
        assertEquals(40, spot.y());
    }

    @Test
    void nuncaPorEncimaDelTechoAunqueVengasDeMuyAlto() {
        // techo de bedrock en 123-127, sala debajo y aire libre encima
        Terrain nether = (x, y, z) -> y > 127 || (y >= 50 && y < 123) ? Cell.FREE : Cell.FLOOR;
        assertEquals(50, find(nether, 250).orElseThrow().y());
    }

    @Test
    void sobreUnMarDeLavaBuscaLaOrilla() {
        Terrain shore = (x, y, z) -> {
            if (y > 31) {
                return Cell.FREE;
            }
            return x >= 8 ? Cell.FLOOR : Cell.DANGER;
        };
        Spot spot = find(shore, 32).orElseThrow();
        assertEquals(9, spot.x(), "un bloque tierra adentro: la lava no queda pegada");
        assertEquals(32, spot.y());
    }

    @Test
    void sinSitioDevuelveVacioYNoMiraMasAllaDelLimite() {
        Set<Long> chunks = new HashSet<>();
        int[] reach = {0};
        // peor caso: se puede estar de pie en media cuadricula, pero siempre con lava al lado
        Terrain trap = (x, y, z) -> {
            chunks.add(((long) ((x + 7) >> 4) << 32) ^ (((z + 7) >> 4) & 0xFFFFFFFFL));
            reach[0] = Math.max(reach[0], Math.max(Math.abs(x), Math.abs(z)));
            if (y == 64) {
                return Cell.FLOOR;
            }
            return Math.floorMod(x + z, 2) == 0 && y >= 65 ? Cell.FREE : Cell.DANGER;
        };
        assertTrue(find(trap, 64).isEmpty());
        assertEquals(SafeLanding.RADIUS + 1, reach[0]);
        assertTrue(chunks.size() <= 9, "chunks tocados: " + chunks.size());
    }

    @Test
    void prefiereUnSueloAmplioSiEstaAlLado() {
        // un pilar suelto en el centro y una plataforma desde x = 2
        Terrain pillar = (x, y, z) -> y == 64 && ((x == 0 && z == 0) || x >= 2) ? Cell.FLOOR : Cell.FREE;
        assertEquals(3, find(pillar, 65).orElseThrow().x());
    }

    @Test
    void siSoloHayUnPilarSeConforma() {
        Terrain pillar = (x, y, z) -> y == 64 && x == 0 && z == 0 ? Cell.FLOOR : Cell.FREE;
        assertEquals(Optional.of(new Spot(0, 65, 0)), find(pillar, 65));
    }

    @Test
    void hacenFaltaDosBloquesDeAltura() {
        Terrain crawl = (x, y, z) -> y == 65 ? Cell.FREE : Cell.FLOOR;
        assertTrue(find(crawl, 65).isEmpty());
    }
}
