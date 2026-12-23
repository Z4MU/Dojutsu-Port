package com.zamu.dojutsu.dojutsu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Donde cae cada ojo sobre la cara (F11/DJT-248), en <b>pixeles de skin</b>: la cara mide 8x8, con (0, 0) arriba a
 * la izquierda de quien la mira. Lo elige cada jugador en el editor (DJT-237) y lo ven
 * todos, asi que el constructor lo limita: el ojo nunca sale de la cara, venga el valor de donde venga.
 *
 * @param offsetX distancia de cada ojo al centro de la cara
 * @param centerY altura del centro del ojo, desde arriba
 * @param size    lado del cuadrado
 */
public record EyePlacement(float offsetX, float centerY, float size) {

    /**
     * Encima justo del iris de las skins estandar (Steve, Alex y compania lo tienen en las columnas 2 y 5 de la
     * fila 4). Un pixel deja ver el blanco del ojo; con mas, sobre una skin normal parecen gafas.
     */
    public static final EyePlacement DEFAULT = new EyePlacement(1.5F, 4.5F, 1.0F);

    public static final float MIN_SIZE = 0.5F;
    public static final float MAX_SIZE = 3.0F;

    /** Lado de la cara en pixeles de skin. */
    public static final float FACE = 8.0F;

    public static final StreamCodec<ByteBuf, EyePlacement> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, EyePlacement::offsetX,
            ByteBufCodecs.FLOAT, EyePlacement::centerY,
            ByteBufCodecs.FLOAT, EyePlacement::size,
            EyePlacement::new);

    public EyePlacement {
        size = clamp(size, MIN_SIZE, MAX_SIZE, 1.0F);
        offsetX = clamp(offsetX, size / 2.0F, FACE / 2.0F - size / 2.0F, 1.5F); // ni montados uno en otro ni fuera
        centerY = clamp(centerY, size / 2.0F, FACE - size / 2.0F, 4.5F);
    }

    /** Un numero que no lo es (NaN, infinito: un cliente modificado) se cambia por el de fabrica. */
    private static float clamp(float value, float min, float max, float fallback) {
        return Math.max(min, Math.min(Float.isFinite(value) ? value : fallback, max));
    }

    /** La cabeza del modelo va de -4 a 4 en X y de -8 a 0 en Y (con la Y hacia abajo). */
    private static final float HEAD_TOP = -8.0F;

    /** Rectangulo de un ojo en unidades del modelo de la cabeza. */
    public record Quad(float minX, float minY, float maxX, float maxY) {
    }

    /**
     * El rectangulo de un ojo.
     *
     * @param left el que queda a la izquierda de quien mira la cara (X negativa del modelo)
     */
    public Quad quad(boolean left) {
        float half = size / 2.0F;
        float x = left ? -offsetX : offsetX;
        float y = HEAD_TOP + centerY;
        return new Quad(x - half, y - half, x + half, y + half);
    }
}
