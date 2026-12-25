package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zamu.dojutsu.domain.susanoo.SusanooPalette;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Vector3f;

/**
 * Tine una pieza gris del Susanoo y decide, esquina a esquina, cuanto se nota (DJT-524). Las posiciones llegan ya respecto de la
 * camara. Ninguna cara se sombrea, como en {@link UnshadedBuffers}.
 *
 * @param lit      color del borde por donde se forma o se consume
 * @param formed   hasta que altura se ha formado
 * @param consumed hasta que altura se ha consumido
 * @param feet     los pies de quien lo lleva
 * @param up       hacia su cabeza; medido con el, un bloque de su altura vale 1
 * @param own      la camara, si lo mira desde dentro, o {@code null}
 */
record SusanooBuffers(MultiBufferSource buffers, int rgb, int lit, float strength, float formed, float consumed, Vector3f feet, Vector3f up, Camera own)
        implements MultiBufferSource {

    /** Desde dentro, cada cara se parte en trozos de esto, en bloques: borrandola solo por sus esquinas se notarian los cantos. */
    private static final float OWN_PIECE = 0.13F;
    private static final int OWN_PARTS = 8;

    /** Las caras menores que esto son los topes de las piezas: desde dentro se verian como un recuadro mas oscuro. */
    private static final float OWN_CAP = 0.24F;

    /** Lo que tarda en borrarse la punta de cada pieza desde dentro: donde se pisan dos, una se funde con la otra. */
    private static final float OWN_FADE = 0.13F;

    SusanooBuffers tinted(int colour) {
        return new SusanooBuffers(buffers, colour, lit, strength, formed, consumed, feet, up, own);
    }

    SusanooBuffers between(float newFormed, float newConsumed) {
        return new SusanooBuffers(buffers, rgb, lit, strength, newFormed, newConsumed, feet, up, own);
    }

    /** Sin formarse ni consumirse: todo a la vez, con esa fuerza. */
    SusanooBuffers whole(float force) {
        return new SusanooBuffers(buffers, rgb, lit, force, Float.MAX_VALUE, -Float.MAX_VALUE, feet, up, own);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        // Desde dentro es muy tenue, y el dibujo normal no pinta lo que baja del 10 %: se cortaria de golpe. El del faro si.
        return new Tinted(buffers.getBuffer(own == null ? type : RenderType.beaconBeam(InventoryMenu.BLOCK_ATLAS, true)));
    }

    private float fromInside(float x, float y, float z) {
        if (own == null) {
            return 1.0F;
        }
        Vector3f look = own.getLookVector();
        Vector3f top = own.getUpVector();
        float ahead = x * look.x + y * look.y + z * look.z;
        float high = x * top.x + y * top.y + z * top.z;
        float away = Math.max(1.0E-3F, (float) Math.sqrt(x * x + y * y + z * z));
        float degrees = (float) Math.toDegrees(Math.acos(Math.clamp(ahead / away, -1.0F, 1.0F)));
        return SusanooReveal.own(degrees, (float) Math.toDegrees(Math.atan2(-high, Math.max(1.0E-3F, ahead))));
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
            return this; // los modelos son grises por su textura: aqui siempre llega blanco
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
                if (own == null) {
                    face(1, 1);
                } else if (isSeen()) {
                    face(parts(corners[0].at.distance(corners[3].at)), parts(corners[0].at.distance(corners[1].at)));
                }
            }
            return this;
        }

        private void face(int across, int along) {
            for (int i = 0; i < across; i++) {
                for (int j = 0; j < along; j++) {
                    emit((float) i / across, (float) j / along);
                    emit((float) i / across, (j + 1.0F) / along);
                    emit((i + 1.0F) / across, (j + 1.0F) / along);
                    emit((i + 1.0F) / across, (float) j / along);
                }
            }
        }

        private static int parts(float length) {
            return Math.clamp((int) Math.ceil(length / OWN_PIECE), 1, OWN_PARTS);
        }

        /** Desde dentro: que no sea un tope, ni este de espaldas, ni quede toda detras de la camara. */
        private boolean isSeen() {
            if (corners[0].at.distance(corners[1].at) < OWN_CAP && corners[0].at.distance(corners[3].at) < OWN_CAP) {
                return false;
            }
            Vector3f normal = new Vector3f(corners[1].at).sub(corners[0].at).cross(new Vector3f(corners[2].at).sub(corners[0].at));
            boolean ahead = false;
            for (Corner corner : corners) {
                ahead |= corner.at.dot(own.getLookVector()) > 0.0F;
            }
            return ahead && normal.dot(corners[0].at) < 0.0F;
        }

        private float fromEnds(float s, float t) {
            if (own == null) {
                return 1.0F;
            }
            float across = corners[0].at.distance(corners[3].at);
            float along = corners[0].at.distance(corners[1].at);
            float part = across > along ? s : t;
            return Math.min(1.0F, Math.min(part, 1.0F - part) * Math.max(across, along) / OWN_FADE);
        }

        /** Un punto de la cara: {@code s} va de la primera esquina a la cuarta y {@code t} de la primera a la segunda. */
        private void emit(float s, float t) {
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            float u = 0.0F;
            float v = 0.0F;
            for (int i = 0; i < 4; i++) {
                float weight = (i < 2 ? 1.0F - s : s) * (i == 0 || i == 3 ? 1.0F - t : t);
                x += corners[i].at.x * weight;
                y += corners[i].at.y * weight;
                z += corners[i].at.z * weight;
                u += corners[i].u * weight;
                v += corners[i].v * weight;
            }
            float height = (x - feet.x) * up.x + (y - feet.y) * up.y + (z - feet.z) * up.z;
            float alpha = strength * SusanooReveal.shown(height, formed, consumed) * fromInside(x, y, z) * fromEnds(s, t);
            int colour = SusanooPalette.mix(rgb, lit, SusanooReveal.glow(height, formed, consumed));
            target.addVertex(x, y, z).setColor(colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF, Math.min(255, Math.round(255.0F * alpha)))
                    .setUv(u, v).setUv1(corners[0].overlay & 0xFFFF, corners[0].overlay >>> 16).setUv2(corners[0].light & 0xFFFF, corners[0].light >>> 16)
                    .setNormal(0.0F, 1.0F, 0.0F);
        }
    }

    private static final class Corner {
        private final Vector3f at = new Vector3f();
        private float u;
        private float v;
        private int overlay;
        private int light;
    }
}
