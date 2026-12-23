package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * Dibuja un modelo con los colores exactos de su textura, sin sombrear sus caras (F11/DJT-301).
 *
 * <p>{@code FULL_BRIGHT} quita la oscuridad del mundo, pero al dibujar un item como entidad Minecraft lo ilumina
 * ademas segun hacia donde mira cada cara, y {@code "shade": false} del modelo no lo evita: solo vale para bloques. Las
 * caras laterales salian a la mitad de brillo y el fuego se veia marron. Aqui todas las caras dicen mirar <b>hacia
 * arriba</b>, que es la direccion que recibe toda la luz.
 *
 * <p>Se cambia la normal y no el {@code RenderType} para conservar lo que cada modelo ya use: transparencias, texturas
 * animadas y ambas caras.
 */
record UnshadedBuffers(MultiBufferSource buffers) implements MultiBufferSource {

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new UpwardNormals(buffers.getBuffer(type));
    }

    private record UpwardNormals(VertexConsumer target) implements VertexConsumer {

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            target.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            target.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            target.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            target.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            target.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            target.setNormal(0.0F, 1.0F, 0.0F);
            return this;
        }
    }
}
