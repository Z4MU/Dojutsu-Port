package com.zamu.dojutsu.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.susanoo.SusanooArm;
import com.zamu.dojutsu.domain.susanoo.SusanooGuardian;
import com.zamu.dojutsu.domain.susanoo.SusanooLimb;
import com.zamu.dojutsu.domain.susanoo.SusanooPalette;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import com.zamu.dojutsu.domain.susanoo.SusanooStance;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.SusanooLook;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Dibuja el Susanoo sobre quien lo lleva (DJT-524). <b>Solo cliente.</b> */
final class SusanooRenderer {

    /** A que altura va el centro de cada modelo: las costillas y las llamas tienen los pies en Y -12, y el torax, en -16. */
    private static final float FEET = 20.0F / 16.0F;
    private static final float CHEST = 24.0F / 16.0F;
    private static final float SKULL = 3.2F;

    /** Los hombros, lo que hay de ahi al codo, y lo que queda el centro de los dos tramos por debajo de donde se doblan. */
    static final float SHOULDER_SIDE = 1.28F;
    static final float SHOULDER_HEIGHT = 2.78F;
    static final float SHOULDER_BACK = 0.1F;
    private static final float UPPER_ARM = 17.0F / 16.0F;
    private static final float ARM_CENTRE = 18.0F / 16.0F;

    /** Cuanto mas grandes son las llamas del esqueleto que las de las costillas. */
    private static final float SKELETON_FLAME_WIDTH = 0.45F;
    private static final float SKELETON_FLAME_HEIGHT = 0.5F;
    private static final float LAYER_MORE = 0.06F;

    private static final float FLAME_BLOCKS = 32.0F;
    private static final int FLAMES_AT_ONCE = 8;
    private static final int FLAME_FRAMES = 4;
    private static final int FLAME_FRAME_TICKS = 3;

    /** Media altura del esqueleto. */
    private static final float MIDDLE = 2.0F;

    private static final float CROUCH = 0.2F;
    private static final float SHIELD_SLIDE = 1.1F;

    private static final Vector4f SHOULDERS = new Vector4f(SHOULDER_HEIGHT, -SHOULDER_BACK, 0.0F, 0.0F);

    /** Para lo que ya no cambia, que va igual a cualquier altura. */
    private static final Vector4f ANY_HEIGHT = new Vector4f();

    /** Los dos pares de brazos de los que van en malla, como se llaman en el modelo. */
    private static final String[] ARMS = {"sup", "inf"};

    /** Lo que hay de los pies de quien monta a su cintura. */
    private static final float WAIST = 0.55F;

    /** Lo que se echan atras las llamas al correr, en grados. */
    private static final float FLAME_LEAN = 14.0F;

    private final ItemStack ribs = EyeModels.of("susanoo_ribs"); // fotograma 0, el hueso; 1, su borde
    private final ItemStack flames = EyeModels.of("susanoo_flames");
    private final ItemStack chest = EyeModels.of("susanoo_spine"); // igual
    private final ItemStack skull = EyeModels.of("susanoo_skull"); // igual, y 2, los ojos
    private final ItemStack arm = EyeModels.of("susanoo_arm"); // 0 y 1, del hombro al codo; 2 y 3, del codo a la mano, el izquierdo; 4 y 5, el derecho
    private final Map<SusanooGuardian, SusanooModel> models = new EnumMap<>(SusanooGuardian.class);
    private final JutsuModelFrames frames = new JutsuModelFrames();
    private final SusanooMotion motion = new SusanooMotion();
    private final ItemRenderer items;

    /** Hasta que distancia, al cuadrado, llevan llamas; se mira una vez por tick. */
    private double flameReach;
    private long flameTick = Long.MIN_VALUE;

    SusanooRenderer(ItemRenderer items) {
        this.items = items;
        models.put(SusanooGuardian.ITACHI, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "itachi"));
        models.put(SusanooGuardian.ITACHI_ARMOUR, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "itachi_armour"));
        models.put(SusanooGuardian.SASUKE, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "sasuke"));
        models.put(SusanooGuardian.SASUKE_ARMOUR, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "sasuke_armour"));
        models.put(SusanooGuardian.MADARA, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "madara"));
        models.put(SusanooGuardian.MADARA_ARMOUR, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "madara_armour"));
        models.put(SusanooGuardian.SHISUI, SusanooModel.load(Minecraft.getInstance().getResourceManager(), "shisui"));
        SusanooMeshes.forget();
    }

    /** Con el origen en los pies de {@code host}. */
    void draw(JutsuVisual visual, LivingEntity host, float partialTick, PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean ownEyes = host == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        if (!host.isAlive() || ownEyes && (host.isVisuallySwimming() || host.isFallFlying())) {
            return;
        }
        boolean ownBack = host == minecraft.player && host == minecraft.getCameraEntity() && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
        long time = visual.level().getGameTime();
        SusanooLook look = visual.susanooLook();
        float grown = look.grown(time, partialTick);
        float skeleton = look.skeleton(time, partialTick);
        float guarded = look.guarded(time, partialTick);
        float gone = look.gone(time, partialTick);
        if (grown <= 0.0F || gone >= 1.0F) {
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        float age = visual.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot)));
        boolean isReplacing = look.former() != SusanooGuardian.NONE; // de un guardian a otro: el esqueleto ya no esta
        float before = isReplacing ? look.former().top() : Mth.lerp(skeleton, SusanooReveal.RIBS_TOP, SusanooReveal.SKELETON_TOP);
        float height = Mth.lerp(guarded, before, look.guardian().top());
        SusanooStance stance = motion.of(visual, host, look.guardian(), height, partialTick);
        lean(host, partialTick, poseStack);
        poseStack.translate(0.0F, WAIST * stance.riding() - CROUCH * stance.crossed(), 0.0F);
        float size = host.getScale() * stance.size() * (1.0F + 0.008F * Mth.sin(age * 0.09F)); // como si respirara
        poseStack.scale(size, size, size);
        float speed = Math.min(1.0F, host.walkAnimation.speed(partialTick)) * (1.0F - stance.tucked());
        float step = host.walkAnimation.position(partialTick) * 0.33F; // mas lento que quien lo lleva: es enorme
        float swing = 7.0F * speed * (1.0F - stance.crossed()) * Mth.cos(step);
        int flame = (int) (time / FLAME_FRAME_TICKS % FLAME_FRAMES);
        boolean burns = !ownEyes && hasFlames(visual, camera.getPosition());
        float consumed = SusanooReveal.front(gone, guarded > 0.0F ? look.guardian().revealTop() : skeleton > 0.0F ? SusanooReveal.SKELETON_TOP : SusanooReveal.RIBS_TOP);
        float raised = SusanooReveal.front(skeleton, SusanooReveal.SKELETON_TOP);
        float guard = SusanooReveal.front(guarded, look.guardian().revealTop());
        boolean changes = grown < 1.0F || gone > 0.0F || skeleton > 0.0F && skeleton < 1.0F || guarded > 0.0F && guarded < 1.0F;
        Vector4f heights = changes ? new Matrix4f(poseStack.last().pose()).invertAffine().getRow(1, new Vector4f()) : null;
        Vector4f arms = armSwings(SusanooGuardian.NONE, age, swing);
        // Cada cosa se va por donde va llegando la siguiente: las costillas, el esqueleto y el guardian.
        float ribsGone = Math.max(consumed, Math.max(raised, guard));
        float skeletonGone = Math.max(consumed, guard);
        SusanooMeshes.Forming ribsFront = !changes ? null
                : new SusanooMeshes.Forming(heights, arms, SHOULDERS, null, SusanooReveal.front(grown, SusanooReveal.RIBS_TOP), ribsGone);
        SusanooMeshes.Forming skeletonFront = !changes ? null : new SusanooMeshes.Forming(heights, arms, SHOULDERS, null, raised, skeletonGone);
        if (burns && !isReplacing && (guarded < 1.0F || gone > 0.0F)) { // el guardian trae las suyas
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(-FLAME_LEAN * speed));
            if (changes) {
                float formed = skeleton > 0.0F ? SusanooReveal.FAR : ribsFront.formed();
                SusanooMeshes.FlameSize flameSize = flameSize(skeleton, gone > 0.0F ? gone : grown < 1.0F ? grown : guarded > 0.0F ? guarded : skeleton, 1.0F - guarded);
                addFlames("changing", look.stage() * FLAME_FRAMES + flame, look, new SusanooMeshes.Forming(heights, arms, SHOULDERS, flameSize, formed, consumed), poseStack,
                        (pose, target) -> drawChangingFlames(visual, look.stage(), flame, pose, target));
            } else {
                addFlames("flames", look.stage() * FLAME_FRAMES + flame, look, null, poseStack,
                        (pose, target) -> drawFlames(visual, look.stage(), skeleton, flame, pose, target));
            }
            poseStack.popPose();
        }
        if (skeleton < 1.0F && ribsGone < SusanooReveal.RIBS_TOP + SusanooReveal.SOFT) { // despues ya no queda ninguna
            addPiece("ribs", look, ownEyes, ribsFront, poseStack, new Vector3f(0.0F, MIDDLE / 2.0F, 0.0F),
                    (pose, target) -> drawBones(ribs, 0, visual, look, pose, target, FEET));
        }
        if (skeleton > 0.0F && !isReplacing && skeletonGone < Math.min(raised, SusanooReveal.SKELETON_TOP + SusanooReveal.SOFT)) {
            addSkeleton(visual, look, ownEyes, skeletonFront, stance, age, swing, poseStack);
        }
        if (guarded > 0.0F) {
            // Antes que el nuevo, para que se vea a traves de su borde, y solo mientras quede algo de el (DJT-536).
            if (isReplacing && guarded < 1.0F && skeletonGone < models.get(look.former()).top() + SusanooReveal.SOFT) {
                addModel(look.former(), ownEyes, new SusanooMeshes.Forming(heights, armSwings(look.former(), age, swing), models.get(look.former()).shoulders(), null, SusanooReveal.FAR, skeletonGone,
                        ownBack && look.former().isClearFromBehind()),
                        stance, age, swing, burns, poseStack);
            }
            // Tambien ya formado va con nuestro sombreador: asi mece los brazos y todo el es una sola pieza.
            addModel(look.guardian(), ownEyes, new SusanooMeshes.Forming(changes ? heights : ANY_HEIGHT, armSwings(look.guardian(), age, swing), models.get(look.guardian()).shoulders(), null,
                    changes ? guard : SusanooReveal.FAR, changes ? consumed : -SusanooReveal.FAR, ownBack && look.guardian().isClearFromBehind()), stance, age, swing, burns, poseStack);
        }
        poseStack.popPose();
    }

    /** Un Susanoo en malla: de una sola pieza, o con cada tramo de los brazos aparte si alguno se dobla. */
    private void addModel(SusanooGuardian guardian, boolean inside, SusanooMeshes.Forming forming, SusanooStance stance, float age, float swing,
            boolean burns, PoseStack poseStack) {
        SusanooModel model = models.get(guardian);
        boolean isResting = stance.isResting(true) && stance.isResting(false) && (!guardian.hasWeapons() || stance.holding(guardian, true) * stance.holding(guardian, false) == 1.0F);
        addPart(model, isResting ? SusanooModel.WHOLE : SusanooModel.BODY, guardian, inside, forming, poseStack);
        for (int side = 0; side < 2; side++) {
            for (int pair = 0; pair < ARMS.length && !isResting; pair++) {
                String name = ARMS[pair] + (side == 0 ? "_izq" : "_der");
                if (model.part("brazo_" + name) == null) {
                    continue;
                }
                Vector3f shoulder = model.part("brazo_" + name).pivot();
                poseStack.pushPose();
                poseStack.translate(shoulder.x, shoulder.y, shoulder.z);
                poseStack.mulPose(Axis.XP.rotationDegrees(guardian.hasJoinedHands() ? armSwing(0, pair, age, 0.0F) : armSwing(side, pair, age, swing)));
                bendLimb(model, name, SusanooLimb.of(guardian, stance, side == 0), side == 0 ? 1 : -1, stance.holding(guardian, side == 0), stance, guardian, inside, forming, poseStack);
                poseStack.popPose();
            }
        }
        SusanooModel.Part floating = model.part(SusanooModel.FLOATING);
        if (floating != null && !isResting) {
            poseStack.pushPose();
            poseStack.translate(floating.pivot().x, floating.pivot().y, floating.pivot().z);
            addWeapon(model, SusanooModel.FLOATING, stance.floating(guardian), guardian, inside, forming, poseStack);
            poseStack.popPose();
        }
        if (burns) {
            SusanooMeshes.add(new SusanooMeshes.Piece("llamas", guardian.ordinal(), 0, 0), poseStack.last().pose(), SusanooMeshes.Kind.FLAME, forming,
                    new Vector3f(0.0F, MIDDLE, -SHOULDER_SIDE), SusanooModel.TEXTURE, (pose, target) -> model.part("llamas").paint(target.getBuffer(null)));
        }
    }

    /** Con el origen en el hombro. */
    private static void bendLimb(SusanooModel model, String name, SusanooLimb limb, int out, float holding, SusanooStance stance, SusanooGuardian guardian,
            boolean inside, SusanooMeshes.Forming forming, PoseStack poseStack) {
        Vector3f shoulder = model.part("brazo_" + name).pivot();
        Quaternionf upper = Axis.ZP.rotationDegrees(out * limb.out()).mul(Axis.XP.rotationDegrees(-limb.forward()));
        poseStack.pushPose();
        poseStack.mulPose(upper);
        poseStack.translate(-shoulder.x, -shoulder.y, -shoulder.z);
        addPart(model, "brazo_" + name, guardian, inside, forming, poseStack);
        poseStack.popPose();
        Vector3f elbow = model.part("antebrazo_" + name).pivot();
        Vector3f bent = upper.transform(new Vector3f(elbow).sub(shoulder));
        poseStack.pushPose();
        poseStack.translate(bent.x, bent.y, bent.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-out * limb.inward()));
        poseStack.mulPose(Axis.XP.rotationDegrees(-limb.lift()));
        poseStack.translate(-elbow.x, -elbow.y, -elbow.z);
        addPart(model, "antebrazo_" + name, guardian, inside, forming, poseStack);
        SusanooModel.Part weapon = model.part("arma_" + name);
        if (weapon != null && holding > 0.0F) { // encoge hacia el puno
            poseStack.translate(weapon.pivot().x, weapon.pivot().y, weapon.pivot().z);
            poseStack.mulPose(Axis.YP.rotationDegrees(out * limb.wrist()));
            if (guardian.hasBow()) { // al abrirse el escudo, el puno pasa de su borde a su centro
                poseStack.translate(-out * SHIELD_SLIDE * stance.shield() * holding, 0.0F, 0.0F);
            }
            addWeapon(model, "arma_" + name, holding, guardian, inside, forming, poseStack);
            if (model.part("arma_" + name + SusanooModel.BOW) != null) {
                addWeapon(model, "arma_" + name + SusanooModel.BOW, holding * stance.bow(), guardian, inside, forming, poseStack);
                addWeapon(model, "arma_" + name + SusanooModel.SHIELD, holding * stance.shield(), guardian, inside, forming, poseStack);
            }
        }
        poseStack.popPose();
    }

    /** Con el origen en el puno, por donde encoge. */
    private static void addWeapon(SusanooModel model, String name, float size, SusanooGuardian guardian, boolean inside, SusanooMeshes.Forming forming,
            PoseStack poseStack) {
        if (size <= 0.0F) {
            return;
        }
        Vector3f fist = model.part(name).pivot();
        poseStack.pushPose();
        poseStack.scale(size, size, size);
        poseStack.translate(-fist.x, -fist.y, -fist.z);
        addPart(model, name, guardian, inside, forming, poseStack);
        poseStack.popPose();
    }

    private static void addPart(SusanooModel model, String name, SusanooGuardian guardian, boolean inside, SusanooMeshes.Forming forming, PoseStack poseStack) {
        SusanooModel.Part part = model.part(name);
        SusanooMeshes.add(new SusanooMeshes.Piece(name, guardian.ordinal() * 2 + (inside ? 1 : 0), 0, 0), poseStack.last().pose(),
                inside ? SusanooMeshes.Kind.INSIDE : SusanooMeshes.Kind.BONE, forming,
                part == null || name.equals(SusanooModel.BODY) ? new Vector3f(0.0F, MIDDLE, 0.0F) : part.pivot(), SusanooModel.TEXTURE,
                (pose, target) -> model.paint(name, new SusanooBuffers(target, 0xFFFFFF, inside, 0.0F, 0.0F)));
    }

    private void addSkeleton(JutsuVisual visual, SusanooLook look, boolean inside, SusanooMeshes.Forming forming, SusanooStance stance, float age, float swing,
            PoseStack poseStack) {
        if (forming != null && stance.isResting(true) && stance.isResting(false)) { // de una vez, y los brazos los balancea el sombreador
            addPiece("skeleton", look, inside, forming, poseStack, new Vector3f(0.0F, MIDDLE, 0.0F), (pose, target) -> {
                drawBody(visual, look, pose, target);
                for (int side = 0; side < 2; side++) {
                    pose.pushPose();
                    moveToShoulder(side, 0.0F, pose);
                    drawArm(visual, look, stance, side, pose, target.ofArm(side == 0 ? 1 : -1));
                    pose.popPose();
                }
            });
            return;
        }
        addPiece("body", look, inside, forming, poseStack, new Vector3f(0.0F, MIDDLE, 0.0F), (pose, target) -> drawBody(visual, look, pose, target));
        for (int side = 0; side < 2; side++) {
            int which = side;
            int hand = 2 + 2 * side; // fotograma del antebrazo y la mano
            poseStack.pushPose();
            moveToShoulder(side, armSwing(side, 0, age, swing), poseStack);
            if (stance.isResting(side == 0)) { // lo normal: el brazo entero es una sola pieza
                addPiece("resting" + side, look, inside, forming, poseStack, new Vector3f(0.0F, -UPPER_ARM, 0.0F),
                        (pose, target) -> drawArm(visual, look, stance, which, pose, target));
            } else {
                Vector3f middle = new Vector3f(0.0F, -UPPER_ARM / 2.0F, 0.0F);
                bendArm(stance, side, poseStack, () -> addPiece("arm", look, inside, forming, poseStack, new Vector3f(middle),
                        (pose, target) -> drawBones(arm, 0, visual, look, pose, target, -ARM_CENTRE)), () -> addPiece("hand" + hand, look, inside, forming, poseStack,
                        new Vector3f(middle), (pose, target) -> drawBones(arm, hand, visual, look, pose, target, -ARM_CENTRE)));
            }
            poseStack.popPose();
        }
    }

    /** Pinta la pieza ya con su color. */
    private interface TintedPainter {
        void paint(PoseStack poseStack, SusanooBuffers buffers);
    }

    private static void addPiece(String name, SusanooLook look, boolean inside, SusanooMeshes.Forming forming, PoseStack poseStack, Vector3f centre, TintedPainter painter) {
        SusanooMeshes.add(new SusanooMeshes.Piece(name, inside ? 1 : 0, look.rgb(), look.rim()), poseStack.last().pose(),
                inside ? SusanooMeshes.Kind.INSIDE : SusanooMeshes.Kind.BONE, forming, centre, InventoryMenu.BLOCK_ATLAS,
                (pose, target) -> painter.paint(pose, new SusanooBuffers(target, look.rgb(), inside, 0, 0.0F)));
    }

    private static void addFlames(String name, int variant, SusanooLook look, SusanooMeshes.Forming forming, PoseStack poseStack, TintedPainter painter) {
        SusanooMeshes.add(new SusanooMeshes.Piece(name, variant, look.rgb(), look.rim()), poseStack.last().pose(), SusanooMeshes.Kind.FLAME, forming,
                new Vector3f(0.0F, MIDDLE, -SHOULDER_SIDE), InventoryMenu.BLOCK_ATLAS,
                (pose, target) -> painter.paint(pose, new SusanooBuffers(target, SusanooPalette.flames(look.rgb()), false, 0, 0.0F)));
    }

    private void drawArm(JutsuVisual visual, SusanooLook look, SusanooStance stance, int side, PoseStack poseStack, SusanooBuffers bone) {
        bendArm(stance, side, poseStack, () -> drawBones(arm, 0, visual, look, poseStack, bone, -ARM_CENTRE),
                () -> drawBones(arm, 2 + 2 * side, visual, look, poseStack, bone, -ARM_CENTRE));
    }

    /** En grados. Los de abajo, si los hay, van a destiempo y se mueven menos. */
    /** Lo que se mece cada brazo, en radianes; con las manos unidas, los dos igual y sin el vaiven de andar, que las separaria. */
    private static Vector4f armSwings(SusanooGuardian guardian, float age, float swing) {
        float walk = guardian.hasJoinedHands() ? 0.0F : swing;
        int right = guardian.hasJoinedHands() ? 0 : 1;
        return new Vector4f(armSwing(0, 0, age, walk), armSwing(right, 0, age, walk), armSwing(0, 1, age, walk), armSwing(right, 1, age, walk)).mul(Mth.DEG_TO_RAD);
    }

    private static float armSwing(int side, int pair, float age, float swing) {
        return 1.5F * Mth.sin((age + 14.0F * pair) * 0.09F + side) + (side == 0 ? swing : -swing) * (1.0F - 0.4F * pair);
    }

    private static void moveToShoulder(int side, float degrees, PoseStack poseStack) {
        int out = side == 0 ? 1 : -1;
        poseStack.translate(out * SHOULDER_SIDE, SHOULDER_HEIGHT, -SHOULDER_BACK);
        poseStack.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    /** Desde el hombro, coloca los dos tramos de un brazo y los dibuja, cada uno colgando de donde se dobla. */
    private static void bendArm(SusanooStance stance, int side, PoseStack poseStack, Runnable upperArm, Runnable forearm) {
        SusanooArm pose = SusanooArm.of(stance, side == 0);
        int out = side == 0 ? 1 : -1;
        Quaternionf upper = Axis.ZP.rotationDegrees(out * pose.out()).mul(Axis.XP.rotationDegrees(-pose.forward()));
        poseStack.pushPose();
        poseStack.mulPose(upper);
        upperArm.run();
        poseStack.popPose();
        poseStack.pushPose();
        Vector3f elbow = upper.transform(new Vector3f(0.0F, -UPPER_ARM, 0.0F));
        poseStack.translate(elbow.x, elbow.y, elbow.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-out * pose.inward()));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pose.lift()));
        poseStack.mulPose(Axis.YP.rotationDegrees(out * pose.roll()));
        forearm.run();
        poseStack.popPose();
    }

    private void drawBody(JutsuVisual visual, SusanooLook look, PoseStack poseStack, SusanooBuffers bone) {
        drawBones(chest, 0, visual, look, poseStack, bone, CHEST);
        drawBones(skull, 0, visual, look, poseStack, bone, SKULL);
        if (!bone.inside()) {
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
        if (!bone.inside() && SusanooPalette.isVivid(look.rgb())) { // otra mano igual encima: translucido, el fondo lo apagaba
            draw(frames.frame(model, frame), visual, poseStack, bone);
        }
        if (!bone.inside()) { // desde dentro, un contorno marcado estorba
            draw(frames.frame(model, frame + 1), visual, poseStack, bone.tinted(look.rim()));
        }
        poseStack.popPose();
    }

    /** Las llamas de la espalda: una capa hasta el esqueleto, y otra mas, algo girada y mayor, por cada etapa a partir de la 3. */
    private void drawFlames(JutsuVisual visual, int stage, float skeleton, int frame, PoseStack poseStack, SusanooBuffers fire) {
        for (int layer = 0; layer < layers(stage); layer++) {
            float more = layer * LAYER_MORE * skeleton;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(layerTurn(layer)));
            float wide = 1.0F + SKELETON_FLAME_WIDTH * skeleton + more;
            poseStack.scale(wide, 1.0F + SKELETON_FLAME_HEIGHT * skeleton + more, wide);
            drawFlame(visual, frame + layer, poseStack, fire);
            poseStack.popPose();
        }
    }

    /** Mientras algo se forma o se consume, sin tamano: se lo da el sombreador. Hay ademas una llamarada a los pies. */
    private void drawChangingFlames(JutsuVisual visual, int stage, int frame, PoseStack poseStack, SusanooBuffers fire) {
        for (int layer = 0; layer < layers(stage); layer++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(layerTurn(layer)));
            drawFlame(visual, frame + layer, poseStack, fire.ofLayer(SusanooBuffers.layer(layer)));
            poseStack.popPose();
        }
        for (int side = 0; side < 2; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F * side));
            drawFlame(visual, frame + 2 * side + 1, poseStack, fire.ofLayer(SusanooBuffers.FLARE));
            poseStack.popPose();
        }
    }

    /** @param part que parte lleva hecha lo que este cambiando */
    private static SusanooMeshes.FlameSize flameSize(float skeleton, float part, float left) {
        float wide = (1.0F + SKELETON_FLAME_WIDTH * skeleton) * left;
        float tall = (1.0F + SKELETON_FLAME_HEIGHT * skeleton) * left;
        return new SusanooMeshes.FlameSize(wide, tall, LAYER_MORE * skeleton * left, wide * 1.05F, tall * (0.35F + 0.35F * part), Math.min(1.0F, part * 5.0F) * (1.0F - part) * 2.4F);
    }

    private static int layers(int stage) {
        return Math.max(0, stage - SusanooLook.SKELETON) + 1;
    }

    private static float layerTurn(int layer) {
        return (layer % 2 == 0 ? -11.0F : 11.0F) * ((layer + 1) / 2);
    }

    private void drawFlame(JutsuVisual visual, int frame, PoseStack poseStack, SusanooBuffers fire) {
        poseStack.pushPose();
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
