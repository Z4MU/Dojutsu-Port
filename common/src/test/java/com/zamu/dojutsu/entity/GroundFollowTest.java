package com.zamu.dojutsu.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.OptionalDouble;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests del avance a ras de suelo (F11/DJT-247), con un terreno de bloques completos hecho a mano. El suelo esta
 * en y = 64 (bloques solidos en y <= 63), y la ola avanza hacia +X desde x = 0.
 */
class GroundFollowTest {

    private static final double EPS = 1.0e-9;

    /** Terreno de bloques completos: un conjunto de posiciones solidas. */
    private static final class Blocks implements GroundFollow.Terrain {

        private final Set<String> solid = new HashSet<>();

        Blocks floorAt(int topY, int fromX, int toX) {
            for (int x = fromX; x <= toX; x++) {
                for (int y = 50; y < topY; y++) {
                    solid.add(x + "," + y);
                }
            }
            return this;
        }

        @Override
        public boolean isSolid(double x, double y, double z) {
            return solid.contains((int) Math.floor(x) + "," + (int) Math.floor(y));
        }

        @Override
        public OptionalDouble groundTop(double x, double fromY, double toY, double z) {
            for (int y = (int) Math.floor(fromY); y >= (int) Math.floor(toY); y--) {
                if (solid.contains((int) Math.floor(x) + "," + y) && y + 1 <= fromY) {
                    return OptionalDouble.of(y + 1);
                }
            }
            return OptionalDouble.empty();
        }
    }

    @Test
    void sobreSueloPlanoSeQuedaARas() {
        Blocks terrain = new Blocks().floorAt(64, 0, 10);
        GroundFollow.Step step = GroundFollow.next(terrain, 1.5, 0.5, 64.0);
        assertEquals(GroundFollow.Kind.GROUND, step.kind());
        assertEquals(64.0, step.feetY(), EPS);
    }

    @Test
    void subeUnEscalonDeUnBloque() {
        Blocks terrain = new Blocks().floorAt(64, 0, 1).floorAt(65, 2, 10);
        GroundFollow.Step step = GroundFollow.next(terrain, 2.5, 0.5, 64.0);
        assertEquals(GroundFollow.Kind.GROUND, step.kind());
        assertEquals(65.0, step.feetY(), EPS);
    }

    @Test
    void chocaConUnMuroDeDosBloques() {
        Blocks terrain = new Blocks().floorAt(64, 0, 1).floorAt(66, 2, 10);
        GroundFollow.Step step = GroundFollow.next(terrain, 2.5, 0.5, 64.0);
        assertEquals(GroundFollow.Kind.WALL, step.kind());
        assertEquals(64.0, step.feetY(), EPS); // en un muro no se mueve
    }

    @Test
    void bajaUnDesnivelPequeno() {
        Blocks terrain = new Blocks().floorAt(64, 0, 1).floorAt(62, 2, 10);
        GroundFollow.Step step = GroundFollow.next(terrain, 2.5, 0.5, 64.0);
        assertEquals(GroundFollow.Kind.GROUND, step.kind());
        assertEquals(62.0, step.feetY(), EPS);
    }

    @Test
    void sobreUnBarrancoCaeYSigueBuscando() {
        Blocks terrain = new Blocks().floorAt(64, 0, 1).floorAt(55, 2, 10);
        GroundFollow.Step step = GroundFollow.next(terrain, 2.5, 0.5, 64.0);
        assertEquals(GroundFollow.Kind.FALL, step.kind());
        assertEquals(64.0 - GroundFollow.FALL_PER_TICK, step.feetY(), EPS);
    }

    @Test
    void cayendoAcabaPosandoseEnElFondo() {
        Blocks terrain = new Blocks().floorAt(64, 0, 1).floorAt(55, 2, 40);
        double feet = 64.0;
        double x = 1.5;
        for (int tick = 0; tick < 30 && feet > 55.0 + EPS; tick++) {
            x += 1.0;
            feet = GroundFollow.next(terrain, x, 0.5, feet).feetY();
        }
        assertEquals(55.0, feet, EPS);
    }

    @Test
    void unaRampaDeEscalonesSeSubeEntera() {
        // escalera de un bloque por columna: la ola la sube sin chocar
        Blocks terrain = new Blocks();
        for (int x = 0; x <= 6; x++) {
            terrain.floorAt(64 + x, x, x);
        }
        double feet = 64.0;
        for (int x = 1; x <= 6; x++) {
            GroundFollow.Step step = GroundFollow.next(terrain, x + 0.5, 0.5, feet);
            assertEquals(GroundFollow.Kind.GROUND, step.kind(), "columna " + x);
            feet = step.feetY();
        }
        assertEquals(70.0, feet, EPS);
    }
}
