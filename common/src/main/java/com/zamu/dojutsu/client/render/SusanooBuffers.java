package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Vector3f;

/**
 * Tine una pieza gris del Susanoo al guardarla en {@link SusanooMeshes} (DJT-524). Cuanto se nota cada punto lo pone luego el
 * sombreador. Ninguna cara se sombrea, como en {@link UnshadedBuffers}.
 *
 * @param arm    1 si es del brazo izquierdo y lo balancea el sombreador, -1 si es del derecho y 0 si no es de ninguno; los de abajo, la mitad
 * @param layer  si es de las llamas, la marca de su capa para el sombreador: {@link #layer} o {@link #FLARE}; si no, 0
 * @param inside si se mira desde dentro: entonces cada cara va en trozos, porque el sombreador calcula por esquinas
 */
record SusanooBuffers(MultiBufferSource buffers, int rgb, boolean inside, float arm, float layer) implements MultiBufferSource {

    /** La llamarada de los pies. */
    static final float FLARE = -1.0F;

    /** Lo que mide cada trozo desde dentro, en bloques: borrando la cara solo por sus esquinas se notarian los cantos. */
    private static final float OWN_PIECE = 0.13F;
    private static final int OWN_PARTS = 8;

    /** Las caras menores que esto son los topes de las piezas: desde dentro se verian como un recuadro mas oscuro. */
    private static final float OWN_CAP = 0.24F;

    /** Lo que tarda en borrarse la punta de cada pieza desde dentro: donde se pisan dos, una se funde con la otra. */
    private static final float OWN_FADE = 0.13F;

    SusanooBuffers tinted(int colour) {
        return new SusanooBuffers(buffers, colour, inside, arm, layer);
    }

    SusanooBuffers ofArm(float which) {
        return new SusanooBuffers(buffers, rgb, inside, which, layer);
    }

    SusanooBuffers ofLayer(float mark) {
        return new SusanooBuffers(buffers, rgb, inside, arm, mark);
    }

    static float layer(int which) {
        return (which + 1) / 8.0F;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Tinted(buffers.getBuffer(type));
    }

    private final class Tinted implements VertexConsumer {

        private final VertexConsumer target;
        private final Corner[] corners = {new Corner(), new Corner(), new Corner(), new Corner()};
        private int filled;

        private Tinted(VertexConsumer target) {
            this.target = target;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            corners[filled].at.set(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int opacity) {
            corners[filled].opacity = inside ? 1.0F : opacity / 255.0F; // desde dentro lo decide todo el sombreador
            return this; // el color no: los modelos de objeto son grises por su textura y llega blanco
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            corners[filled].u = u;
            corners[filled].v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            corners[filled].overlay = u | v << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            corners[filled].light = u | v << 16;
            return this;
        }

        /** Es lo ultimo de cada esquina; con la cuarta sale la cara. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (++filled == 4) {
                filled = 0;
                float across = corners[0].at.distance(corners[3].at);
                float along = corners[0].at.distance(corners[1].at);
                if (!inside) {
                    face(1, 1, across, along);
                } else if (across >= OWN_CAP || along >= OWN_CAP) {
                    face(parts(across), parts(along), across, along);
                }
            }
            return this;
        }

        private void face(int rows, int columns, float across, float along) {
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < columns; j++) {
                    emit((float) i / rows, (float) j / columns, across, along);
                    emit((float) i / rows, (float) (j + 1) / columns, across, along);
                    emit((float) (i + 1) / rows, (float) (j + 1) / columns, across, along);
                    emit((float) (i + 1) / rows, (float) j / columns, across, along);
                }
            }
        }

        private static int parts(float length) {
            return Math.clamp((int) Math.ceil(length / OWN_PIECE), 1, OWN_PARTS);
        }

        private float fromEnds(float s, float t, float across, float along) {
            if (!inside) {
                return 1.0F;
            }
            float part = across > along ? s : t;
            return Math.min(1.0F, Math.min(part, 1.0F - part) * Math.max(across, along) / OWN_FADE);
        }

        /** Un punto de la cara: {@code s} va de la primera esquina a la cuarta y {@code t} de la primera a la segunda. */
        private void emit(float s, float t, float across, float along) {
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            float u = 0.0F;
            float v = 0.0F;
            float opacity = 0.0F;
            for (int i = 0; i < 4; i++) {
                float weight = (i < 2 ? 1.0F - s : s) * (i == 0 || i == 3 ? 1.0F - t : t);
                x += corners[i].at.x * weight;
                y += corners[i].at.y * weight;
                z += corners[i].at.z * weight;
                u += corners[i].u * weight;
                v += corners[i].v * weight;
                opacity += corners[i].opacity * weight;
            }
            target.addVertex(x, y, z).setColor(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, Math.round(255.0F * opacity * fromEnds(s, t, across, along)))
                    .setUv(u, v).setUv1(corners[0].overlay & 0xFFFF, corners[0].overlay >>> 16)
                    .setUv2(corners[0].light & 0xFFFF, corners[0].light >>> 16).setNormal(arm, 1.0F, layer);
        }
    }

    private static final class Corner {
        private final Vector3f at = new Vector3f();
        private float u;
        private float v;
        private float opacity;
        private int overlay;
        private int light;
    }
}
