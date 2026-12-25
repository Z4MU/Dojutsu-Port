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
 * @param lit  color del borde por donde se forma o se consume
 * @param feet los pies de quien lo lleva
 * @param up   hacia su cabeza; medido con el, un bloque de su altura vale 1
 * @param own  la camara, si lo mira desde dentro, o {@code null}
 */
record SusanooBuffers(MultiBufferSource buffers, int rgb, int lit, float strength, float grown, float gone, Vector3f feet, Vector3f up, Camera own)
        implements MultiBufferSource {

    /** Desde dentro, cada cara se parte en cuadritos: borrandola solo por sus esquinas se notarian los cantos de las cajas. */
    private static final int OWN_PARTS = 8;

    SusanooBuffers tinted(int colour, float force) {
        return new SusanooBuffers(buffers, colour, lit, force, grown, gone, feet, up, own);
    }

    /** Sin formarse ni consumirse: todo a la vez. */
    SusanooBuffers whole(float force) {
        return new SusanooBuffers(buffers, rgb, lit, force, 1.0F, 0.0F, feet, up, own);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        // Desde dentro es muy tenue, y el dibujo normal no pinta lo que baja del 10 %: se cortaria de golpe. El del faro si.
        return new Tinted(buffers.getBuffer(own == null ? type : RenderType.beaconBeam(InventoryMenu.BLOCK_ATLAS, true)));
    }

    private float fromInside(Vector3f at) {
        if (own == null) {
            return 1.0F;
        }
        float ahead = at.dot(own.getLookVector());
        float high = at.dot(own.getUpVector());
        float degrees = (float) Math.toDegrees(Math.acos(Math.clamp(ahead / Math.max(1.0E-3F, at.length()), -1.0F, 1.0F)));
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
                int parts = own == null ? 1 : OWN_PARTS;
                for (int i = 0; i < parts; i++) {
                    for (int j = 0; j < parts; j++) {
                        emit((float) i / parts, (float) j / parts);
                        emit((float) i / parts, (j + 1.0F) / parts);
                        emit((i + 1.0F) / parts, (j + 1.0F) / parts);
                        emit((i + 1.0F) / parts, (float) j / parts);
                    }
                }
            }
            return this;
        }

        /** Un punto de la cara: {@code s} va de la primera esquina a la cuarta y {@code t} de la primera a la segunda. */
        private void emit(float s, float t) {
            Vector3f at = new Vector3f();
            float u = 0.0F;
            float v = 0.0F;
            for (int i = 0; i < 4; i++) {
                float weight = (i < 2 ? 1.0F - s : s) * (i == 0 || i == 3 ? 1.0F - t : t);
                at.add(new Vector3f(corners[i].at).mul(weight));
                u += corners[i].u * weight;
                v += corners[i].v * weight;
            }
            float height = new Vector3f(at).sub(feet).dot(up);
            float alpha = strength * SusanooReveal.shown(height, grown, gone) * fromInside(at);
            int colour = SusanooPalette.mix(rgb, lit, SusanooReveal.glow(height, grown, gone));
            target.addVertex(at.x, at.y, at.z).setColor(colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF, Math.min(255, Math.round(255.0F * alpha)))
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
