package com.zamu.dojutsu.jutsu.effect;

import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Deteccion propia, para versiones sin lanzas: barre lo que el jugador tiene justo delante mientras avanza (DJT-300).
 *
 * <p>La velocidad se mide con las posiciones de los ultimos ticks y no con {@code getDeltaMovement}: el servidor no sabe
 * a que velocidad corre un jugador, solo donde dice estar.
 */
final class SweptContactDetector implements ContactDetector {

    /** Hasta donde llega el brazo por delante del cuerpo. */
    private static final double REACH = 1.1D;

    /** Lo que se perdona hacia los lados. */
    private static final double SIDE_MARGIN = 0.25D;

    private final StrideMeter stride = new StrideMeter();

    @Override
    public Optional<Contact> poll(ServerPlayer attacker) {
        Vec3 velocity = stride.record(attacker.position());
        Vec3 look = attacker.getLookAngle();
        Vec3 ahead = new Vec3(look.x, 0.0D, look.z).normalize();
        if (!ChargeMath.isCharging(velocity, ahead)) {
            return Optional.empty(); // parado, de lado o hacia atras no se embiste a nadie
        }
        AABB body = attacker.getBoundingBox();
        AABB swept = body.expandTowards(ahead.scale(REACH)).expandTowards(velocity).inflate(SIDE_MARGIN, 0.0D, SIDE_MARGIN);
        return attacker.serverLevel().getEntitiesOfClass(LivingEntity.class, swept,
                        target -> canStrike(attacker, target, ahead))
                .stream()
                .min(Comparator.comparingDouble(attacker::distanceToSqr))
                .map(target -> new Contact(target, ChargeMath.closingSpeed(velocity, target.getDeltaMovement(), ahead)));
    }

    private static boolean canStrike(ServerPlayer attacker, LivingEntity target, Vec3 ahead) {
        if (target == attacker || !target.isAlive() || !target.isAttackable() || target instanceof ArmorStand
                || target.isSpectator() || attacker.isPassengerOfSameVehicle(target)
                || target instanceof Player other && !attacker.canHarmPlayer(other)) {
            return false;
        }
        return target.position().subtract(attacker.position()).dot(ahead) > 0.0D && attacker.hasLineOfSight(target);
    }
}
