package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.entity.NinjaProjectile;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.ProjectileSpin;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renderer de los proyectiles del mod (F11/DJT-240). <b>Solo cliente.</b>
 *
 * <p><b>Por que hace falta.</b> Hasta ahora la entidad se pintaba con el {@code ThrownItemRenderer} de vanilla,
 * que gira el item <b>hacia la camara</b>. Para un sprite plano (una bola de nieve, un kunai) es lo correcto. Para
 * un modelo 3D con nariz y estela es un error: la nariz apuntaba siempre a quien la miraba, asi que el que
 * lanzaba la Bala de fuego veia el nucleo brillante de frente en vez de la estela alejandose. Lo detecto el
 * propio usuario en la primera prueba en partida.
 *
 * <p>Este renderer <b>orienta los modelos 3D de jutsu segun la direccion de vuelo</b> y deja todo lo demas
 * exactamente como estaba: los proyectiles con items de vanilla (shuriken de los shinobi, bolas de las bestias)
 * siguen girando hacia la camara. Si se orientaran tambien, un sprite plano visto de canto desapareceria.
 *
 * <p><b>DJT-241.</b> Ademas, el modelo 3D se dibuja:
 * <ul>
 *   <li><b>con brillo maximo</b>: es fuego, no debe apagarse de noche ni en una cueva (antes usaba la luz del
 *       sitio por donde pasaba y contra el cielo se veia marron);</li>
 *   <li><b>centrado en la hitbox</b>: la posicion de la entidad son sus pies, y la bola del modelo va en el centro
 *       de la caja;</li>
 *   <li><b>animado</b>, con giro sobre el eje de vuelo y latido ({@link ProjectileAnimation});</li>
 *   <li><b>creciendo al salir</b>: a tamano real desde el primer tick, la estela envolvia la camara de quien
 *       lanzaba.</li>
 *   <li><b>con la animacion de su jutsu</b> (DJT-243): giro, latido, estallido al salir y fotogramas, que llegan
 *       sincronizados con la entidad ({@link ProjectileAnimationSpec}).</li>
 * </ul>
 *
 * <p>Reutiliza el {@code ThrownItemRenderer} heredando de el, asi que no se registra ninguna {@code EntityType}
 * nueva (regla 5): solo se sustituye el renderer de una que ya existia.
 */
public final class NinjaProjectileRenderer extends ThrownItemRenderer<NinjaProjectile> {

    /** Lo que puede sobresalir un modelo de su caja, en bloques. */
    private static final double MODEL_REACH = 5.0D;

    private final ItemRenderer items;

    private final JutsuModelFrames frames = new JutsuModelFrames();

    public NinjaProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    /**
     * Un modelo 3D puede ser mucho mayor que su caja (el meteorito, 7 bloques contra 0.25): con la cuenta de vanilla
     * desapareceria en cuanto su centro saliera de la pantalla (DJT-361).
     */
    @Override
    public boolean shouldRender(NinjaProjectile projectile, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(projectile, frustum, x, y, z) || JutsuModelFrames.isWorldModel(projectile.getItem())
                && projectile.shouldRender(x, y, z)
                && frustum.isVisible(projectile.getBoundingBox().inflate(MODEL_REACH));
    }

    @Override
    public void render(NinjaProjectile projectile, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        if (projectile.hidden()) {
            return; // lo pintan sus particulas (DJT-359)
        }
        ItemStack stack = projectile.getItem();
        if (!JutsuModelFrames.isWorldModel(stack)) {
            super.render(projectile, entityYaw, partialTick, poseStack, buffers, packedLight); // sprite: a camara
            return;
        }
        if (projectile.tickCount < 2
                && entityRenderDispatcher.camera.getEntity().distanceToSqr(projectile) < 12.25D) {
            // Misma salvaguarda que el ThrownItemRenderer: recien lanzado, el proyectil esta dentro de la
            // cabeza de quien lo lanza. Orientado, ademas, la estela apunta justo a su camara.
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, projectile.getBbHeight() / 2.0D, 0.0D); // de los pies al centro de la caja
        float yaw = Mth.lerp(partialTick, projectile.yRotO, projectile.getYRot());
        float pitch = Mth.lerp(partialTick, projectile.xRotO, projectile.getXRot());
        poseStack.mulPose(ProjectileOrientation.noseAlongFlight(yaw, pitch));
        // Despues de orientar, el +Z local es el eje de vuelo: girar en Z es girar sobre la trayectoria.
        float age = projectile.tickCount + partialTick;
        ProjectileAnimationSpec anim = projectile.animation();
        ProjectileSpin spin = projectile.spin();
        if (spin.disc()) { // tumbado: la inclinacion va por fuera del giro, o bailaria con el (DJT-312)
            poseStack.mulPose(Axis.XP.rotationDegrees(-spin.tilt()));
        }
        poseStack.mulPose((spin.disc() ? Axis.YP : Axis.ZP).rotationDegrees(
                ProjectileAnimation.rollDegrees(age, anim.spinDegreesPerTick())));
        float scale = ProjectileAnimation.pulseScale(age, anim.pulseAmplitude(), anim.pulseRate())
                * ProjectileAnimation.spawnScale(age, anim.overshoot())
                * projectile.growth().at(age); // DJT-302
        if (scale <= 0.0F) {
            poseStack.popPose();
            return; // aun no ha empezado a formarse
        }
        poseStack.scale(scale, scale, scale);
        ItemStack frame = frames.frame(stack, ProjectileAnimation.frameIndex(projectile.tickCount, anim.frames(),
                anim.frameTicks()));
        items.renderStatic(frame, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, new UnshadedBuffers(buffers), projectile.level(), projectile.getId());
        poseStack.popPose();
    }
}
