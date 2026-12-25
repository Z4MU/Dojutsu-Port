package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.susanoo.SusanooArm;
import com.zamu.dojutsu.domain.susanoo.SusanooPalette;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import com.zamu.dojutsu.domain.susanoo.SusanooStance;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Dibuja el Susanoo sobre quien lo lleva (DJT-524). <b>Solo cliente.</b> */
final class SusanooRenderer {

    /** A que altura va el centro de cada modelo: las costillas y las llamas tienen los pies en Y -12, y el torax, en -16. */
    private static final float FEET = 20.0F / 16.0F;
    private static final float CHEST = 24.0F / 16.0F;
    private static final float SKULL = 3.2F;

    /** Los hombros, lo que hay de ahi al codo, y lo que queda el centro de los dos tramos por debajo de donde se doblan. */
    private static final float SHOULDER_SIDE = 1.28F;
    private static final float SHOULDER_HEIGHT = 2.78F;
    private static final float SHOULDER_BACK = 0.1F;
    private static final float UPPER_ARM = 17.0F / 16.0F;
    private static final float ARM_CENTRE = 18.0F / 16.0F;

    /** Cuanto mas grandes son las llamas del esqueleto que las de las costillas. */
    private static final float SKELETON_FLAME_WIDTH = 0.45F;
    private static final float SKELETON_FLAME_HEIGHT = 0.5F;

    private static final float FLAME_BLOCKS = 32.0F;
    private static final int FLAMES_AT_ONCE = 8;
    private static final int FLAME_FRAMES = 4;
    private static final int FLAME_FRAME_TICKS = 3;

    /** El borde por donde va apareciendo. */
    private static final int LIT = 0xFFE27A;

    private static final float CROUCH = 0.2F;

    /** Lo que hay de los pies de quien monta a su cintura. */
    private static final float WAIST = 0.55F;

    /** Lo que se echan atras las llamas al correr, en grados. */
    private static final float FLAME_LEAN = 14.0F;

    private final ItemStack ribs = EyeModels.of("susanoo_ribs"); // fotograma 0, el hueso; 1, su borde
    private final ItemStack flames = EyeModels.of("susanoo_flames");
    private final ItemStack chest = EyeModels.of("susanoo_spine"); // igual
    private final ItemStack skull = EyeModels.of("susanoo_skull"); // igual, y 2, los ojos
    private final ItemStack arm = EyeModels.of("susanoo_arm"); // 0 y 1, del hombro al codo; 2 y 3, del codo a la mano, el izquierdo; 4 y 5, el derecho
    private final JutsuModelFrames frames = new JutsuModelFrames();
    private final SusanooMotion motion = new SusanooMotion();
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
        float skeleton = look.skeleton(time, partialTick);
        float gone = look.gone(time, partialTick);
        if (grown <= 0.0F || gone >= 1.0F) {
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        float age = visual.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot)));
        float height = SusanooReveal.RIBS_TOP + (SusanooReveal.SKELETON_TOP - SusanooReveal.RIBS_TOP) * skeleton;
        SusanooStance stance = motion.of(visual, host, height, partialTick);
        lean(host, partialTick, poseStack);
        poseStack.translate(0.0F, WAIST * stance.riding() - CROUCH * stance.crossed(), 0.0F);
        float size = host.getScale() * stance.size() * (1.0F + 0.008F * Mth.sin(age * 0.09F)); // como si respirara
        poseStack.scale(size, size, size);
        Vector3f feet = poseStack.last().pose().transformPosition(new Vector3f());
        Vector3f up = poseStack.last().pose().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
        float consumed = SusanooReveal.front(gone, skeleton > 0.0F ? SusanooReveal.SKELETON_TOP : SusanooReveal.RIBS_TOP);
        float raised = SusanooReveal.front(skeleton, SusanooReveal.SKELETON_TOP);
        // Al salir el esqueleto, las costillas se van por donde el va llegando.
        SusanooBuffers bone = new SusanooBuffers(buffers, look.rgb(), LIT, 1.0F, SusanooReveal.front(grown, SusanooReveal.RIBS_TOP),
                Math.max(consumed, raised), feet, up.div(up.lengthSquared()), ownEyes ? camera : null);
        float speed = Math.min(1.0F, host.walkAnimation.speed(partialTick)) * (1.0F - stance.tucked());
        if (!ownEyes && hasFlames(visual, camera.getPosition())) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(-FLAME_LEAN * speed));
            drawFlames(visual, look.stage(), skeleton, (int) (time / FLAME_FRAME_TICKS % FLAME_FRAMES), poseStack,
                    bone.between(skeleton > 0.0F ? Float.MAX_VALUE : bone.formed(), consumed).tinted(SusanooPalette.mix(look.rgb(), 0xFFFFFF, 0.25F)),
                    gone > 0.0F ? gone : grown < 1.0F ? grown : skeleton);
            poseStack.popPose();
        }
        if (skeleton < 1.0F) {
            drawBones(ribs, 0, visual, look, poseStack, bone, FEET);
        }
        if (skeleton > 0.0F) {
            float step = host.walkAnimation.position(partialTick) * 0.33F; // mas lento que quien lo lleva: es enorme
            float swing = 7.0F * speed * (1.0F - stance.crossed()) * Mth.cos(step);
            drawSkeleton(visual, look, stance, age, swing, poseStack, bone.between(raised, consumed));
        }
        poseStack.popPose();
    }

    private void drawSkeleton(JutsuVisual visual, SusanooLook look, SusanooStance stance, float age, float swing, PoseStack poseStack,
            SusanooBuffers bone) {
        drawBones(chest, 0, visual, look, poseStack, bone, CHEST);
        for (int side = 0; side < 2; side++) {
            SusanooArm pose = SusanooArm.of(stance, side == 0);
            int out = side == 0 ? 1 : -1;
            poseStack.pushPose();
            poseStack.translate(out * SHOULDER_SIDE, SHOULDER_HEIGHT, -SHOULDER_BACK);
            poseStack.mulPose(Axis.XP.rotationDegrees(1.5F * Mth.sin(age * 0.09F + side) + out * swing));
            Quaternionf upper = Axis.ZP.rotationDegrees(out * pose.out()).mul(Axis.XP.rotationDegrees(-pose.forward()));
            poseStack.pushPose();
            poseStack.mulPose(upper);
            drawBones(arm, 0, visual, look, poseStack, bone, -ARM_CENTRE);
            poseStack.popPose();
            Vector3f elbow = upper.transform(new Vector3f(0.0F, -UPPER_ARM, 0.0F));
            poseStack.translate(elbow.x, elbow.y, elbow.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-out * pose.inward()));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pose.lift()));
            poseStack.mulPose(Axis.YP.rotationDegrees(out * pose.roll()));
            drawBones(arm, 2 + 2 * side, visual, look, poseStack, bone, -ARM_CENTRE);
            poseStack.popPose();
        }
        drawBones(skull, 0, visual, look, poseStack, bone, SKULL);
        if (bone.own() == null) {
            poseStack.pushPose();
            poseStack.translate(0.0F, SKULL, 0.0F);
            draw(frames.frame(skull, 2), visual, poseStack, bone.tinted(SusanooPalette.mix(look.rgb(), 0xFFFFFF, 0.8F)));
            poseStack.popPose();
        }
    }

    /** Una pieza y su borde, que es el fotograma siguiente. */
    private void drawBones(ItemStack model, int frame, JutsuVisual visual, SusanooLook look, PoseStack poseStack, SusanooBuffers bone, float height) {
        poseStack.pushPose();
        poseStack.translate(0.0F, height, 0.0F);
        draw(frames.frame(model, frame), visual, poseStack, bone);
        if (bone.own() == null) { // desde dentro, un contorno marcado estorba
            draw(frames.frame(model, frame + 1), visual, poseStack, bone.tinted(look.rim()));
        }
        poseStack.popPose();
    }

    /**
     * Las llamas de la espalda: una capa hasta el esqueleto, y otra mas, algo girada y mayor, por cada etapa a partir de la 3. Mientras
     * algo se forma o se consume hay ademas una llamarada a los pies.
     *
     * @param part que parte lleva hecha lo que este cambiando
     */
    private void drawFlames(JutsuVisual visual, int stage, float skeleton, int frame, PoseStack poseStack, SusanooBuffers fire, float part) {
        float wide = 1.0F + SKELETON_FLAME_WIDTH * skeleton;
        float tall = 1.0F + SKELETON_FLAME_HEIGHT * skeleton;
        for (int layer = 0; layer <= Math.max(0, stage - SusanooLook.SKELETON); layer++) {
            float more = layer * 0.06F * skeleton;
            float turn = (layer % 2 == 0 ? -11.0F : 11.0F) * ((layer + 1) / 2);
            drawFlame(visual, frame + layer, turn, wide + more, tall + more, poseStack, fire);
        }
        if (part > 0.0F && part < 1.0F) {
            SusanooBuffers flare = fire.whole(Math.min(1.0F, part * 5.0F) * (1.0F - part) * 2.4F);
            for (int side = 0; side < 2; side++) {
                drawFlame(visual, frame + 2 * side + 1, 180.0F * side, wide * 1.05F, tall * (0.35F + 0.35F * part), poseStack, flare);
            }
        }
    }

    private void drawFlame(JutsuVisual visual, int frame, float turn, float wide, float tall, PoseStack poseStack, SusanooBuffers fire) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        poseStack.scale(wide, tall, wide);
        poseStack.translate(0.0F, FEET, 0.0F);
        draw(frames.frame(flames, frame % FLAME_FRAMES), visual, poseStack, fire);
        poseStack.popPose();
    }

    private void draw(ItemStack model, JutsuVisual visual, PoseStack poseStack, MultiBufferSource buffers) {
        items.renderStatic(model, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffers, visual.level(),
                visual.getId());
    }

    /** Se tumba con el cuerpo al nadar y al planear. */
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
