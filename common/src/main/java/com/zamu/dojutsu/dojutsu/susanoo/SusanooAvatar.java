package com.zamu.dojutsu.dojutsu.susanoo;

import com.zamu.dojutsu.data.NinjaData;
import com.zamu.dojutsu.data.state.EyeState;
import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.domain.eye.EyeFamily;
import com.zamu.dojutsu.domain.susanoo.SusanooGuardian;
import com.zamu.dojutsu.domain.susanoo.SusanooPalette;
import com.zamu.dojutsu.domain.susanoo.SusanooReveal;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import com.zamu.dojutsu.entity.SusanooLook;
import net.minecraft.server.level.ServerPlayer;

/**
 * El Susanoo que se ve {@code [S24]} (DJT-121; en 3D desde DJT-524): un {@link JutsuVisual} pegado a su dueno. El servidor solo
 * dice de que color es y cuando empieza y acaba; formarlo, moverlo y animarlo es cosa de cada cliente. Antes eran de 34 a 79
 * particulas por tick.
 *
 * <p><b>Corrige el armor stand del datapack (RA-3)</b>, que quedaba colgado si su limpieza no corria: este se quita solo si su
 * dueno muere, cambia de dimension o se desconecta.
 *
 * <p>La etapa 1 son las costillas; la 2, el esqueleto (DJT-525), y desde la 3, el guardian de quien lo tenga (DJT-529); los demas
 * siguen con el esqueleto. Cuanto mas alta, mas llamas.
 */
final class SusanooAvatar {

    /** Vida si nadie lo quita. Al acabarse, si el modo sigue, {@link #follow} pone otro. */
    private static final int LIFETIME_TICKS = 20 * 60 * 10;

    /** El cliente lo dibuja sobre su dueno, este donde este: basta con que no se quede atras. */
    private static final double LEASH = 8.0D;

    private SusanooAvatar() {
    }

    /** Lo enciende: se forma de abajo arriba. */
    static JutsuVisual raise(ServerPlayer owner, int stage) {
        return create(owner, stage, owner.level().getGameTime());
    }

    /**
     * Un tick de servidor con el modo encendido.
     *
     * @return el que lleva ahora: el mismo; otro ya formado, si se perdio o cambio de dimension; o {@code null} si ha muerto
     */
    static JutsuVisual follow(JutsuVisual visual, ServerPlayer owner, int stage) {
        if (!owner.isAlive()) {
            discard(visual);
            return null;
        }
        if (visual == null || visual.isRemoved() || visual.level() != owner.level()) {
            discard(visual);
            return create(owner, stage, owner.level().getGameTime() - SusanooReveal.SKELETON_TICKS);
        }
        if (visual.position().distanceToSqr(owner.position()) > LEASH * LEASH) {
            visual.setPos(owner.position());
        }
        String eye = characterEye(owner);
        SusanooLook look = visual.susanooLook();
        SusanooLook now = look.at(SusanooPalette.rgb(eye), SusanooPalette.rim(eye), stage, SusanooGuardian.of(eye, stage),
                owner.level().getGameTime());
        if (!now.equals(look)) {
            visual.susanoo(now);
        }
        return visual;
    }

    /** De golpe. */
    static void discard(JutsuVisual visual) {
        if (visual != null) {
            visual.discard();
        }
    }

    private static JutsuVisual create(ServerPlayer owner, int stage, long born) {
        String eye = characterEye(owner);
        JutsuVisual visual = JutsuVisual.create(owner.level(), EyeModels.of("susanoo_ribs"), 1.0F, ProjectileAnimationSpec.DEFAULT, LIFETIME_TICKS,
                false, 0, 0, owner.position(), 0.0F, null);
        visual.susanoo(SusanooLook.starting(SusanooPalette.rgb(eye), SusanooPalette.rim(eye), stage, SusanooGuardian.of(eye, stage), born));
        visual.follow(owner);
        visual.show();
        return visual;
    }

    /** El Mangekyo del que sale: el que lleva o, con el Rinne Sharingan, el que desperto su dueno. */
    private static String characterEye(ServerPlayer owner) {
        EyeState eye = NinjaData.get(owner).eye();
        String worn = eye.activeEye().orElse("");
        return worn.startsWith("mangekyo_") ? worn : eye.awakenedEye(EyeFamily.MANGEKYO).orElse(worn);
    }
}
