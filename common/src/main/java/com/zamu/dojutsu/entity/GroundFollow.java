package com.zamu.dojutsu.entity;

import java.util.OptionalDouble;

/**
 * Avance a ras de suelo de un {@link NinjaProjectile} (F11/DJT-247), para los jutsus que se leen como una ola o una
 * marea y no como algo que vuela: la Gran aniquilacion de fuego.
 *
 * <p>Cada tick, sabiendo a donde va a llegar en horizontal, decide a que altura dejar los pies de la caja:
 * <ul>
 *   <li><b>Suelo</b>: encima del primer bloque solido de esa columna, buscando desde un escalon por encima hasta
 *       {@link #MAX_DROP} por debajo. Asi sube escalones de un bloque y baja desniveles pequenos.</li>
 *   <li><b>Caida</b>: si no hay suelo en ese margen (un barranco), baja {@link #FALL_PER_TICK} y vuelve a buscar.</li>
 *   <li><b>Muro</b>: si un escalon por encima de los pies ya es solido (dos bloques o mas), choca.</li>
 * </ul>
 *
 * <p>Se calcula <b>igual en servidor y cliente</b>: los dos conocen el terreno, y el cliente mueve la entidad entre
 * sincronizaciones con la misma logica. Si solo la pegara al suelo el servidor, en pantalla iria a saltos.
 *
 * <p>Pura: el terreno llega por {@link Terrain}, para probarla sin un mundo.
 */
public final class GroundFollow {

    /** Escalon que sube sin chocar: un bloque, con un pelo de margen para losas y caminos. */
    public static final double STEP_UP = 1.05D;

    /** Cuanto busca suelo por debajo de los pies antes de darlo por un barranco. */
    public static final double MAX_DROP = 2.0D;

    /** Lo que cae por tick sobre un barranco, mientras busca suelo. */
    public static final double FALL_PER_TICK = 0.5D;

    /** Lo que necesita saber del terreno. */
    public interface Terrain {

        /** Si el punto esta dentro de un bloque con colision. */
        boolean isSolid(double x, double y, double z);

        /** Altura de la cara superior del primer bloque solido bajando de {@code fromY} a {@code toY}, si lo hay. */
        OptionalDouble groundTop(double x, double fromY, double toY, double z);
    }

    /** Que ha pasado en este paso. */
    public enum Kind {
        GROUND, FALL, WALL
    }

    /**
     * Resultado de un paso.
     *
     * @param kind  suelo, caida o muro
     * @param feetY a que altura quedan los pies de la caja (en un muro, la de ahora: no se mueve)
     */
    public record Step(Kind kind, double feetY) {
    }

    private GroundFollow() {
    }

    /**
     * El paso de este tick.
     *
     * @param nextX coordenada X a la que llega en horizontal
     * @param nextZ coordenada Z a la que llega en horizontal
     * @param feetY altura actual de los pies de la caja
     */
    public static Step next(Terrain terrain, double nextX, double nextZ, double feetY) {
        if (terrain.isSolid(nextX, feetY + STEP_UP, nextZ)) {
            return new Step(Kind.WALL, feetY);
        }
        // un pelo por debajo de MAX_DROP: un desnivel de justo MAX_DROP tiene su cara superior en el limite exacto
        OptionalDouble ground = terrain.groundTop(nextX, feetY + STEP_UP, feetY - MAX_DROP - 0.05D, nextZ);
        if (ground.isPresent()) {
            return new Step(Kind.GROUND, ground.getAsDouble());
        }
        return new Step(Kind.FALL, feetY - FALL_PER_TICK);
    }
}
