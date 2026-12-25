package com.zamu.dojutsu.jutsu.effect;

import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** El ser vivo mas cercano a quien lanza, sin contar a el ni a su montura: el {@code sort=nearest,limit=1} del datapack. */
final class NearestTarget {

    private NearestTarget() {
    }

    static Optional<LivingEntity> of(ServerLevel level, LivingEntity caster, double range) {
        return level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                e -> !e.isPassengerOfSameVehicle(caster) && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                        && e.distanceToSqr(caster) <= range * range)
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
    }
}
