package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.susanoo.SusanooPalette;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.SusanooLook;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dibuja el Susanoo sobre quien lo lleva (DJT-524). <b>Solo cliente.</b> */
final class SusanooRenderer {

    /** Los modelos tienen los pies en Y -12. */
    private static final float FEET = 20.0F / 16.0F;

    private static final float FLAME_BLOCKS = 32.0F;
    private static final int FLAMES_AT_ONCE = 8;
    private static final int FLAME_FRAMES = 4;
    private static final int FLAME_FRAME_TICKS = 3;

    /** El borde por donde va apareciendo. */
    private static final int LIT = 0xFFE27A;

    private static final float CROUCH = 0.2F;

    private final ItemStack ribs = EyeModels.of("susanoo_ribs"); // fotograma 0, el hueso; 1, su borde
    private final ItemStack flames = EyeModels.of("susanoo_flames");
    private final JutsuModelFrames ribFrames = new JutsuModelFrames();
    private final JutsuModelFrames flameFrames = new JutsuModelFrames();
    private final ItemRenderer items;

    /** Hasta que distancia, al cuadrado, llevan llamas; se mira una vez por tick. */
    private double flameReach;
    private long flameTick = Long.MIN_VALUE;

    SusanooRenderer(ItemRenderer items) {
        this.items = items;
    }

    /** Con el origen en los pies de {@code host}. */
    void draw(JutsuVisual visual, LivingEntity host, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean ownEyes = host == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        if (!host.isAlive() || ownEyes && (host.isVisuallySwimming() || host.isFallFlying())) {
            return;
        }
        long time = visual.level().getGameTime();
        SusanooLook look = visual.susanooLook();
        float grown = look.grown(time, partialTick);
        float gone = look.gone(time, partialTick);
        if (grown <= 0.0F || gone >= 1.0F) {
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot)));
        lean(host, partialTick, poseStack);
        float breath = 1.0F + 0.008F * Mth.sin((visual.tickCount + partialTick) * 0.09F);
        poseStack.scale(host.getScale() * breath, host.getScale() * breath, host.getScale() * breath);
        Vector3f feet = poseStack.last().pose().transformPosition(new Vector3f());
        Vector3f up = poseStack.last().pose().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
        SusanooBuffers bone = new SusanooBuffers(buffers, look.rgb(), LIT, 1.0F, grown, gone, feet, up.div(up.lengthSquared()), ownEyes ? camera : null);
        poseStack.pushPose();
        poseStack.translate(0.0F, FEET, 0.0F);
        if (!ownEyes && hasFlames(visual, camera.getPosition())) {
            int frame = (int) (time / FLAME_FRAME_TICKS % FLAME_FRAMES);
            SusanooBuffers fire = bone.tinted(SusanooPalette.mix(look.rgb(), 0xFFFFFF, 0.25F), 1.0F);
            draw(flameFrames.frame(flames, frame), visual, poseStack, fire);
            poseStack.popPose();
            poseStack.pushPose();
            flare(visual, frame, grown < 1.0F ? grown : gone, poseStack, fire);
            poseStack.translate(0.0F, FEET, 0.0F);
        }
        draw(ribFrames.frame(ribs, 0), visual, poseStack, bone);
        if (!ownEyes) { // desde dentro, un contorno marcado estorba
            draw(ribFrames.frame(ribs, 1), visual, poseStack, bone.tinted(look.rim(), 1.0F));
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    /** La llamarada de los pies, al encender y al apagar: las mismas llamas, bajas y por los dos lados. */
    private void flare(JutsuVisual visual, int frame, float part, PoseStack poseStack, SusanooBuffers fire) {
        float strength = Math.min(1.0F, part * 5.0F) * (1.0F - part) * 2.4F;
        if (part <= 0.0F || part >= 1.0F) {
            return;
        }
        for (int side = 0; side < 2; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F * side));
            poseStack.scale(1.05F, 0.35F + 0.35F * part, 1.05F);
            poseStack.translate(0.0F, FEET, 0.0F);
            draw(flameFrames.frame(flames, (frame + 2 * side + 1) % FLAME_FRAMES), visual, poseStack, fire.whole(strength));
            poseStack.popPose();
        }
    }

    private void draw(ItemStack model, JutsuVisual visual, PoseStack poseStack, MultiBufferSource buffers) {
        items.renderStatic(model, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffers, visual.level(),
                visual.getId());
    }

    /** Baja al agacharse y se tumba con el cuerpo al nadar y al planear. */
    private static void lean(LivingEntity host, float partialTick, PoseStack poseStack) {
        if (host.isFallFlying()) {
            float ticks = host.getFallFlyingTicks() + partialTick;
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.clamp(ticks * ticks / 100.0F, 0.0F, 1.0F) * (90.0F + host.getXRot())));
            return;
        }
        float swim = host.getSwimAmount(partialTick);
        if (swim > 0.0F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(swim * (host.isInWater() ? 90.0F + host.getXRot() : 90.0F)));
            if (host.isVisuallySwimming()) {
                poseStack.translate(0.0F, -1.0F, -0.3F);
            }
        } else if (host.isCrouching()) {
            poseStack.translate(0.0F, -CROUCH, 0.0F);
        }
    }

    /** Solo de cerca, y solo los mas cercanos si hay muchos. */
    private boolean hasFlames(JutsuVisual visual, Vec3 camera) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && flameTick != level.getGameTime()) {
            flameTick = level.getGameTime();
            double[] distances = new double[FLAMES_AT_ONCE + 1];
            Arrays.fill(distances, FLAME_BLOCKS * FLAME_BLOCKS);
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof JutsuVisual other && other.isSusanoo()) {
                    distances[FLAMES_AT_ONCE] = Math.min(FLAME_BLOCKS * FLAME_BLOCKS, reach(other, camera));
                    Arrays.sort(distances);
                }
            }
            flameReach = distances[FLAMES_AT_ONCE - 1];
        }
        return reach(visual, camera) <= flameReach;
    }

    private static double reach(JutsuVisual visual, Vec3 camera) {
        LivingEntity host = visual.host();
        return host == null ? Double.MAX_VALUE : host.distanceToSqr(camera);
    }
}
