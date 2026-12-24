package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/** Dibuja los modelos de jutsu colocados en el mundo (F11/DJT-303). <b>Solo cliente.</b> */
public final class JutsuVisualRenderer extends EntityRenderer<JutsuVisual> {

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
        ProjectileAnimationSpec anim = visual.animation();
        float age = visual.tickCount + partialTick;
        float scale = visual.scale() * visual.waveSize(age) * ProjectileAnimation.pulseScale(age, anim.pulseAmplitude(), anim.pulseRate())
                * (visual.grows() ? ProjectileAnimation.placedScale(age, visual.lifetime(), anim.overshoot()) : 1.0F);
        if (scale <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, visual.heightLeft(age), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(
                -(visual.facesViewer() ? yawToViewer(visual) : visual.getYRot()) + ProjectileAnimation.rollDegrees(age, anim.spinDegreesPerTick())));
        poseStack.scale(scale, scale, scale);
        boolean ownModel = JutsuModelFrames.isWorldModel(visual.model());
        items.renderStatic(
                frames.frame(visual.model(),
                        visual.firstFrame() + ProjectileAnimation.placedFrameIndex(visual.tickCount, visual.lifetime(), anim.frames(),
                                anim.frameTicks(), visual.introFrames(), visual.outroFrames())),
                ItemDisplayContext.GROUND, visual.usesWorldLight() ? visual.visibleLight(packedLight)
                        : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                ownModel ? new UnshadedBuffers(buffers) : buffers, visual.level(), visual.getId());
        poseStack.popPose();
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
