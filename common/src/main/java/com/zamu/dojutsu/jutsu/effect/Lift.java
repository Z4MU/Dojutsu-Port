package com.zamu.dojutsu.jutsu.effect;

import com.zamu.dojutsu.world.waterwalk.WaterWalkService;
import java.util.function.DoublePredicate;
import net.minecraft.world.entity.LivingEntity;

/**
 * Subir a alguien de golpe, como el {@code tp ~ ~10 ~} del datapack, pero parando bajo el primer techo (F11/DJT-341): alli
 * podia acabar metido en los bloques, o en la habitacion de encima.
 */
final class Lift {

    /** Mas fino que un bloque para poder pararse bajo losas y trampillas. */
    private static final double STEP = 0.25D;

    /** Lo que se encoge su caja al mirar, para que el roce con una pared no cuente como techo. */
    private static final double SKIN = 0.01D;

    private Lift() {
    }

    static void raise(LivingEntity entity, double height) {
        double free = clearance(height, up -> entity.level().noCollision(entity,
                entity.getBoundingBox().deflate(SKIN).move(0.0D, up, 0.0D)));
        if (free <= 0.0D) {
            return;
        }
        entity.stopRiding();
        entity.teleportTo(entity.getX(), entity.getY() + free, entity.getZ());
        entity.resetFallDistance();
    }

    /**
     * Ha dejado de caer. No basta con {@code onGround()}: en un jugador lo dice su cliente, y recien subido sigue diciendo
     * que si hasta que le llega el salto; por eso se mira tambien que haya algo debajo.
     * Quien camina sobre el agua ni esta en ella ni pisa suelo, y tambien cuenta.
     */
    static boolean landed(LivingEntity entity) {
        return entity.isInWater() || entity.isPassenger() || entity.isFallFlying() || entity.onClimbable()
                || WaterWalkService.isWalking(entity.getUUID())
                || entity.onGround() && !entity.level().noCollision(entity,
                        entity.getBoundingBox().deflate(SKIN).move(0.0D, -SKIN * 10.0D, 0.0D));
    }

    /** Cuanto puede subir sin tocar nada, hasta {@code height}. */
    static double clearance(double height, DoublePredicate fits) {
        double free = 0.0D;
        while (free < height) {
            double next = Math.min(height, free + STEP);
            if (!fits.test(next)) {
                break;
            }
            free = next;
        }
        return free;
    }
}
