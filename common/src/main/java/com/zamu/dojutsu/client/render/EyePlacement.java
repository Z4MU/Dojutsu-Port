package com.zamu.dojutsu.client.render;

/**
 * Donde cae cada ojo sobre la cara (F11/DJT-248), en <b>pixeles de skin</b>: la cara mide 8x8, con (0, 0) arriba a
 * la izquierda de quien la mira. Pura: el editor de posicion (DJT-237) solo tendra que dar otros valores.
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
