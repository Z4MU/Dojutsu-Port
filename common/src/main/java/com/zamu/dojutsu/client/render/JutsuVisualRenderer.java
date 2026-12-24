package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.domain.eye.FlameFit;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/** Dibuja los modelos de jutsu colocados en el mundo (F11/DJT-303). <b>Solo cliente.</b> */
public final class JutsuVisualRenderer extends EntityRenderer<JutsuVisual> {

    /** Quien arde la ve en primera persona mas baja, para que no le tape la vista. */
    private static final float OWN_EYES_HEIGHT = 0.88F;

    /** A menos de estos bloques de la camara no se ve lo que se aparta de ella, y tarda estos otros en llegar a su tamano. */
    private static final float NEAR_GONE = 0.7F;
    private static final float NEAR_FADE = 0.8F;

    private final ItemRenderer items;
    private final JutsuModelFrames frames = new JutsuModelFrames();

    public JutsuVisualRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(JutsuVisual visual, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (visual.model().isEmpty() || minecraft.options.getCameraType().isFirstPerson()
                && visual.isHiddenFrom(minecraft.getCameraEntity())) {
            return;
        }
        if (visual.follows()) {
            renderOnHost(visual, partialTick, poseStack, buffers);
            return;
        }
        if (visual.stands()) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-visual.getYRot()));
            drawStanding(visual, visual.fit(null), 1.0F, partialTick, poseStack, buffers);
            poseStack.popPose();
            return;
        }
        ProjectileAnimationSpec anim = visual.animation();
        float age = visual.tickCount + partialTick;
        float scale = visual.scale() * visual.waveSize(age) * ProjectileAnimation.pulseScale(age, anim.pulseAmplitude(), anim.pulseRate())
                * (visual.grows() ? ProjectileAnimation.placedScale(age, visual.lifetime(), anim.overshoot()) : 1.0F);
        if (visual.isClearNearCamera()) {
            float near = (float) Math.sqrt(visual.distanceToSqr(entityRenderDispatcher.camera.getPosition()));
            scale *= Mth.clamp((near / Math.max(1.0F, visual.scale()) - NEAR_GONE) / NEAR_FADE, 0.0F, 1.0F);
        }
        if (scale <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, visual.heightLeft(age), 0.0F);
        if (visual.isWheel()) {
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.mulPose(Axis.ZP.rotationDegrees(visual.wheelDegrees(age)));
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(
                    -(visual.facesViewer() ? yawToViewer(visual) : visual.getYRot()) + ProjectileAnimation.rollDegrees(age, anim.spinDegreesPerTick())));
        }
        poseStack.scale(scale, scale, scale);
        boolean ownModel = JutsuModelFrames.isWorldModel(visual.model());
        items.renderStatic(
                frames.frame(visual.model(),
                        visual.firstFrame() + visual.ordered(ProjectileAnimation.placedFrameIndex(visual.tickCount, visual.lifetime(),
                                anim.frames(), anim.frameTicks(), visual.introFrames(), visual.outroFrames()))),
                ItemDisplayContext.GROUND, visual.usesWorldLight() ? visual.visibleLight(packedLight)
                        : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                ownModel ? new UnshadedBuffers(buffers) : buffers, visual.level(), visual.getId());
        poseStack.popPose();
    }

    /**
     * Pegado a una criatura (DJT-370): sobre ella y no donde este la entidad, que llega con retraso; girado con su cuerpo,
     * no con su mirada. El modelo tiene los pies en Y -8.
     */
    private void renderOnHost(JutsuVisual visual, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        LivingEntity host = visual.host();
        if (host == null || host.isSpectator()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean ownEyes = host == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        if (ownEyes && (host.isVisuallySwimming() || host.isFallFlying())) {
            return; // tumbado, los ojos quedan dentro de la llama: solo la ven los demas (DJT-375)
        }
        poseStack.pushPose();
        poseStack.translate(Mth.lerp(partialTick, host.xOld, host.getX()) - Mth.lerp(partialTick, visual.xOld, visual.getX()),
                Mth.lerp(partialTick, host.yOld, host.getY()) - Mth.lerp(partialTick, visual.yOld, visual.getY()),
                Mth.lerp(partialTick, host.zOld, host.getZ()) - Mth.lerp(partialTick, visual.zOld, visual.getZ()));
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot)));
        drawStanding(visual, visual.fit(host), ownEyes ? OWN_EYES_HEIGHT : 1.0F, partialTick, poseStack, buffers);
        poseStack.popPose();
    }

    /** El modelo apoyado en el suelo, estirado y con la altura que le toque. */
    private void drawStanding(JutsuVisual visual, FlameFit fit, float height, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers) {
        float standing = visual.standing(partialTick);
        if (standing <= 0.02F) {
            return;
        }
        float thick = 0.6F + 0.4F * standing; // al menguar tambien se estrecha
        poseStack.scale(fit.side() * thick, fit.up() * standing * height, fit.front() * thick);
        poseStack.translate(0.0F, 1.0F, 0.0F);
        ProjectileAnimationSpec anim = visual.animation();
        items.renderStatic(frames.frame(visual.model(), ProjectileAnimation.frameIndex(visual.tickCount, anim.frames(), anim.frameTicks())),
                ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                new UnshadedBuffers(buffers), visual.level(), visual.getId());
    }

    private float yawToViewer(JutsuVisual visual) {
        Camera camera = entityRenderDispatcher.camera;
        double dx = camera.getPosition().x - visual.getX();
        double dz = camera.getPosition().z - visual.getZ();
        // Justo debajo, un paso cambiaria el angulo del todo: ahi manda hacia donde mira la camara.
        return dx * dx + dz * dz < 1.0D ? camera.getYRot() + 180.0F : (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    @Override
    public ResourceLocation getTextureLocation(JutsuVisual visual) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
