package com.zamu.dojutsu.dojutsu.ability;

import com.zamu.dojutsu.dojutsu.EyeModels;
import com.zamu.dojutsu.entity.JutsuVisual;
import com.zamu.dojutsu.entity.ProjectileAnimationSpec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Como se ve Kamui (DJT-379): un agujero negro pequeno con hilos sueltos, y el cuerpo deshecho en cintas que entran
 * en el. La llegada es lo mismo del reves. Solo dibujo: el viaje es instantaneo, como en el datapack, y las cintas se quedan
 * donde estaba el cuerpo.
 */
public final class KamuiVfx {

    static final String HOLE = "kamui_hole";
    static final String RIBBONS = "kamui_ribbons";

    private static final int HOLE_TICKS = 14;
    private static final int RIBBON_FRAMES = 8;
    private static final float WHEEL = 14.0F;
    private static final float PLAYER_HEIGHT = 1.8F;
    /** El modelo mide 23.5 pixeles del agujero a los pies: con esto, los 1.62 bloques de los ojos de un jugador. */
    private static final float RIBBON_SCALE = 1.1F;
    /** El agujero de una victima es algo mayor que el propio: 2.5 bloques en vez de 2. */
    private static final float VICTIM_HOLE = 1.25F;

    /** El agujero de la marca: 0.3 bloques. */
    private static final float MARK_SCALE = 0.75F;
    private static final float MARK_WHEEL = 1.2F;

    private KamuiVfx() {
    }

    /** Quien lanza se va: por su ojo derecho. */
    static void leaveByEye(LivingEntity caster) {
        show(caster, eye(caster), 1.0F, size(caster), false, null);
    }

    /** Y vuelve a formarse. No se lo dibuja a el en primera persona: le taparia la vista justo al llegar. */
    static void arriveByEye(LivingEntity caster) {
        show(caster, eye(caster), 1.0F, size(caster), true, caster);
    }

    /** A una victima se la traga un agujero a la altura del pecho. */
    static void leaveByChest(LivingEntity victim) {
        float size = size(victim);
        show(victim, chest(victim), VICTIM_HOLE * size, size * 0.8F, false, null);
    }

    static void arriveByChest(LivingEntity victim) {
        float size = size(victim);
        show(victim, chest(victim), VICTIM_HOLE * size, size * 0.8F, true, victim);
    }

    /** La marca: el mismo agujero en pequeno, con tres hilos cortos que casi no se mueven. La pone cada cliente por su cuenta. */
    public static JutsuVisual mark(Level level, Vector3f at) {
        JutsuVisual mark = JutsuVisual.create(level, EyeModels.of(HOLE), MARK_SCALE, new ProjectileAnimationSpec(0.0F, 0.06F, 0.12F, 0.0F, 1, 1),
                Integer.MAX_VALUE, true, 0, 1, new Vec3(at), 0.0F, null);
        mark.wheel(MARK_WHEEL);
        mark.clearNearCamera();
        return mark;
    }

    private static void show(LivingEntity who, Vec3 at, float hole, float ribbons, boolean arriving, Entity hiddenFrom) {
        if (!(who.level() instanceof ServerLevel level)) {
            return;
        }
        JutsuVisual vortex = JutsuVisual.create(level, EyeModels.of(HOLE), hole, new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, 1, 1),
                HOLE_TICKS, true, 0, 0, at, 0.0F, hiddenFrom);
        vortex.wheel(arriving ? -WHEEL : WHEEL);
        vortex.clearNearCamera();
        vortex.show();
        JutsuVisual body = JutsuVisual.create(level, EyeModels.of(RIBBONS), ribbons * RIBBON_SCALE,
                new ProjectileAnimationSpec(0.0F, 0.0F, 0.0F, 0.0F, RIBBON_FRAMES, 1), RIBBON_FRAMES, false, 0, 0, at, who.yBodyRot, hiddenFrom);
        if (arriving) {
            body.playBackwards();
            body.snap(who);
        }
        body.clearNearCamera();
        body.show();
    }

    private static float size(LivingEntity who) {
        return Math.clamp(who.getBbHeight() / PLAYER_HEIGHT, 0.4F, 3.0F);
    }

    private static Vec3 chest(LivingEntity who) {
        return who.position().add(0.0D, who.getBbHeight() * 0.65D, 0.0D);
    }

    /** Justo delante del ojo derecho. */
    private static Vec3 eye(LivingEntity who) {
        double yaw = Math.toRadians(who.getYRot());
        return who.getEyePosition().add(-Math.sin(yaw) * 0.3D - Math.cos(yaw) * 0.13D, 0.0D, Math.cos(yaw) * 0.3D - Math.sin(yaw) * 0.13D);
    }
}
