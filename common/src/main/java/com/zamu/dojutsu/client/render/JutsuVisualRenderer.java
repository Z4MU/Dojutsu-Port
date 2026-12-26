package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.eye.FlameFit;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.ShellLook;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Dibuja los modelos de jutsu colocados en el mundo (F11/DJT-303). <b>Solo cliente.</b> */
public final class JutsuVisualRenderer extends EntityRenderer<JutsuVisual> {

    /** Quien arde la ve en primera persona mas baja, para que no le tape la vista. */
    private static final float OWN_EYES_HEIGHT = 0.88F;

    /** A menos de estos bloques de la camara no se ve lo que se aparta de ella, y tarda estos otros en llegar a su tamano. */
    private static final float NEAR_GONE = 0.7F;
    private static final float NEAR_FADE = 0.8F;

    /** Lo que va encima de una cabeza: ancho segun el del cuerpo, y cuanto sube sin nombre y con el. */
    private static final float ABOVE_WIDTH = 1.5F;
    private static final float ABOVE_MIN = 0.8F;
    private static final float ABOVE_MAX = 3.0F;
    private static final float ABOVE_HEAD = 0.25F;
    private static final float ABOVE_NAME = 0.6F;
    /** Los grados con los que se le ve la cara de abajo. */
    private static final float ABOVE_SEEN = 35.0F;

    private final ItemRenderer items;
    private final SusanooRenderer susanoo;
    private final JutsuModelFrames frames = new JutsuModelFrames();

    /** El cuello de Preta: lo que mide su modelo y a cuanto del pecho acaba. Fotograma 0, la luz; 1, el borde de color. */
    private final ItemStack neckModel = EyeModels.of("preta_neck");
    private static final float NECK_LENGTH = 3.0F;
    private static final float NECK_END = 0.45F;
    private final JutsuModelFrames neck = new JutsuModelFrames();

    public JutsuVisualRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
        this.susanoo = new SusanooRenderer(items);
    }

    @Override
    public void render(JutsuVisual visual, float entityYaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (visual.model().isEmpty() || minecraft.options.getCameraType().isFirstPerson()
                && visual.isHiddenFrom(minecraft.getCameraEntity())) {
            return;
        }
        if (visual.isSusanoo()) {
            LivingEntity host = visual.host();
            if (host != null && !host.isSpectator()) {
                poseStack.pushPose();
                moveToHost(visual, host, partialTick, poseStack);
                susanoo.draw(visual, host, partialTick, poseStack);
                poseStack.popPose();
            }
            return;
        }
        if (visual.isShell()) {
            drawShell(visual, partialTick, poseStack, buffers);
            return;
        }
        if (visual.isRocks()) {
            RockSwarmRenderer.draw(visual, partialTick, poseStack, buffers, packedLight, items, frames, entityRenderDispatcher.camera.getPosition());
            return;
        }
        if (visual.isSwallowed()) {
            drawSwallowed(visual, partialTick, poseStack, buffers);
            return;
        }
        if (visual.follows()) {
            renderOnHost(visual, partialTick, poseStack, buffers);
            return;
        }
        if (visual.stands()) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-visual.getYRot()));
            drawStanding(visual, visual.fit(null), 1.0F, partialTick, poseStack, buffers, LightTexture.FULL_BRIGHT);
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
        if (visual.travels()) {
            Vec3 left = visual.tripLeft(age);
            poseStack.translate(left.x, left.y, left.z);
            scale *= visual.tripSize(age);
        }
        if (visual.isWheel()) {
            poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
            poseStack.mulPose(Axis.ZP.rotationDegrees(visual.wheelDegrees(age)));
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(
                    -(visual.facesViewer() ? yawToViewer(visual) : visual.getYRot()) + ProjectileAnimation.rollDegrees(age, anim.spinDegreesPerTick())));
            poseStack.mulPose(Axis.XP.rotationDegrees(visual.getXRot())); // lo que se clava inclinado (DJT-512)
        }
        poseStack.scale(scale, scale, scale);
        boolean ownModel = JutsuModelFrames.isWorldModel(visual.model());
        items.renderStatic(
                frames.frame(visual.model(),
                        visual.holdsFrame() ? visual.heldFrame() : visual.firstFrame() + visual.ordered(visual.playsOnce()
                        ? ProjectileAnimation.onceFrameIndex(visual.tickCount, anim.frames(), anim.frameTicks())
                        : ProjectileAnimation.placedFrameIndex(visual.tickCount, visual.lifetime(),
                                anim.frames(), anim.frameTicks(), visual.introFrames(), visual.outroFrames()))),
                ItemDisplayContext.GROUND, visual.usesWorldLight() ? visual.visibleLight(packedLight)
                        : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                ownModel ? new UnshadedBuffers(buffers) : buffers, visual.level(), visual.getId());
        poseStack.popPose();
    }

    /** Una burbuja (DJT-501): con centro donde este el dibujo, o a media altura de quien sigue. Su escala es su radio en bloques. */
    private void drawShell(JutsuVisual visual, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        LivingEntity host = visual.host();
        if (visual.follows() && (host == null || host.isSpectator())) {
            return;
        }
        ShellLook look = visual.shellLook();
        float age = visual.tickCount + partialTick;
        float strength = look.strength(age, visual.lifetime());
        float radius = visual.scale() * visual.waveSize(age) * visual.standing(partialTick);
        if (strength <= 0.01F || radius <= 0.02F) {
            return;
        }
        poseStack.pushPose();
        if (host != null) {
            moveToHost(visual, host, partialTick, poseStack);
            poseStack.translate(0.0F, host.getBbHeight() / 2.0F, 0.0F);
        }
        Vector3f centre = poseStack.last().pose().transformPosition(new Vector3f());
        poseStack.scale(radius, radius, radius);
        items.renderStatic(visual.model(), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                new ShellBuffers(buffers, look, strength, centre, radius, true), visual.level(), visual.getId());
        poseStack.popPose();
    }

    /**
     * Un jutsu que entra en Preta (DJT-504): se acerca encogiendo, y entre el y quien se lo traga hay un cuello, blanco por dentro y
     * del color del jutsu por fuera. El modelo del cuello mide tres bloques de largo, con la boca ancha en -Z.
     */
    private void drawSwallowed(JutsuVisual visual, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        LivingEntity eater = visual.eater();
        if (eater == null) {
            return;
        }
        float part = Mth.clamp((visual.tickCount + partialTick) / visual.lifetime(), 0.0F, 1.0F);
        Vector3f heart = eater.getPosition(partialTick).add(0.0D, eater.getBbHeight() * 0.55D, 0.0D).subtract(visual.position()).toVector3f();
        float distance = heart.length();
        if (part >= 1.0F || distance < NECK_END + 0.1F) {
            return;
        }
        Vector3f into = new Vector3f(heart).div(distance);
        Vector3f mouth = new Vector3f(into).mul((distance - NECK_END) * part * part); // por donde va el jutsu
        Vector3f end = new Vector3f(into).mul(distance - NECK_END);
        float size = 1.0F - part;
        poseStack.pushPose();
        Vector3f middle = new Vector3f(mouth).add(end).div(2.0F);
        poseStack.translate(middle.x, middle.y, middle.z);
        poseStack.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, 1.0F), into));
        float open = Math.min(1.0F, part * 4.0F) * (0.35F + 0.65F * size); // se abre deprisa y se cierra al acabar
        poseStack.scale(open, open, mouth.distance(end) / NECK_LENGTH);
        for (int layer = 0; layer < 2; layer++) {
            ShellLook look = new ShellLook(layer == 0 ? 0xFFFFFF : visual.neckTint(), 1.0F, 1.0F, 0, 0);
            items.renderStatic(neck.frame(neckModel, layer), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                    new ShellBuffers(buffers, look, Math.min(1.0F, size * 2.0F), new Vector3f(), 0.0F, false), visual.level(), visual.getId());
        }
        poseStack.popPose();
        if (!visual.isOnlyNeck()) {
            poseStack.pushPose();
            poseStack.translate(mouth.x, mouth.y, mouth.z);
            poseStack.mulPose(JutsuModelFrames.isWorldModel(visual.model()) ? new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, 1.0F), into)
                    : entityRenderDispatcher.cameraOrientation());
            float scale = visual.scale() * size;
            poseStack.scale(scale, scale, scale);
            items.renderStatic(visual.model(), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                    new UnshadedBuffers(buffers), visual.level(), visual.getId());
            poseStack.popPose();
        }
    }

    /** De donde esta el dibujo, que llega con retraso, a donde se ve a quien sigue. */
    private static void moveToHost(JutsuVisual visual, LivingEntity host, float partialTick, PoseStack poseStack) {
        poseStack.translate(Mth.lerp(partialTick, host.xOld, host.getX()) - Mth.lerp(partialTick, visual.xOld, visual.getX()),
                Mth.lerp(partialTick, host.yOld, host.getY()) - Mth.lerp(partialTick, visual.yOld, visual.getY()),
                Mth.lerp(partialTick, host.zOld, host.getZ()) - Mth.lerp(partialTick, visual.zOld, visual.getZ()));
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
        if (visual.hoversAbove() && (ownEyes || host.isInvisible())) {
            return;
        }
        poseStack.pushPose();
        moveToHost(visual, host, partialTick, poseStack);
        if (visual.hoversAbove()) {
            drawAbove(visual, host, partialTick, poseStack, buffers);
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot)));
            drawStanding(visual, visual.fit(host), ownEyes ? OWN_EYES_HEIGHT : 1.0F, partialTick, poseStack, buffers,
                    visual.usesWorldLight() ? entityRenderDispatcher.getPackedLightCoords(host, partialTick) : LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    /**
     * Un dibujo tumbado encima de la cabeza (DJT-395), por encima del nombre si lo lleva. Se inclina un poco hacia quien lo
     * mira, porque de canto seria una raya.
     */
    private void drawAbove(JutsuVisual visual, LivingEntity host, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        float size = Mth.clamp(host.getBbWidth() * ABOVE_WIDTH, ABOVE_MIN, ABOVE_MAX);
        float height = host.getBbHeight() + (host instanceof Player || host.hasCustomName() ? ABOVE_NAME : ABOVE_HEAD) + size * 0.2F;
        Vec3 camera = entityRenderDispatcher.camera.getPosition();
        double dx = camera.x - host.getX();
        double dz = camera.z - host.getZ();
        float up = (float) Math.toDegrees(Math.atan2(camera.y - host.getY() - height, Math.sqrt(dx * dx + dz * dz)));
        ProjectileAnimationSpec anim = visual.animation();
        poseStack.translate(0.0F, height, 0.0F);
        poseStack.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.clamp(ABOVE_SEEN + up, 10.0F, 45.0F)));
        poseStack.mulPose(Axis.YP.rotationDegrees(ProjectileAnimation.rollDegrees(visual.tickCount + partialTick, anim.spinDegreesPerTick())));
        float scale = size * visual.standing(partialTick);
        poseStack.scale(scale, scale, scale);
        items.renderStatic(visual.model(), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                new UnshadedBuffers(buffers), visual.level(), visual.getId());
    }

    /** El modelo apoyado en el suelo, estirado y con la altura que le toque. */
    private void drawStanding(JutsuVisual visual, FlameFit fit, float height, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        float standing = visual.standing(partialTick);
        if (standing <= 0.02F) {
            return;
        }
        float thick = 0.6F + 0.4F * standing; // al menguar tambien se estrecha
        poseStack.scale(fit.side() * thick, fit.up() * standing * height, fit.front() * thick);
        poseStack.translate(0.0F, 1.0F, 0.0F);
        ProjectileAnimationSpec anim = visual.animation();
        int frame = visual.holdsFrame() ? visual.heldFrame()
                : visual.playsOnce() ? ProjectileAnimation.onceFrameIndex(visual.tickCount, anim.frames(), anim.frameTicks())
                : ProjectileAnimation.frameIndex(visual.tickCount, anim.frames(), anim.frameTicks());
        items.renderStatic(frames.frame(visual.model(), frame), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, poseStack,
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
    protected int getSkyLightLevel(JutsuVisual visual, BlockPos pos) {
        return super.getSkyLightLevel(visual, outOfBlock(visual, pos));
    }

    @Override
    protected int getBlockLightLevel(JutsuVisual visual, BlockPos pos) {
        return super.getBlockLightLevel(visual, outOfBlock(visual, pos));
    }

    /** Lo que nace dentro de un bloque ya puesto toma la luz de encima: dentro no hay, y los trozos salian negros (DJT-409). */
    private static BlockPos outOfBlock(JutsuVisual visual, BlockPos pos) {
        return visual.level().getBlockState(pos).isSolidRender(visual.level(), pos) ? pos.above() : pos;
    }

    @Override
    public ResourceLocation getTextureLocation(JutsuVisual visual) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
