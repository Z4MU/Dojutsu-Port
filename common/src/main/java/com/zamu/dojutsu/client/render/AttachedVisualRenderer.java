package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.client.ClientAttachedVisuals;
import com.zamu.dojutsu.entity.CasterPose;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.jutsu.effect.AttachedVisual;
import com.zamu.dojutsu.jutsu.effect.AttachmentBook;
import com.zamu.dojutsu.jutsu.effect.VfxAttach;
import com.zamu.dojutsu.jutsu.effect.VfxPlacement;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que comparten las tres formas de ver un visual pegado (F11/DJT-249): el modelo, que dibujan la capa del jugador
 * en tercera persona y la mano en primera, y las particulas, que suelta el tick. <b>Solo cliente.</b>
 */
public final class AttachedVisualRenderer {

    private static final JutsuModelFrames FRAMES = new JutsuModelFrames();

    /** Particulas por tick en la mano: pocas y concentradas, para que se lean como una bola. */
    private static final int HAND_PARTICLES = 2;
    /** Por debajo de esto, en bloques por tick, se esta quieto. */
    private static final double MOVING_BLOCKS = 0.05D;

    private AttachedVisualRenderer() {
    }

    /** Engancha el reloj y las particulas al tick de cliente. */
    public static void register() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            if (minecraft.level == null || minecraft.isPaused()) {
                return;
            }
            ClientAttachedVisuals.tick();
            if (!ClientAttachedVisuals.isEmpty()) {
                minecraft.level.players().forEach(player -> emitParticles(minecraft, player));
            }
        });
    }

    /**
     * Dibuja el modelo de un visual en el origen actual, con +Y hacia arriba. Con la misma animacion que un proyectil,
     * salvo el crecimiento al salir: aqui no hay camara que esquivar, asi que se forma desde el primer tick.
     */
    static void drawModel(AttachmentBook.Entry<AttachedVisual> entry, AbstractClientPlayer player, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers) {
        AttachedVisual visual = entry.value();
        if (visual.model().isEmpty()) {
            return;
        }
        ProjectileAnimationSpec anim = visual.animation();
        int age = ClientAttachedVisuals.age(entry);
        float time = age + partialTick;
        float scale = visual.placement().scale() * ProjectileAnimation.pulseScale(time, anim.pulseAmplitude(), anim.pulseRate())
                * ProjectileAnimation.spawnScale(time + ProjectileAnimation.GROW_START_TICKS, anim.overshoot());
        if (scale <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        // En el cuerpo gira alrededor del jugador; en la mano, sobre el eje que sale de la palma.
        Axis axis = visual.attach() == VfxAttach.BODY ? Axis.YP : Axis.ZP;
        poseStack.mulPose(axis.rotationDegrees(ProjectileAnimation.rollDegrees(time, anim.spinDegreesPerTick())));
        poseStack.scale(scale, scale, scale * visual.placement().lookLength().orElse(1.0F));
        Minecraft.getInstance().getItemRenderer().renderStatic(
                FRAMES.frame(visual.model(), ProjectileAnimation.frameIndex(age, anim.frames(), anim.frameTicks())),
                ItemDisplayContext.GROUND, visual.placement().lookLength().isPresent()
                        ? LevelRenderer.getLightColor(player.level(), BlockPos.containing(player.getEyePosition(partialTick)))
                        : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                JutsuModelFrames.isWorldModel(visual.model()) ? new UnshadedBuffers(buffers) : buffers,
                player.level(), player.getId());
        poseStack.popPose();
    }

    /**
     * El visual de la mano en primera persona. Lo llama cada loader justo antes de dibujar esa mano, con la matriz en
     * la camara: X a la derecha, Y arriba y Z hacia atras.
     */
    public static void renderFirstPerson(InteractionHand hand, float equipProgress, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (hand != InteractionHand.MAIN_HAND || player == null || ClientAttachedVisuals.isEmpty()) {
            return;
        }
        for (AttachmentBook.Entry<AttachedVisual> entry : ClientAttachedVisuals.of(player.getUUID())) {
            if (entry.value().attach() == VfxAttach.HAND) {
                poseStack.pushPose();
                poseStack.translate(0.5D * side(player), -0.3D - equipProgress * 0.6D, -0.85D);
                poseStack.scale(0.5F, 0.5F, 0.5F); // tan cerca de la camara, a tamano real taparia la vista
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F)); // la nariz del modelo (+Z) hacia delante
                drawModel(entry, player, partialTick, poseStack, buffers);
                poseStack.popPose();
            }
        }
    }

    /**
     * Si ese brazo lleva un modelo de jutsu en la mano (F11/DJT-309): mientras dure, no se dibuja el objeto que sujeta,
     * que asomaria por el centro. Solo se deja de ver: el jugador lo sigue teniendo. Lo preguntan los mixins de cada
     * loader, en primera y en tercera persona.
     */
    public static boolean hidesItem(LivingEntity holder, HumanoidArm arm) {
        if (CasterPose.of(holder.getId(), holder.level().getGameTime()) == CasterPose.CLASP) {
            return true; // con las palmas juntas ante el pecho, lo que sujete taparia la cara (DJT-429)
        }
        return !ClientAttachedVisuals.isEmpty() && holder instanceof AbstractClientPlayer && arm == holder.getMainArm()
                && ClientAttachedVisuals.of(holder.getUUID()).stream().map(AttachmentBook.Entry::value)
                        .anyMatch(visual -> visual.attach() == VfxAttach.HAND && !visual.model().isEmpty());
    }

    /**
     * Deja quieto el brazo que sostiene un jutsu, si la tecnica lo pide con {@code "vfxArmPitch"} (F11/DJT-309). Lo llaman
     * los mixins de cada loader al acabar la pose del cuerpo; la manga, la armadura y el modelo copian ese brazo.
     */
    public static void poseArm(LivingEntity holder, HumanoidModel<?> model) {
        poseCaster(holder, model);
        if (ClientAttachedVisuals.isEmpty() || !(holder instanceof AbstractClientPlayer)) {
            return;
        }
        for (AttachmentBook.Entry<AttachedVisual> entry : ClientAttachedVisuals.of(holder.getUUID())) {
            if (entry.value().placement().lookLength().isPresent()) {
                (holder.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm)
                        .setRotation(model.head.xRot - Mth.HALF_PI, model.head.yRot, 0.0F);
            }
            if (entry.value().attach() == VfxAttach.HAND && entry.value().placement().armPitch().isPresent()) {
                ModelPart arm = holder.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                arm.setRotation(-entry.value().placement().armPitch().get() * Mth.DEG_TO_RAD, 0.0F, 0.0F);
            }
        }
    }

    /** La palma al frente o los brazos en cruz de Shinra Tensei y Preta (DJT-501). */
    private static void poseCaster(LivingEntity holder, HumanoidModel<?> model) {
        CasterPose pose = CasterPose.of(holder.getId(), holder.level().getGameTime());
        if (pose == CasterPose.PALM) {
            boolean right = holder.getMainArm() == HumanoidArm.RIGHT;
            (right ? model.rightArm : model.leftArm).setRotation(model.head.xRot - Mth.HALF_PI, model.head.yRot, 0.0F);
        } else if (pose == CasterPose.CROSS) {
            model.rightArm.setRotation(0.0F, 0.0F, Mth.HALF_PI);
            model.leftArm.setRotation(0.0F, 0.0F, -Mth.HALF_PI);
        } else if (pose == CasterPose.CLASP) {
            model.rightArm.setRotation(-1.25F, -0.55F, 0.0F);
            model.leftArm.setRotation(-1.25F, 0.55F, 0.0F);
        } else if (pose == CasterPose.RAISE) {
            (holder.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm).setRotation(-2.85F, 0.0F, 0.0F);
        }
    }

    /** Cuanto sube quien lanza la grande, solo en el dibujo. Lo llaman los mixins de cada loader. */
    public static Vec3 lift(LivingEntity holder, float partialTick, Vec3 offset) {
        float up = CasterPose.lift(holder.getId(), holder.level().getGameTime(), partialTick);
        return up <= 0.0F ? offset : offset.add(0.0D, up, 0.0D);
    }

    private static void emitParticles(Minecraft minecraft, AbstractClientPlayer player) {
        if (player.isInvisible() || player.isSpectator()) {
            return;
        }
        boolean ownEyes = player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        for (AttachmentBook.Entry<AttachedVisual> entry : ClientAttachedVisuals.of(player.getUUID())) {
            ParticleOptions particle = particle(entry.value().particle());
            if (particle == null) {
                continue;
            }
            if (entry.value().attach() == VfxAttach.HAND) {
                emitAtHand(minecraft, player, particle, ownEyes);
            } else if (entry.value().placement().ownView().isPresent()) {
                if (ownEyes) {
                    emitAhead(minecraft.level, player, particle, entry.value().placement().ownView().get());
                }
            } else {
                emitAroundBody(minecraft.level, player, particle, ownEyes);
            }
        }
    }

    private static void emitAtHand(Minecraft minecraft, AbstractClientPlayer player, ParticleOptions particle,
            boolean ownEyes) {
        Vec3 hand;
        if (ownEyes) {
            Camera camera = minecraft.gameRenderer.getMainCamera();
            Vec3 left = new Vec3(camera.getLeftVector());
            hand = camera.getPosition().add(new Vec3(camera.getLookVector()).scale(0.9D))
                    .add(left.scale(-0.5D * side(player))).add(new Vec3(camera.getUpVector()).scale(-0.35D));
        } else {
            hand = AttachmentAnchors.hand(player.position(), player.yBodyRot, player.isCrouching(), side(player));
        }
        RandomSource random = player.getRandom();
        double spread = ownEyes ? 0.04D : 0.09D;
        Vec3 motion = player.position().subtract(player.xo, player.yo, player.zo); // sigue a quien corre
        for (int i = 0; i < HAND_PARTICLES; i++) {
            minecraft.level.addParticle(particle, hand.x + motion.x + random.nextGaussian() * spread,
                    hand.y + motion.y + random.nextGaussian() * spread,
                    hand.z + motion.z + random.nextGaussian() * spread, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void emitAroundBody(ClientLevel level, AbstractClientPlayer player, ParticleOptions particle,
            boolean ownEyes) {
        RandomSource random = player.getRandom();
        // En primera persona, solo por debajo de la vista: una llama junto a la camara tapa media pantalla (DJT-246).
        double height = ownEyes ? player.getEyeHeight() * 0.5D : player.getBbHeight();
        for (int i = 0; i < 2; i++) {
            Vec3 at = AttachmentAnchors.around(player.position(), random.nextDouble() * Math.PI * 2.0D,
                    random.nextDouble() * height);
            level.addParticle(particle, at.x, at.y, at.z, 0.0D, 0.03D, 0.0D);
        }
    }

    /** Pocas, delante de las piernas y a su paso: pegadas al cuerpo quedarian fuera de la vista (F11/DJT-338). */
    private static void emitAhead(ClientLevel level, AbstractClientPlayer player, ParticleOptions particle,
            VfxPlacement.OwnView view) {
        Vec3 motion = player.position().subtract(player.xo, player.yo, player.zo);
        if (view.onlyMoving() && motion.horizontalDistance() < MOVING_BLOCKS) {
            return;
        }
        RandomSource random = player.getRandom();
        int count = (int) view.density() + (random.nextFloat() < view.density() % 1.0F ? 1 : 0);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        for (int i = 0; i < count; i++) {
            double side = (random.nextBoolean() ? 1.0D : -1.0D) * (0.5D + random.nextDouble() * 0.6D);
            Vec3 at = player.position().add(motion).add(ahead.scale(1.6D + random.nextDouble() * 0.8D))
                    .add(-ahead.z * side, random.nextDouble() * 0.7D, ahead.x * side);
            level.addParticle(particle, at.x, at.y, at.z, motion.x, 0.0D, motion.z);
        }
    }

    /** 1 si la mano principal es la derecha, -1 si es la izquierda. */
    static int side(AbstractClientPlayer player) {
        return player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
    }

    private static ParticleOptions particle(String id) {
        ResourceLocation location = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        return location != null && BuiltInRegistries.PARTICLE_TYPE.get(location) instanceof ParticleOptions options
                ? options : null;
    }
}
