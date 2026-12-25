package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zamu.dojutsu.entity.ShellLook;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Vector3f;

/**
 * Convierte el modelo de cubos de la burbuja en una esfera lisa y le da color (DJT-501): lleva cada esquina a la superficie y
 * decide lo opaca que es segun lo de canto que se mire. Con {@code round} a falso solo tine.
 *
 * <p>Las posiciones llegan ya respecto de la camara, asi que la mirada a un punto es el propio punto.
 */
record ShellBuffers(MultiBufferSource buffers, ShellLook look, float strength, Vector3f centre, float radius, boolean round)
        implements MultiBufferSource {

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Rounded(buffers.getBuffer(type));
    }

    /** Se borra a menos de estos bloques de la camara: al pasarle por encima a alguien no le pone un velo delante. */
    private static final float NEAR = 4.0F;

    private final class Rounded implements VertexConsumer {

        private final VertexConsumer target;
        private float alpha = 1.0F;

        private Rounded(VertexConsumer target) {
            this.target = target;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (!round) {
                target.addVertex(x, y, z);
                return this;
            }
            Vector3f out = new Vector3f(x, y, z).sub(centre).normalize();
            Vector3f at = new Vector3f(out).mul(radius).add(centre);
            float distance = at.length();
            alpha = look.alpha(distance < 1.0E-3F ? 1.0F : out.dot(at) / distance) * Math.min(1.0F, distance / Math.min(NEAR, radius / 2.0F));
            target.addVertex(at.x, at.y, at.z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int opacity) {
            target.setColor(red * (look.rgb() >> 16 & 0xFF) / 255, green * (look.rgb() >> 8 & 0xFF) / 255, blue * (look.rgb() & 0xFF) / 255,
                    Math.round(opacity * alpha * strength));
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
