package com.zamu.dojutsu.jutsu.effect;

import com.google.gson.JsonObject;
import com.zamu.dojutsu.entity.NinjaProjectile;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Un proyectil que atrapa a quien tiene cerca y se lo lleva consigo (F11/DJT-318), como Drilling Air Bullet:
 * {@code drilling_air_bullet/run} marca a quien alcanza y {@code main} lo teletransporta a la bala en cada tick, hasta que
 * choca o se agota. No golpea a nadie: los atraviesa.
 *
 * <p>{@code "dragRadius"}: a cuantos bloques atrapa al primero; sin el, el proyectil golpea como siempre ·
 * {@code "dragReach"}: a cuantos atrapa a los demas cuando ya lleva a alguien (def. lo mismo). El datapack marca a cinco
 * bloques pero desmarca a todos si no hay ninguno a tres, asi que son 3 y 5.
 */
public record ProjectileDrag(double radius, double reach) {

    static Optional<ProjectileDrag> parse(JsonObject json) {
        double radius = GsonHelper.getAsDouble(json, "dragRadius", 0.0D);
        return radius > 0.0D ? Optional.of(new ProjectileDrag(radius,
                Math.max(radius, GsonHelper.getAsDouble(json, "dragReach", radius)))) : Optional.empty();
    }

    void tick(ServerLevel level, LivingEntity caster, NinjaProjectile projectile) {
        Vec3 center = projectile.getBoundingBox().getCenter();
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(center, reach * 2.0D, reach * 2.0D, reach * 2.0D),
                e -> e != caster && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && isWithin(e, center, reach));
        if (near.stream().anyMatch(e -> isWithin(e, center, radius))) {
            near.forEach(target -> carry(level, target, center));
        }
    }

    /** A los que lleva los centra en la bala, con los pies medio cuerpo por debajo: cuenta su centro, no los pies. */
    private static boolean isWithin(LivingEntity target, Vec3 center, double blocks) {
        return target.getBoundingBox().getCenter().distanceToSqr(center) <= blocks * blocks;
    }

    /** Lo pone con el cuerpo centrado en la bala; si asi quedaria dentro de un bloque, con los pies en ella; si no, no. */
    private static void carry(ServerLevel level, LivingEntity target, Vec3 center) {
        Vec3 at = center.subtract(0.0D, target.getBbHeight() / 2.0D, 0.0D);
        if (!fits(level, target, at)) {
            at = center;
            if (!fits(level, target, at)) {
                return;
            }
        }
        target.stopRiding();
        target.teleportTo(at.x, at.y, at.z);
        target.setDeltaMovement(Vec3.ZERO);
        target.resetFallDistance();
    }

    private static boolean fits(ServerLevel level, LivingEntity target, Vec3 feet) {
        return level.noCollision(target, target.getBoundingBox().move(feet.subtract(target.position())));
    }
}
